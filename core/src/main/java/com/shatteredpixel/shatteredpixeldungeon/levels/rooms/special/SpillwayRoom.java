package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WaterValve;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Point;

public class SpillwayRoom extends RegionalSideRoom {

	public static boolean onThisFloor() { return SeedPoolRoom.atOffset(2); }

	@Override public int minWidth() { return 11; }
	@Override public int maxWidth() { return 11; }

	@Override
	public boolean canConnect(Point p) {
		return super.canConnect(p) && (p.x <= left + 1 || p.x >= right - 1);
	}

	@Override
	public void paint(Level level) {
		Painter.fill(level, this, Terrain.WALL);
		entrance().set(Door.Type.REGULAR);
		int dir = inward();
		int from = bank(level);
		Painter.fill(level, dir == 1 ? left + 1 : right - 2, top + 1, 2, 5, Terrain.EMPTY);
		Painter.fill(level, dir == 1 ? right - 2 : left + 1, top + 1, 2, 5, Terrain.WATER);
		WaterValve valve = new WaterValve();
		valve.pos = from + 2 * dir - level.width();
		valve.dir = dir;
		level.mobs.add(valve);
		for (int i = 0; i < WaterValve.LENGTH; i++) {
			int cell = from + (i + 3) * dir;
			Painter.set(level, cell, Terrain.EMPTY_SP);
			Blob.seed(cell, 3, Fire.class, level);
		}
		supply(level, from + 9 * dir, Generator.Category.POTION, 0x5350494CL);
	}
}
