package com.shatteredpixel.shatteredpixeldungeon.levels.branches;

import com.watabou.utils.Bundle;
import org.junit.Test;

import static org.junit.Assert.*;

public class FloorLayoutTest {
	@Test public void anchorsRoundTripWithoutAliasingBossFloors() {
		for (FloorLayout layout : FloorLayout.values()) {
			for (int old = 1; old <= 26; old++) {
				int actual = layout.at(old);
				assertEquals(old, layout.rules(actual));
				assertEquals(old % 5 == 0, layout.boss(actual));
				assertEquals(old != 26 && old % 5 == 1, layout.first(actual));
				assertEquals((old-1)/5, layout.region(actual));
			}
			assertEquals(layout.last, layout.at(26));
			assertFalse(layout.boss(0));
			assertFalse(layout.first(0));
			assertFalse(layout.boss(layout.last));
		}
	}

	@Test public void fifthOrdinaryFloorSharesOnlyScalingWithFourth() {
		for (int extra = 5; extra <= 29; extra += 6) {
			FloorLayout expanded = FloorLayout.EXPANDED;
			assertEquals(5, expanded.floor(extra));
			assertEquals(expanded.rules(extra - 1), expanded.rules(extra));
			assertEquals(extra - 1, expanded.at(expanded.rules(extra)));
			assertFalse(expanded.boss(extra));
			assertTrue(expanded.boss(extra + 1));
		}
	}

	@Test public void absentFieldMeansClassicAndNewSavesRecordTheirOwnLayout() {
		assertSame(FloorLayout.CLASSIC, FloorLayout.read(new Bundle()));
		for (FloorLayout layout : FloorLayout.values()) {
			Bundle bundle = new Bundle();
			layout.store(bundle);
			assertSame(layout, FloorLayout.read(bundle));
		}
	}

	@Test(expected = IllegalArgumentException.class)
	public void invalidSaveDoesNotSilentlyPickAnotherLayout() {
		Bundle bundle = new Bundle();
		bundle.put(FloorLayout.KEY, 7);
		FloorLayout.read(bundle);
	}
}
