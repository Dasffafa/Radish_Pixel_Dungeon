package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoors;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Point;

public class BalanceRoom extends RegionalSideRoom {

	public static boolean onThisFloor() { return LostPropertyRoom.atOffset(2); }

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
		int dir = inward(), start = bank(level), w = level.width();
		int bars = start + dir * 3, gate = start + dir * 6;
		Painter.set(level, bars - w * 2, Terrain.WALL);
		Painter.set(level, bars - w, Terrain.STATUE);
		Painter.set(level, bars, Terrain.CHASM);
		Painter.set(level, bars + w, Terrain.STATUE);
		for (int y : new int[]{-2, -1, 1, 2}) Painter.set(level, gate + y * w, Terrain.WALL);
		int outside = start + 2 * dir, inside = gate + dir;
		Painter.set(level, outside, Terrain.PEDESTAL);
		Painter.set(level, inside, Terrain.PEDESTAL);
		Painter.set(level, gate, Terrain.DOOR);
		SpecialDoors.addPressure(level, gate, outside, inside);
		supply(level, gate + dir * 2, Generator.Category.STONE, 0x5343414CL);
	}
}
