package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.EchoStone;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

public class EchoGalleryRoom extends RegionalSideRoom {

	public static boolean onThisFloor() {
		return atOffset(0);
	}

	static boolean atOffset(int offset) {
		return selected(2, 0x4543484FL, offset, 4);
	}

	@Override
	public void paint(Level level) {
		Painter.fill(level, this, Terrain.WALL);
		Painter.fill(level, this, 1, Terrain.EMPTY_SP);
		Point middle = center();
		Painter.set(level, middle.x - 2, middle.y - 1, Terrain.STATUE);
		Painter.set(level, middle.x + 2, middle.y - 1, Terrain.STATUE);
		entrance().set(Door.Type.REGULAR);
		int center = level.pointToCell(middle);
		int[] cells = {center - 2, center - level.width(), center + 2};
		int rich = Random.Int(cells.length);
		for (int i = 0; i < cells.length; i++) {
			EchoStone.Vein vein = new EchoStone.Vein();
			vein.pos = cells[i];
			vein.rich = i == rich;
			Painter.set(level, vein.pos, Terrain.PEDESTAL);
			level.mobs.add(vein);
		}
		EchoStone stone = new EchoStone();
		stone.pos = center;
		Painter.set(level, center, Terrain.PEDESTAL);
		level.mobs.add(stone);
	}
}
