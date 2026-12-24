package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.watabou.noosa.Game;
import rpdtest.H;
import rpdtest.Scenario;

public class TenguKeys implements Scenario {
	public String describe() { return "天狗牢房按实际楼层开门，兼容扩层旧档的地面和手册钥匙"; }

	private static final int DOOR = 23 * 32 + 10;

	private Heap heap() {
		for (Heap heap : Dungeon.level.heaps.valueList()) {
			for (Item item : heap.items) if (item instanceof IronKey) return heap;
		}
		throw new AssertionError("天狗钥匙未生成");
	}

	private void saveAsOld(H h) {
		int version = Game.versionCode;
		try {
			Game.versionCode = 2608081;
			h.saveAndReload();
		} finally {
			Game.versionCode = version;
		}
	}

	private void unlock(H h, int expected10) {
		h.placeHero(DOOR - 32);
		h.tap(DOOR);
		h.check(h.get(() -> Dungeon.level.map[DOOR] != Terrain.LOCKED_DOOR
				&& Notes.keyCount(new IronKey(10)) == expected10 && Notes.keyCount(new IronKey(12)) == 0),
				"点门只消耗一把本层钥匙");
		h.tap(DOOR);
		h.check(h.heroPos() == DOOR, "能实际走进牢门");
	}

	private void resetCell(H h) {
		h.gotoLevel(11, null);
		h.gotoLevel(12, PrisonBossLevel.class);
		int pos = h.get(() -> heap().pos);
		h.placeHero(pos);
		h.tap(pos);
		h.require(h.get(() -> Notes.keyCount(new IronKey(12)) == 1), "独立牢房实际拾取本层钥匙");
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "BOS-KEY-RPD");
		h.gotoLevel(12, PrisonBossLevel.class);
		IronKey other = new IronKey(10);
		other.branchId = Branches.VAULT;
		h.world("旧档中钥匙尚未拾取", () -> {
			IronKey key = (IronKey) heap().peek();
			h.check(key.depth == 12 && key.branchId.equals(Branches.MAIN), "扩层天狗生成主线十二层钥匙");
			key.depth = 10;
			Notes.add(new IronKey(10));
			Notes.add(other);
		});
		saveAsOld(h);
		h.check(h.get(() -> ((IronKey) heap().peek()).depth == 12 && Notes.keyCount(new IronKey(10)) == 1
				&& Notes.keyCount(new IronKey(12)) == 0), "只修正地面钥匙，不动手册");
		int cell = h.get(() -> heap().pos);
		h.placeHero(cell);
		h.tap(cell);
		h.check(h.get(() -> Notes.keyCount(new IronKey(12)) == 1), "实际拾取登记在十二层");
		unlock(h, 1);
		h.screenshot("ground-key");
		resetCell(h);
		h.world("模拟已拾取错层钥匙，混有正常十层钥匙", () -> {
			if (Notes.remove(new IronKey(12))) Notes.add(new IronKey(10));
			h.require(Notes.keyCount(new IronKey(10)) == 2, "同层两把");
		});
		saveAsOld(h);
		h.saveAndReload();
		h.check(h.get(() -> Notes.keyCount(new IronKey(10)) == 1 && Notes.keyCount(other) == 1
				&& Notes.keyCount(new IronKey(12)) == 1), "重载只迁移一把，其他分支和十层钥匙不变");
		unlock(h, 1);
		h.screenshot("carried-key");
		resetCell(h);
		h.world("旧档中错层钥匙已在十层消耗", () -> {
			Notes.remove(new IronKey(10));
			Notes.remove(new IronKey(12));
		});
		saveAsOld(h);
		h.check(h.get(() -> Notes.keyCount(new IronKey(10)) == 0 && Notes.keyCount(other) == 1
				&& Notes.keyCount(new IronKey(12)) == 1), "手册和地上均没有钥匙时恢复唯一牢门钥匙");
		h.world("保留正常十层钥匙", () -> Notes.add(new IronKey(10)));
		unlock(h, 1);
		h.screenshot("spent-key");
		saveAsOld(h);
		h.check(h.get(() -> Notes.keyCount(new IronKey(10)) == 1 && Notes.keyCount(new IronKey(12)) == 0),
				"门已打开，不再改动手册");
		h.world("切换到五层一区旧档规则", () -> {
			Notes.remove(new IronKey(10));
			Notes.remove(other);
			Dungeon.layout = FloorLayout.CLASSIC;
		});
		h.gotoLevel(10, PrisonBossLevel.class);
		saveAsOld(h);
		h.check(h.get(() -> ((IronKey) heap().peek()).depth == 10), "旧路线仍为十层");
		cell = h.get(() -> heap().pos);
		h.placeHero(cell);
		h.tap(cell);
		unlock(h, 0);
	}
}
