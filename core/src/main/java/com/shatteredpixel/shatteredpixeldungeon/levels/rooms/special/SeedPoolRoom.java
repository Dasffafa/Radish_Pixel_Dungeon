package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SeedSluice;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

public class SeedPoolRoom extends SpecialRoom {

	public static boolean onThisFloor() {
		if (!Branches.MAIN.equals(Dungeon.branchId) || Dungeon.depth < 2 || Dungeon.depth >= Dungeon.layout.stride) return false;
		Random.pushGenerator(Dungeon.seed + 0x534C5549L);
		try {
			return Dungeon.depth == 2 + Random.Int(Dungeon.layout.stride - 2);
		} finally {
			Random.popGenerator();
		}
	}

	@Override public int minWidth() { return 9; }
	@Override public int maxWidth() { return 9; }
	@Override public int minHeight() { return 7; }
	@Override public int maxHeight() { return 7; }
	@Override public boolean canPlaceTrap(Point p) { return false; }
	@Override public boolean canPlaceWater(Point p) { return false; }
	@Override public boolean canPlaceGrass(Point p) { return false; }

	@Override
	public void paint(Level level) {
		Painter.fill(level, this, Terrain.WALL);
		Painter.fill(level, this, 1, Terrain.EMPTY);
		Point middle = center();
		for (int side : new int[]{-1, 1}) {
			Painter.fill(level, left + 1, middle.y + 2 * side, 7, 1, Terrain.WATER);
			Painter.set(level, middle.x, middle.y + side, Terrain.WATER);
			Painter.set(level, middle.x - 2, middle.y + side, Terrain.WALL);
			Painter.set(level, middle.x + 2, middle.y + side, Terrain.WALL);
		}
		entrance().set(Door.Type.REGULAR);
		Painter.set(level, middle, Terrain.PEDESTAL);
		SeedSluice gate = new SeedSluice();
		gate.pos = level.pointToCell(middle);
		gate.fill();
		level.mobs.add(gate);
	}
}
