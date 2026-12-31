package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ShadowTablet;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoors;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;

public class ShadowRoom extends PassageRoom {

	public static boolean onThisFloor() { return DimAltarRoom.atOffset(2); }

	@Override public int minWidth() { return 13; }

	@Override
	public void paint(Level level) {
		Painter.fill(level, this, Terrain.WALL);
		Painter.fill(level, this, 1, Terrain.EMPTY);
		entrance().set(Door.Type.REGULAR);
		int start = bank(level), dir = inward(), w = level.width();
		ShadowTablet tablet = new ShadowTablet();
		tablet.pos = start + 2*dir - w;
		int plate = start + 5*dir;
		tablet.gate = plate + 4*dir;
		for (int y : new int[]{-2, -1, 1, 2}) Painter.set(level, tablet.gate + y*w, Terrain.WALL);
		for (int y : new int[]{-2, 2}) Painter.set(level, plate + y*w, Terrain.WALL);
		Painter.set(level, tablet.pos, Terrain.EMPTY_SP);
		Painter.set(level, plate, Terrain.EMPTY_SP);
		Painter.set(level, tablet.gate, Terrain.DOOR);
		level.mobs.add(tablet);
		SpecialDoors.addShadow(level, tablet.gate, plate);
	}
}
