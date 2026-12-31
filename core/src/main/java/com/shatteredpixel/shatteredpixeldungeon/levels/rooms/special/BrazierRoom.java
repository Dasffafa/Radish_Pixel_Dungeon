package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ReturnBrazier;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;

public class BrazierRoom extends PassageRoom {

	public static boolean onThisFloor() { return DimAltarRoom.atOffset(3); }

	@Override
	public void paint(Level level) {
		Painter.fill(level, this, Terrain.WALL);
		Painter.fill(level, this, 1, Terrain.EMPTY);
		entrance().set(Door.Type.REGULAR);
		int start = bank(level), dir = inward(), w = level.width();
		ReturnBrazier bowl = new ReturnBrazier();
		bowl.pos = start + 7*dir;
		ReturnBrazier.Cord cord = new ReturnBrazier.Cord();
		cord.pos = start + 2*dir;
		cord.brazier = bowl.pos;
		for (int y : new int[]{-2, 2}) {
			Painter.set(level, start + 2*dir + y*w, Terrain.WALL);
			Painter.set(level, start + 9*dir + y*w, Terrain.WALL);
			for (int x = 4; x <= 7; x++) Painter.set(level, start + x*dir + y*w, Terrain.EMBERS);
		}
		for (int y = -1; y <= 1; y++) {
			Painter.set(level, start + 4*dir + y*w, Terrain.EMBERS);
			Painter.set(level, start + 8*dir + y*w, Terrain.EMBERS);
		}
		Painter.set(level, bowl.pos, Terrain.EMPTY_SP);
		Painter.set(level, cord.pos, Terrain.EMPTY_SP);
		level.mobs.add(cord);
		level.mobs.add(bowl);
	}
}
