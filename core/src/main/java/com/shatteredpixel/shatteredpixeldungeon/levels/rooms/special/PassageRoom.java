package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.watabou.utils.Point;

/* 入口贴着一岸，另一岸布置出口或奖励。根据实际门位左右镜像。 */
public abstract class PassageRoom extends RegionalSideRoom {

	@Override public int minWidth() { return 11; }
	@Override public int maxWidth() { return minWidth(); }

	@Override
	public boolean canConnect(Point p) {
		return super.canConnect(p) && (p.x <= left + 1 || p.x >= right - 1);
	}

	protected int inward() {
		return entrance().x < left + width() / 2 ? 1 : -1;
	}

	protected int bank(Level level) {
		return (inward() == 1 ? left : right) + (top + height() / 2) * level.width();
	}
}
