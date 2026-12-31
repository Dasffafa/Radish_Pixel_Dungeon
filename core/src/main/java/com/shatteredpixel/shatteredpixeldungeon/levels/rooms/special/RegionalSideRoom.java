package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

public abstract class RegionalSideRoom extends SpecialRoom {

	// 只选主线普通层。各区独立抽取，不消耗特殊房牌堆或改变其他区域的抽签。
	protected static boolean selected(int region, long salt) {
		return Dungeon.depth > 0 && Dungeon.depth == selectedDepth(region, salt);
	}

	protected static int selectedDepth(int region, long salt) {
		int first = region * Dungeon.layout.stride + 2;
		int boss = (region + 1) * Dungeon.layout.stride;
		if (!Branches.MAIN.equals(Dungeon.branchId) || Dungeon.depth < first || Dungeon.depth >= boss) return -1;
		Random.pushGenerator(Dungeon.seed + salt);
		try {
			return first + Random.Int(boss - first);
		} finally {
			Random.popGenerator();
		}
	}

	@Override public int minWidth() { return 9; }
	@Override public int maxWidth() { return 9; }
	@Override public int minHeight() { return 7; }
	@Override public int maxHeight() { return 7; }
	@Override public boolean canPlaceTrap(Point p) { return false; }
	@Override public boolean canPlaceWater(Point p) { return false; }
	@Override public boolean canPlaceGrass(Point p) { return false; }
}
