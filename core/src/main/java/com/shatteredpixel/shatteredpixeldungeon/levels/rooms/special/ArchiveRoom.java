package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ArchiveDesk;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Point;

public class ArchiveRoom extends RegionalSideRoom {

	public static boolean onThisFloor() {
		return Dungeon.depth > 0 && Dungeon.depth == floor();
	}

	static int floor() {
		return selectedDepth(3, 0x46494C45L);
	}

	@Override
	public void paint(Level level) {
		Painter.fill(level, this, Terrain.WALL);
		Painter.fill(level, this, 1, Terrain.EMPTY_SP);
		Point middle = center();
		for (int side : new int[]{-1, 1}) {
			Painter.fill(level, left + 2, middle.y + side, 2, 1, Terrain.BOOKSHELF);
			Painter.fill(level, right - 3, middle.y + side, 2, 1, Terrain.BOOKSHELF);
		}
		entrance().set(Door.Type.REGULAR);
		Painter.set(level, middle, Terrain.PEDESTAL);
		ArchiveDesk desk = new ArchiveDesk();
		desk.pos = level.pointToCell(middle);
		desk.fill();
		level.mobs.add(desk);
	}
}
