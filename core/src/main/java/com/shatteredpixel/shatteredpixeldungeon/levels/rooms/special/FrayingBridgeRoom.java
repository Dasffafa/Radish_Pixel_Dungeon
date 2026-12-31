package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.BridgeSign;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;

public class FrayingBridgeRoom extends PassageRoom {

	public static boolean onThisFloor() { return DimAltarRoom.atOffset(1); }

	@Override
	public void paint(Level level) {
		Painter.fill(level, this, Terrain.WALL);
		Painter.fill(level, this, 1, Terrain.EMPTY);
		entrance().set(Door.Type.REGULAR);
		int start = bank(level), dir = inward(), w = level.width();
		// 两岸始终连着北侧石路，南侧栈道断尽也不会隔断入口和宝箱。
		for (int x = 2; x <= 8; x++) {
			for (int y = -1; y <= 2; y++) {
				Painter.set(level, start + x*dir + y*w, y == 1 ? Terrain.EMPTY_SP : Terrain.CHASM);
			}
		}
		BridgeSign sign = new BridgeSign();
		sign.pos = start + 2*dir;
		sign.first = (left+2) + (top+4)*w;
		Painter.set(level, sign.pos, Terrain.PEDESTAL);
		level.mobs.add(sign);
		supply(level, start + 9*dir, Generator.Category.STONE, 0x5350414EL);
	}
}
