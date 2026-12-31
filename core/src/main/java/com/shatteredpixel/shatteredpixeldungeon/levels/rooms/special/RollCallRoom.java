package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Guard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.RollBell;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

public class RollCallRoom extends RegionalSideRoom {

	public static boolean onThisFloor() {
		return LostPropertyRoom.atOffset(1);
	}

	@Override
	public boolean canConnect(Point p) {
		return super.canConnect(p) && (p.x <= left + 1 || p.x >= right - 1);
	}

	@Override
	public void paint(Level level) {
		Painter.fill(level, this, Terrain.WALL);
		Painter.fill(level, this, 1, Terrain.EMPTY);
		entrance().set(Door.Type.REGULAR);
		int y = top + 3;
		int dir = entrance().x < left + 4 ? 1 : -1;
		int bank = (dir == 1 ? left : right) + y * level.width();
		Painter.fill(level, left + 3, y - 1, 3, 3, Terrain.WALL);
		Guard guard = new Guard();
		guard.pos = bank + 6 * dir;
		guard.state = guard.SLEEPING;
		level.mobs.add(guard);
		RollBell bell = new RollBell();
		bell.pos = bank + 2 * dir;
		bell.guardId = guard.id();
		bell.post = guard.pos;
		level.mobs.add(bell);
		Random.pushGenerator(Dungeon.seed + 0x42454C4CL);
		try {
			level.drop(Generator.randomUsingDefaults(Generator.Category.STONE), bank + 7 * dir).type = Heap.Type.CHEST;
		} finally {
			Random.popGenerator();
		}
	}
}
