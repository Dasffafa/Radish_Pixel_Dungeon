package com.shatteredpixel.shatteredpixeldungeon.android;

import android.content.res.AssetFileDescriptor;
import android.content.res.AssetManager;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.os.Build;

import com.badlogic.gdx.files.FileHandle;
import com.shatteredpixel.shatteredpixeldungeon.effects.MechMix;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// 区域和首领曲按原采样率连续写入同一条音轨，切到曲首时只重置解码器。
final class LoopStream implements Runnable {

	interface Failure { void accept(LoopStream stream, Exception failure); }

	// 切曲期间旧解码器先释放，快速点击试听也只会有一个后台解码器。
	private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
	private static final int CHANNELS = AudioFormat.CHANNEL_OUT_STEREO;
	private static final int PCM = AudioFormat.ENCODING_PCM_16BIT;
	private static final int FRAME_BYTES = 4;
	private static final int MIX_BLOCK_FRAMES = 512;

	private final AssetManager assets;
	private final FileHandle file;
	private final Failure failure;
	private AudioTrack track;
	private float left, right;
	private int rate;
	private volatile long period;
	private volatile boolean closed;
	private boolean paused;
	private float lastPosition;

	LoopStream(AssetManager assets, FileHandle file, Failure failure) {
		this.assets = assets;
		this.file = file;
		this.failure = failure;
	}

	void start() {
		WORKER.execute(this);
	}

	synchronized void volume(float left, float right) {
		this.left = left;
		this.right = right;
		if (track != null) track.setStereoVolume(left, right);
	}

	synchronized void setPaused(boolean pause) {
		if (closed || pause == paused) return;
		paused = pause;
		try {
			if (track == null) return;
			if (paused) track.pause();
			else track.play();
		} catch (IllegalStateException unavailable) {
			lastPosition = position();
			closed = true;
			failure.accept(this, unavailable);
		} finally {
			notifyAll();
		}
	}

	synchronized void close() {
		if (closed) return;
		closed = true;
		try {
			if (track != null) {
				track.pause();
				track.flush();
			}
		} catch (IllegalStateException ignored) {
			// 设备已失效。仍须唤醒暂停的线程，由它释放本曲资源。
		} finally {
			notifyAll();
		}
	}

	synchronized float position() {
		if (track == null) return lastPosition;
		long frames;
		try {
			frames = track.getPlaybackHeadPosition() & 0xffffffffL;
		} catch (IllegalStateException unavailable) {
			return lastPosition;
		}
		long loop = period;
		return (loop == 0 ? frames : frames % loop) / (float)rate;
	}

	private synchronized boolean awaitPlayback() throws InterruptedException {
		while (!closed && paused) wait();
		return !closed;
	}

	@Override public void run() {
		if (closed) return;
		try {
			stream();
		} catch (Exception error) {
			if (!closed) failure.accept(this, error);
		}
	}

