package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.StonePress;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Point;

public class StonePressRoom extends RegionalSideRoom {

	public static boolean onThisFloor() {
		int archive = ArchiveRoom.floor();
		if (archive < 0) return false;
		int first = 3 * Dungeon.layout.stride + 2;
		int count = Dungeon.layout.stride - 2;
		return Dungeon.depth == first + (archive - first + 1) % count;
	}

	@Override
	public void paint(Level level) {
		Painter.fill(level, this, Terrain.WALL);
		Painter.fill(level, this, 1, Terrain.EMPTY_SP);
		Point middle = center();
		entrance().set(Door.Type.REGULAR);
		for (int dx : new int[]{-2, 2}) {
			for (int dy : new int[]{-1, 1}) {
				Painter.set(level, middle.x + dx, middle.y + dy, Terrain.STATUE);
			}
		}
		Painter.set(level, middle, Terrain.PEDESTAL);
		StonePress press = new StonePress();
		press.pos = level.pointToCell(middle);
		level.mobs.add(press);
		Point step = entrance();
		int x = Math.max(left + 1, Math.min(right - 1, step.x));
		int y = Math.max(top + 1, Math.min(bottom - 1, step.y));
		level.drop(press.fill(), x + y * level.width());
	}
}
