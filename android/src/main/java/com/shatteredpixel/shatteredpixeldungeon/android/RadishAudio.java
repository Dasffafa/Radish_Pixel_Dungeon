package com.shatteredpixel.shatteredpixeldungeon.android;

import android.content.Context;
import android.content.res.AssetManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import com.badlogic.gdx.backends.android.AsynchronousAndroidAudio;
import com.badlogic.gdx.files.FileHandle;
import com.shatteredpixel.shatteredpixeldungeon.Assets;

import java.util.concurrent.CopyOnWriteArrayList;

/** 仅区域和首领的循环曲使用连续 PCM，原声、单次播放和音效沿用原后端。 */
final class RadishAudio extends AsynchronousAndroidAudio {

	private final AssetManager assets;
	private final Handler main = new Handler(Looper.getMainLooper());
	private final CopyOnWriteArrayList<LoopMusic> songs = new CopyOnWriteArrayList<>();
	private volatile boolean suspended;

	RadishAudio(Context context, AndroidApplicationConfiguration config) {
		super(context, config);
		assets = context.getAssets();
	}

	@Override public Music newMusic(FileHandle file) {
		if (file.type() != Files.FileType.Internal || !file.path().startsWith(Assets.Music.RADISH)
				|| !file.extension().equals("ogg")) return super.newMusic(file);
		LoopMusic song = new LoopMusic(file);
		songs.add(song);
		return song;
	}

	@Override public void pause() {
		suspended = true;
		for (LoopMusic song : songs) song.suspend();
		super.pause();
	}

	@Override public void resume() {
		super.resume();
		suspended = false;
		for (LoopMusic song : songs) song.resume();
	}

	@Override public void dispose() {
		for (LoopMusic song : songs) song.dispose();
		super.dispose();
	}

	private final class LoopMusic implements Music {
		private final FileHandle file;
		private LoopStream stream;
		private Music original;
		private OnCompletionListener listener;
		private float volume = 1, pan;
		private boolean looping, playing, resumeOnFocus, disposed;

		LoopMusic(FileHandle file) {
			this.file = file;
		}

		@Override public synchronized void play() {
			if (disposed) return;
			if (suspended) {
				resumeOnFocus = true;
				return;
			}
			if (!looping || original != null) {
				original().play();
			} else if (stream == null) {
				stream = new LoopStream(assets, file.path(), (failed, error) ->
						main.post(() -> fallback(failed, error)));
				applyVolume();
				stream.start();
			} else {
				stream.setPaused(false);
			}
			playing = true;
		}

		// 解码失败可能晚于切曲、退出或后台暂停，不能让旧曲自行恢复。
		private synchronized void fallback(LoopStream failed, Exception error) {
			if (disposed || failed != stream) return;
			Log.w("RadishAudio", "Falling back to Android music for " + file.path(), error);
			try {
				original();
			} catch (RuntimeException unavailable) {
				Log.w("RadishAudio", "Cannot open " + file.path(), unavailable);
				playing = resumeOnFocus = false;
			}
		}

		private Music original() {
			if (original == null) {
				float position = getPosition();
				closeStream();
				original = RadishAudio.super.newMusic(file);
				original.setLooping(looping);
				original.setPan(pan, volume);
				original.setOnCompletionListener(ignored -> {
					OnCompletionListener callback;
					synchronized (LoopMusic.this) {
						callback = disposed ? null : listener;
					}
					if (callback != null) callback.onCompletion(this);
				});
				if (position > 0) original.setPosition(position);
				if (playing) {
					if (suspended) resumeOnFocus = true;
					else original.play();
				}
			}
			return original;
		}

		synchronized void suspend() {
			if (isPlaying()) {
				pause();
				resumeOnFocus = true;
			}
		}

		synchronized void resume() {
			if (resumeOnFocus) {
				resumeOnFocus = false;
				play();
			}
		}

		@Override public synchronized void pause() {
			playing = resumeOnFocus = false;
			if (stream != null) stream.setPaused(true);
			if (original != null) original.pause();
		}

		@Override public synchronized boolean isPlaying() {
			return !disposed && (original == null ? playing : original.isPlaying());
		}

		private void closeStream() {
			if (stream != null) {
				stream.close();
				stream = null;
			}
		}

		@Override public synchronized void stop() {
			playing = resumeOnFocus = false;
			closeStream();
			if (original != null) original.stop();
		}

		@Override public synchronized void dispose() {
			if (disposed) return;
			disposed = true;
			playing = resumeOnFocus = false;
			songs.remove(this);
			closeStream();
			if (original != null) original.dispose();
		}

		@Override public synchronized void setLooping(boolean looping) {
			this.looping = looping;
			if (original != null) original.setLooping(looping);
			else if (!looping && stream != null) original();
		}

		@Override public synchronized boolean isLooping() {
			return looping;
		}

		private void applyVolume() {
			if (original != null) original.setPan(pan, volume);
			if (stream != null) stream.volume(volume * Math.min(1, 1 - pan), volume * Math.min(1, 1 + pan));
		}

		@Override public synchronized void setVolume(float volume) {
			this.volume = volume;
			applyVolume();
		}

		@Override public synchronized float getVolume() {
			return volume;
		}

		@Override public synchronized void setPan(float pan, float volume) {
			this.pan = pan;
			setVolume(volume);
		}

		@Override public synchronized float getPosition() {
			if (original != null) return original.getPosition();
			return stream == null ? 0 : stream.position();
		}

		@Override public synchronized void setPosition(float position) {
			if (!disposed) original().setPosition(position);
		}

		@Override public synchronized void setOnCompletionListener(OnCompletionListener listener) {
			this.listener = listener;
		}
	}
}
