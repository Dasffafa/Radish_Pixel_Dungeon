package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.shatteredpixel.shatteredpixeldungeon.Assets;

/** 普通曲与狂暴变奏共用同一份底轨。只在解码时混入对齐的鼓声，无需另开播放器。 */
public final class MechMix {

	// 只给两首机甲曲缩短预缓冲。把已排队的声音也计入切换的一秒。
	public static final int BUFFER_FRAMES = 3 * 3072;
	static final int FADE_FRAMES = 44100 - BUFFER_FRAMES;
	enum State { OFF, NORMAL, RAGING }
	static volatile State state = State.OFF;

	public static MechMix load(FileHandle file) {
		if (file.type() != Files.FileType.Internal) return null;
		int samples;
		switch (file.path()) {
			case Assets.Music.RADISH + "mech_a.ogg": samples = 330750; break;
			case Assets.Music.RADISH + "mech_b.ogg": samples = 367500; break;
			default: return null;
		}
		try {
			byte[] pcm = file.sibling(file.nameWithoutExtension() + ".pcm").readBytes();
			return pcm.length == samples * 2 ? new MechMix(pcm) : null;
		} catch (GdxRuntimeException missing) {
			return null;
		}
	}

	private final byte[] drums;
	private int frame, amount;
	private int fadeFrames = FADE_FRAMES;

	MechMix(byte[] drums) {
		this.drums = drums;
	}

	// Android 可能按设备的最小缓冲调大队列，另计一块正在提交的采样。
	public void setBufferedFrames(int frames) {
		fadeFrames = Math.max(1, 44100 - frames);
	}

	public void rewind() {
		frame = 0;
	}

	// 输入为 44.1 kHz 双声道。鼓声为 22.05 kHz 单声道、16 位小端，每首重复三段。
	public void mix(byte[] pcm, int bytes) {
		State target = state;
		if (target == State.OFF) amount = 0;
		int frames = bytes / 4;
		if (target != State.RAGING && amount == 0) {
			frame = (frame + frames) % drums.length;
			return;
		}
		for (int i = 0; i < frames; i++) {
			if (target == State.RAGING) amount = Math.min(fadeFrames, amount + 1);
			else amount = Math.max(0, amount - 1);

			int j = frame & ~1;
			int beat = sample(drums, j);
			if ((frame & 1) != 0) {
				int next = j + 2 == drums.length ? 0 : j + 2;
				beat = (beat + sample(drums, next)) / 2;
			}
			if (++frame == drums.length) frame = 0;

			// 在原曲与「84% 底轨 + 鼓声」之间线性渐变。反向切换从当前响度接续。
			float mix = amount / (float)fadeFrames;
			for (int pos = 4 * i; pos < 4 * i + 4; pos += 2) {
				int out = Math.round(sample(pcm, pos) * (1f - 0.16f * mix) + beat * mix);
				out = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, out));
				pcm[pos] = (byte)out;
				pcm[pos + 1] = (byte)(out >> 8);
			}
		}
	}

	private static int sample(byte[] pcm, int pos) {
		return (pcm[pos] & 255) | (pcm[pos + 1] << 8);
	}
}
