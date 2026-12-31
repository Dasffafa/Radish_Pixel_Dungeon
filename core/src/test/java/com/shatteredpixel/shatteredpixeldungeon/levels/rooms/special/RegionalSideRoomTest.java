package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.watabou.noosa.Game;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.function.BooleanSupplier;

import static org.junit.Assert.*;

public class RegionalSideRoomTest {

	@BeforeClass
	public static void initializeVersion() {
		Game.version = "test";
	}

	@Test
	public void distinctSlotsWithoutStarvingClassicRooms() {
		FloorLayout oldLayout = Dungeon.layout;
		int oldDepth = Dungeon.depth;
		long oldSeed = Dungeon.seed;
		String oldBranch = Dungeon.branchId;
		try {
			for (FloorLayout layout : FloorLayout.values()) {
				Dungeon.layout = layout;
				verify(0, SeedPoolRoom::onThisFloor, BaitBayRoom::onThisFloor, SpillwayRoom::onThisFloor, FloodWellRoom::onThisFloor);
				verify(1, LostPropertyRoom::onThisFloor, RollCallRoom::onThisFloor, BalanceRoom::onThisFloor, SearchlightRoom::onThisFloor);
				verify(2, EchoGalleryRoom::onThisFloor, LastCartRoom::onThisFloor, TwinVentsRoom::onThisFloor, MagneticNestRoom::onThisFloor);
				verify(3, ArchiveRoom::onThisFloor, StonePressRoom::onThisFloor, SlagRoom::onThisFloor, ClockHallRoom::onThisFloor);
				verify(4, DimAltarRoom::onThisFloor, FrayingBridgeRoom::onThisFloor, ShadowRoom::onThisFloor, BrazierRoom::onThisFloor);
			}
		} finally {
			Dungeon.layout = oldLayout;
			Dungeon.depth = oldDepth;
			Dungeon.seed = oldSeed;
			Dungeon.branchId = oldBranch;
		}
	}

	private void verify(int region, BooleanSupplier... rooms) {
		int stride = Dungeon.layout.stride;
		int seen = 0;
		for (int seed = 1; seed <= 32; seed++) {
			Dungeon.seed = seed * 7919L;
			int used = 0;
			for (int d = 1; d <= stride; d++) {
				Dungeon.depth = region * stride + d;
				int floor = 0;
				for (int i = 0; i < rooms.length; i++) {
					Dungeon.branchId = Branches.VAULT;
					assertFalse(rooms[i].getAsBoolean());
					Dungeon.branchId = Branches.MAIN;
					if (rooms[i].getAsBoolean()) floor |= 1 << i;
				}
				assertEquals(d == 1 || d == stride ? 0 : 1, Integer.bitCount(floor));
				assertEquals(0, used & floor);
				used |= floor;
			}
			assertEquals(3, used & 3);
			seen |= used;
		}
		assertEquals(15, seen);
	}
}
