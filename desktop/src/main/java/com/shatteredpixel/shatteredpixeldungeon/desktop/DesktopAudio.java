package com.shatteredpixel.shatteredpixeldungeon.desktop;

import com.badlogic.gdx.backends.lwjgl3.audio.Ogg;
import com.badlogic.gdx.backends.lwjgl3.audio.OpenALLwjgl3Audio;
import com.badlogic.gdx.backends.lwjgl3.audio.OpenALMusic;
import com.badlogic.gdx.files.FileHandle;
import com.shatteredpixel.shatteredpixeldungeon.effects.MechMix;

final class DesktopAudio extends OpenALLwjgl3Audio {

	@Override public OpenALMusic newMusic(FileHandle file) {
		MechMix mix = MechMix.load(file);
		return mix == null ? super.newMusic(file) : new MechTrack(this, file, mix);
	}

	private static final class MechTrack extends Ogg.Music {
		private final MechMix mix;
		// OpenALMusic 预读三个缓冲区。只缩短机甲曲每次提交的数据。
		private final byte[] block = new byte[4 * MechMix.BUFFER_FRAMES / 3];

		MechTrack(DesktopAudio audio, FileHandle file, MechMix mix) {
			super(audio, file);
			this.mix = mix;
		}

		@Override public int read(byte[] pcm) {
			if (!isLooping()) return super.read(pcm);
			byte[] data = pcm.length > block.length ? block : pcm;
			int n = super.read(data);
			if (n > 0) {
				mix.mix(data, n);
				if (data != pcm) System.arraycopy(data, 0, pcm, 0, n);
			}
			return n;
		}

		@Override protected void loop() {
			mix.rewind();
			super.loop();
		}

		@Override public void reset() {
			mix.rewind();
			super.reset();
		}
	}
}
