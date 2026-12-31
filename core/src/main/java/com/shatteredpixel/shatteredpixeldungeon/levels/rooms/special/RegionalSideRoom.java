package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

public abstract class RegionalSideRoom extends SpecialRoom {

	// 只选主线普通层。各区独立抽取，不消耗特殊房牌堆或改变其他区域的抽签。
	protected static boolean selected(int region, long salt) {
		return selected(region, salt, 0);
	}

	// 同区机关以相同的种子抽起点，再按顺序错层，不额外改动原有机关位置。
	protected static boolean selected(int region, long salt, int offset) {
		return selected(region, salt, offset, 3);
	}

	protected static boolean selected(int region, long salt, int offset, int plans) {
		int first = region * Dungeon.layout.stride + 2;
		int boss = (region + 1) * Dungeon.layout.stride;
		if (!Branches.MAIN.equals(Dungeon.branchId) || Dungeon.depth < first || Dungeon.depth >= boss || offset >= plans) return false;
		Random.pushGenerator(Dungeon.seed + salt);
		try {
			int count = boss - first;
			int slot = (Dungeon.depth - first + count - Random.Int(count)) % count;
			// 经典主线只有三个候选层。前两间照旧，末层按种子在其余房间中选一间。
			if (plans > count && slot == count - 1) slot += Random.Int(plans - count + 1);
			return slot == offset;
		} finally {
			Random.popGenerator();
		}
	}

	protected int inward() {
		return entrance().x < left + width() / 2 ? 1 : -1;
	}

	protected int bank(Level level) {
		return (inward() == 1 ? left : right) + (top + height() / 2) * level.width();
	}

	protected void supply(Level level, int cell, Generator.Category category, long salt) {
		Random.pushGenerator(Dungeon.seed + salt);
		try {
			level.drop(Generator.randomUsingDefaults(category), cell).type = Heap.Type.CHEST;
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
