package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SeedSluice;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Point;

public class SeedPoolRoom extends RegionalSideRoom {

	public static boolean onThisFloor() {
		return atOffset(0);
	}

	static boolean atOffset(int offset) {
		return selected(0, 0x534C5549L, offset, 4);
	}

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
