package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Searchlight;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Point;

public class SearchlightRoom extends RegionalSideRoom {

	public static boolean onThisFloor() { return LostPropertyRoom.atOffset(3); }

	@Override public int minWidth() { return 11; }
	@Override public int maxWidth() { return 11; }

	@Override
	public boolean canConnect(Point p) {
		return super.canConnect(p) && (p.x <= left + 1 || p.x >= right - 1);
	}

	@Override
	public void paint(Level level) {
		Painter.fill(level, this, Terrain.WALL);
		Painter.fill(level, this, 1, Terrain.EMPTY);
		entrance().set(Door.Type.REGULAR);
		Searchlight light = new Searchlight();
		int w = level.width();
		light.pos = left + 5 + (top + 1) * w;
		level.mobs.add(light);
		Painter.set(level, light.pos - 2 + w, Terrain.STATUE);
		Painter.set(level, light.pos + 2 + 2*w, Terrain.STATUE);
		Painter.set(level, light.pos - 1 + 3*w, Terrain.STATUE);
		Painter.set(level, light.pos + 1 + 3*w, Terrain.STATUE);
		supply(level, bank(level) + inward() * 8, Generator.Category.SCROLL, 0x4C414D50L);
	}
}
