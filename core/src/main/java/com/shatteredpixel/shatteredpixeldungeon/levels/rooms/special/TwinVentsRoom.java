package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VentWheel;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Point;

public class TwinVentsRoom extends RegionalSideRoom {

	public static boolean onThisFloor() { return EchoGalleryRoom.atOffset(2); }

	@Override public int minWidth() { return 13; }
	@Override public int maxWidth() { return 13; }

	@Override
	public boolean canConnect(Point p) {
		return super.canConnect(p) && (p.x <= left + 1 || p.x >= right - 1);
	}

	@Override
	public void paint(Level level) {
		Painter.fill(level, this, Terrain.WALL);
		entrance().set(Door.Type.REGULAR);
		int w = level.width(), dir = inward(), bank = bank(level);
		Painter.fill(level, left + 1, top + 1, 2, 5, Terrain.EMPTY);
		Painter.fill(level, right - 2, top + 1, 2, 5, Terrain.EMPTY);
		Painter.fill(level, left + 3, top + 2, 2, 1, Terrain.EMPTY);
		Painter.fill(level, right - 4, top + 2, 2, 1, Terrain.EMPTY);
		Painter.fill(level, left + 4, top + 4, 5, 1, Terrain.EMPTY_SP);
		int center = bank + 6*dir;
		for (int side : new int[]{-1, 1}) {
			Painter.set(level, center + side*2, Terrain.EMPTY);
			Painter.set(level, center + side, Terrain.EMPTY_WELL);
		}
		VentWheel inlet = new VentWheel();
		inlet.pos = bank + 2 * dir;
		inlet.dir = dir;
		level.mobs.add(inlet);
		VentWheel outlet = new VentWheel();
		outlet.pos = bank + 10 * dir;
		outlet.controllerId = inlet.id();
		level.mobs.add(outlet);
		supply(level, bank + 11*dir - w, Generator.Category.POTION, 0x56454E54L);
	}
}
