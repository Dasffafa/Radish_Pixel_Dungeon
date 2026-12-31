package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlagValve;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Point;

public class SlagRoom extends RegionalSideRoom {

	public static boolean onThisFloor() {
		return ArchiveRoom.atOffset(2);
	}

	@Override
	public void paint(Level level) {
		Painter.fill(level, this, Terrain.WALL);
		Painter.fill(level, this, 1, Terrain.EMPTY_SP);
		Point middle = center();
		entrance().set(Door.Type.REGULAR);
		Painter.fill(level, left + 2, middle.y, SlagValve.LENGTH, 1, Terrain.EMBERS);
		Painter.set(level, right - 1, middle.y, Terrain.PEDESTAL);
		SlagValve valve = new SlagValve();
		valve.pos = left + 2 + (middle.y - 1) * level.width();
		level.mobs.add(valve);
	}
}
