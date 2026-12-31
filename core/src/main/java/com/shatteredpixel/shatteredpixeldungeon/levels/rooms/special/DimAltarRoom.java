package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DimAltar;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Point;

public class DimAltarRoom extends RegionalSideRoom {

	public static boolean onThisFloor() {
		return atOffset(0);
	}

	static boolean atOffset(int offset) {
		return selected(4, 0x44494D4CL, offset, 4);
	}

	@Override
	public void paint(Level level) {
		Painter.fill(level, this, Terrain.WALL);
		Painter.fill(level, this, 1, Terrain.EMPTY_SP);
		Point middle = center();
		for (int side : new int[]{-1, 1}) {
			Painter.set(level, middle.x + side, middle.y - 1, Terrain.STATUE);
			Painter.set(level, middle.x + side, middle.y + 1, Terrain.STATUE);
			Painter.set(level, middle.x + side * 2, middle.y - 1, Terrain.WALL);
			Painter.set(level, middle.x + side * 2, middle.y + 1, Terrain.WALL);
		}
		entrance().set(Door.Type.REGULAR);
		Painter.set(level, middle, Terrain.PEDESTAL);
		DimAltar altar = new DimAltar();
		altar.pos = level.pointToCell(middle);
		level.mobs.add(altar);
	}
}
