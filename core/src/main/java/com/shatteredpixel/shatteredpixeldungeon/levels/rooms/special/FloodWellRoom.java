package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.FloodGate;
import com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlink;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;

public class FloodWellRoom extends PassageRoom {

	public static boolean onThisFloor() { return SeedPoolRoom.atOffset(3); }

	@Override
	public void paint(Level level) {
		Painter.fill(level, this, Terrain.WALL);
		Painter.fill(level, this, 1, Terrain.EMPTY);
		entrance().set(Door.Type.REGULAR);
		int dir = inward();
		int from = bank(level);
		for (int y = -2; y <= 2; y++) {
			int row = from + y * level.width();
			if (y != 0) {
				for (int x = 2; x <= 8; x++) Painter.set(level, row + x * dir, Terrain.WATER);
			}
			Painter.set(level, row + 9 * dir, Terrain.CHASM);
		}
		FloodGate gate = new FloodGate();
		gate.pos = from + 8 * dir;
		gate.dir = dir;
		level.mobs.add(gate);
		level.drop(new StoneOfBlink(), from + 2 * dir - level.width());
		level.drop(new EnergyCrystal(1), from + 2 * dir + level.width());
	}
}
