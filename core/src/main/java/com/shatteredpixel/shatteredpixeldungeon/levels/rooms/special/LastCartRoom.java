package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.OreCart;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

public class LastCartRoom extends RegionalSideRoom {

	public static boolean onThisFloor() { return EchoGalleryRoom.atOffset(1); }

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
		int dir = inward(), bank = bank(level), w = level.width();
		for (int i = 2; i <= 4; i++) Painter.set(level, bank + i*dir, Terrain.EMPTY_SP);
		for (int i = -2; i <= 2; i++) Painter.set(level, bank + 4*dir + i*w, Terrain.EMPTY_SP);
		for (int i = 5; i <= 9; i++) {
			if (i <= 8) Painter.set(level, bank + i*dir - 2*w, Terrain.EMPTY_SP);
			Painter.set(level, bank + i*dir + 2*w, i < 8 ? Terrain.EMPTY_SP : Terrain.WALL);
			if (i >= 6) Painter.set(level, bank + i*dir + w, Terrain.WALL);
			if (i == 6 || i == 7) Painter.set(level, bank + i*dir - w, Terrain.WALL);
		}
		OreCart cart = new OreCart();
		cart.start = cart.pos = bank + 2*dir;
		cart.dir = dir;
		Random.pushGenerator(Dungeon.seed + 0x43415254L);
		try {
			cart.coins = Random.IntRange(50, 75);
		} finally {
			Random.popGenerator();
		}
		level.mobs.add(cart);
		OreCart.Turnout lever = new OreCart.Turnout();
		lever.pos = bank + 5*dir;
		lever.cartId = cart.id();
		level.mobs.add(lever);
	}
}
