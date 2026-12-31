package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ClockHand;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;

public class ClockHallRoom extends PassageRoom {

	public static boolean onThisFloor() { return ArchiveRoom.atOffset(3); }

	@Override public int minHeight() { return 9; }
	@Override public int maxHeight() { return minHeight(); }

	@Override
	public void paint(Level level) {
		Painter.fill(level, this, Terrain.WALL);
		Painter.fill(level, this, 1, Terrain.EMPTY);
		entrance().set(Door.Type.REGULAR);
		int dir = inward(), w = level.width();
		ClockHand hand = new ClockHand();
		hand.pos = bank(level) + 5*dir;
		hand.landing = level.pointToCell(pointInside(entrance(), 1));
		Painter.set(level, hand.pos, Terrain.PEDESTAL);
		level.mobs.add(hand);
		for (int sign : new int[]{-1, 1}) {
			Painter.set(level, hand.pos + sign*3, Terrain.STATUE);
			Painter.set(level, hand.pos + sign*(2*w+1), Terrain.STATUE);
			Painter.set(level, hand.pos + sign*(2*w-1), Terrain.STATUE);
		}
		supply(level, hand.pos + 4*dir, Generator.Category.SCROLL, 0x434C4F43L);
	}
}
