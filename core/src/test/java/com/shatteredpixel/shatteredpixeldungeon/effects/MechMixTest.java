package com.shatteredpixel.shatteredpixeldungeon.effects;

import org.junit.After;
import org.junit.Test;

import static org.junit.Assert.*;

public class MechMixTest {
	@After public void stop() {
		MechMix.state = MechMix.State.OFF;
	}

	private static int sample(byte[] pcm, int frame) {
		return (pcm[4 * frame] & 255) | (pcm[4 * frame + 1] << 8);
	}

	@Test public void silentLayerFollowsTheMusicClock() {
		MechMix mix = new MechMix(new byte[]{0, 0, 0, 32, 0, 64});
		byte[] plain = {12, 34, 56, 78};
		MechMix.state = MechMix.State.NORMAL;
		mix.mix(plain, plain.length);
		assertArrayEquals(new byte[]{12, 34, 56, 78}, plain);
		MechMix.state = MechMix.State.RAGING;
		byte[] fade = new byte[4 * MechMix.FADE_FRAMES];
		mix.mix(fade, fade.length);
		byte[] heard = new byte[4];
		mix.mix(heard, 4);
		assertEquals(4096, sample(heard, 0));
		mix.rewind();
		heard = new byte[12];
		mix.mix(heard, 12);
		assertEquals(0, sample(heard, 0));
		assertEquals(4096, sample(heard, 1));
		assertEquals(8192, sample(heard, 2));
	}

	@Test public void reversesWithoutJumpingOrRestarting() {
		MechMix mix = new MechMix(new byte[]{0, 64});
		MechMix.state = MechMix.State.RAGING;
		byte[] rise = new byte[4 * (MechMix.FADE_FRAMES / 2)];
		mix.mix(rise, rise.length);
		MechMix.state = MechMix.State.NORMAL;
		byte[] fall = new byte[rise.length];
		mix.mix(fall, fall.length);
		assertEquals(8192, sample(rise, rise.length / 4 - 1));
		assertEquals(8192, sample(fall, 0), 1);
		assertEquals(0, sample(fall, fall.length / 4 - 1));
	}

	@Test public void androidReservesSpaceForTheBlockBeingWritten() {
		MechMix mix = new MechMix(new byte[]{-1, 127});
		int queued = 9216 + 512;
		mix.setBufferedFrames(queued);
		MechMix.state = MechMix.State.RAGING;
		byte[] ramp = new byte[4 * (44100 - queued)];
		mix.mix(ramp, ramp.length);
		assertEquals(32766, sample(ramp, ramp.length / 4 - 2));
		assertEquals(32767, sample(ramp, ramp.length / 4 - 1));
	}

	@Test public void overdriveDoesNotSpillIntoPreview() {
		MechMix mix = new MechMix(new byte[]{-1, 127});
		MechMix.state = MechMix.State.RAGING;
		byte[] rise = new byte[4 * MechMix.FADE_FRAMES];
		mix.mix(rise, rise.length);
		assertEquals(44100, MechMix.BUFFER_FRAMES + MechMix.FADE_FRAMES);
		byte[] loud = {-1, 127, -1, 127};
		mix.mix(loud, 4);
		assertEquals(32767, sample(loud, 0));
		MechMix.state = MechMix.State.OFF;
		byte[] plain = {1, 2, 3, 4};
		mix.mix(plain, 4);
		assertArrayEquals(new byte[]{1, 2, 3, 4}, plain);
	}
}