	private void stream() throws Exception {
		MediaExtractor source = new MediaExtractor();
		MediaCodec decoder = null;
		AudioTrack output = null;
		try {
			try (AssetFileDescriptor fd = assets.openFd(file.path())) {
				source.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
			}
			MediaFormat format = source.getTrackFormat(0);
			String mime = format.getString(MediaFormat.KEY_MIME);
			rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE);
			if (!"audio/vorbis".equals(mime) || format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) != 2 || rate != 44100) {
				throw new IOException("Unexpected soundtrack format");
			}
			source.selectTrack(0);
			decoder = MediaCodec.createDecoderByType(mime);
			decoder.configure(format, null, null, 0);
			decoder.start();
			if (closed) return;
			// 通常预留一秒跨过解码器回卷。机甲曲缩短预缓冲以便及时响应狂暴。
			MechMix mix = MechMix.load(file);
			int bufferFrames = mix == null ? rate : MechMix.BUFFER_FRAMES;
			int min = AudioTrack.getMinBufferSize(rate, CHANNELS, PCM);
			if (min <= 0) throw new IOException("Unsupported PCM output");
			output = new AudioTrack(AudioManager.STREAM_MUSIC, rate, CHANNELS, PCM,
					Math.max(min, bufferFrames * FRAME_BYTES), AudioTrack.MODE_STREAM);
			if (output.getState() != AudioTrack.STATE_INITIALIZED) throw new IOException("AudioTrack not initialized");
			if (mix != null) {
				int queued = Build.VERSION.SDK_INT >= 23 ? output.getBufferSizeInFrames()
						: Math.max(bufferFrames, min / FRAME_BYTES);
				mix.setBufferedFrames(queued + MIX_BLOCK_FRAMES);
			}
			synchronized (this) {
				if (closed) return;
				track = output;
				track.setStereoVolume(left, right);
				if (!paused) track.play();
			}
			decode(source, decoder, output, mix);
		} finally {
			try {
				synchronized (this) {
					if (track != null && !closed) lastPosition = position();
					track = null;
				}
				if (output != null) output.release();
			} finally {
				try {
					if (decoder != null) decoder.release();
				} finally {
					source.release();
				}
			}
		}
	}

	private void decode(MediaExtractor source, MediaCodec decoder, AudioTrack output, MechMix mix) throws Exception {
		// API 19 仍需使用缓冲区数组；刷新输出时重新获取。
		ByteBuffer[] inputs = decoder.getInputBuffers();
		ByteBuffer[] outputs = decoder.getOutputBuffers();
		MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
		byte[] pcm = new byte[mix == null ? 16384 : MIX_BLOCK_FRAMES * FRAME_BYTES];
		boolean end = false;
		long frames = 0;
		int idle = 0;
		while (awaitPlayback()) {
			int in = end ? -1 : decoder.dequeueInputBuffer(0);
			if (in >= 0) {
				ByteBuffer buffer = inputs[in];
				buffer.clear();
				int size = source.readSampleData(buffer, 0);
				if (size < 0) {
					end = true;
					decoder.queueInputBuffer(in, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
				} else {
					decoder.queueInputBuffer(in, 0, size, source.getSampleTime(), 0);
					source.advance();
				}
			}
			int out = decoder.dequeueOutputBuffer(info, in < 0 ? 10000 : 0);
			if (out == MediaCodec.INFO_TRY_AGAIN_LATER && in < 0) {
				// 只统计真正等待解码器的次数。暂停时不计时，也不阻塞下一首。
				if (++idle >= 500) throw new IOException("Decoder stalled");
				continue;
			}
			idle = 0;
			if (out == MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED) {
				outputs = decoder.getOutputBuffers();
			} else if (out == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
				MediaFormat fmt = decoder.getOutputFormat();
				if (fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT) != 2 || fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE) != rate
						|| (fmt.containsKey("pcm-encoding") && fmt.getInteger("pcm-encoding") != PCM)) {
					throw new IOException("Unexpected decoded format");
				}
			} else if (out >= 0) {
				try {
					ByteBuffer decoded = outputs[out];
					decoded.position(info.offset);
					decoded.limit(info.offset + info.size);
					while (decoded.hasRemaining() && awaitPlayback()) {
						int size = Math.min(pcm.length, decoded.remaining());
						decoded.get(pcm, 0, size);
						if (mix != null) mix.mix(pcm, size);
						int off = 0, stalled = 0;
						while (off < size && awaitPlayback()) {
							int written = output.write(pcm, off, size - off);
							if (written < 0) throw new IOException("AudioTrack write failed: " + written);
							if (written == 0) {
								if (++stalled >= 5) throw new IOException("AudioTrack stalled");
								Thread.sleep(10);
							} else {
								stalled = 0;
								off += written;
							}
						}
						frames += off / FRAME_BYTES;
					}
				} finally {
					decoder.releaseOutputBuffer(out, false);
				}
				if (!closed && (info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
					if (frames == 0 || (period != 0 && period != frames)) throw new IOException("Invalid loop length");
					period = frames;
					if (mix != null) mix.rewind();
					frames = 0;
					source.seekTo(0, MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
					decoder.flush();
					end = false;
				}
			}
		}
	}
}
