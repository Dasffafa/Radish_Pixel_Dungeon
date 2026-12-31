package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.LostProperty;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Point;

public class LostPropertyRoom extends RegionalSideRoom {

	public static boolean onThisFloor() {
		return atOffset(0);
	}

	static boolean atOffset(int offset) {
		return selected(1, 0x4C4F5354L, offset, 4);
	}

	@Override
	public void paint(Level level) {
		Painter.fill(level, this, Terrain.WALL);
		Painter.fill(level, this, 1, Terrain.EMPTY_SP);
		Point middle = center();
		for (int side : new int[]{-1, 1}) {
			Painter.set(level, middle.x, middle.y + side, Terrain.WALL);
			Painter.set(level, middle.x + 2 * side, middle.y, Terrain.STATUE);
		}
		entrance().set(Door.Type.REGULAR);
		Painter.set(level, middle, Terrain.PEDESTAL);
		LostProperty desk = new LostProperty();
		desk.pos = level.pointToCell(middle);
		desk.fill();
		level.mobs.add(desk);
	}
}
