package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Piranha;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.FishFeeder;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

public class BaitBayRoom extends RegionalSideRoom {

	public static boolean onThisFloor() {
		return SeedPoolRoom.atOffset(1);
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
		for (int x = 3; x <= 7; x++) {
			for (int dy = -2; dy <= 2; dy++) {
				boolean rock = (x == 4 || x == 5) && Math.abs(dy) <= 1;
				Painter.set(level, bank + x * dir + dy * level.width(), rock ? Terrain.WALL : Terrain.WATER);
			}
		}
		FishFeeder feeder = new FishFeeder();
		feeder.pos = bank + 2 * dir;
		feeder.bait = bank + 3 * dir + 2 * level.width();
		level.mobs.add(feeder);
		Piranha fish = new Piranha();
		fish.pos = bank + 6 * dir;
		level.mobs.add(fish);
		feeder.fishId = fish.id();
		Random.pushGenerator(Dungeon.seed + 0x424159L);
		try {
			level.drop(Generator.randomUsingDefaults(Generator.Category.POTION), bank + 7 * dir);
		} finally {
			Random.popGenerator();
		}
	}
}
