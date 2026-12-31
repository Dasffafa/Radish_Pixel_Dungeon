package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Lodestone;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;

public class MagneticNestRoom extends PassageRoom {

	public static boolean onThisFloor() { return EchoGalleryRoom.atOffset(3); }

	@Override
	public void paint(Level level) {
		Painter.fill(level, this, Terrain.WALL);
		Painter.fill(level, this, 1, Terrain.EMPTY);
		entrance().set(Door.Type.REGULAR);
		int dir = inward(), start = bank(level), w = level.width();
		Lodestone magnet = new Lodestone();
		magnet.pos = start + 6*dir;
		Painter.set(level, magnet.pos, Terrain.PEDESTAL);
		level.mobs.add(magnet);
		Lodestone.Handle handle = new Lodestone.Handle();
		handle.pos = start + 2*dir;
		handle.magnetId = magnet.id();
		level.mobs.add(handle);
		for (int side : new int[]{-1, 1}) {
			Painter.set(level, start + 3*dir + side*w, Terrain.STATUE);
			Painter.set(level, start + 7*dir + side*2*w, Terrain.STATUE);
		}
		// 线索落在两格吸附范围以外，进层时不会直接聚在矿边。
		level.drop(new ThrowingKnife().quantity(1), magnet.pos - 3*dir - 2*w);
		level.drop(new ThrowingKnife().quantity(1), magnet.pos + 3*dir + w);
	}
}
