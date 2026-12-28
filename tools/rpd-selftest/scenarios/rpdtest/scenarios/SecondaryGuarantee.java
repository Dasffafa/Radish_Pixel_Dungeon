package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.SecondaryArmor;
import com.shatteredpixel.shatteredpixeldungeon.journal.Journal;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;

import com.watabou.utils.Bundle;

import rpdtest.H;
import rpdtest.Scenario;

public class SecondaryGuarantee implements Scenario {
	public String describe() { return "前两区若没出次甲则补一件，已有次甲不重复加，读档保留计数"; }

	private static int count(Level level) {
		int result = 0;
		for (Heap heap : level.heaps.valueList()) {
			if (heap.hidden || heap.type == Heap.Type.FOR_SALE || heap.type == Heap.Type.CRYSTAL_CHEST) continue;
			for (Item item : heap.items) if (item instanceof SecondaryArmor) result++;
		}
		return result;
	}

	private static void start(int seed) {
		SPDSettings.customSeed(DungeonSeed.convertToCode(seed));
		Dungeon.init();
	}

	public void run(H h) {
		h.get(() -> {
			Badges.loadGlobal();
			Journal.loadGlobal();
			GamesInProgress.curSlot = 1;
			GamesInProgress.selectedClass = HeroClasses.WARRIOR;
			Dungeon.daily = Dungeon.dailyReplay = false;
			SPDSettings.challenges(0);

			for (int seed : new int[]{922801, 925053}) {
				start(seed);
				Dungeon.LimitedDrops quota = Dungeon.LimitedDrops.SECONDARY_ARMOR;
				h.check(!quota.dropped(), "开局重置");
				int found = 0;
				for (int d = 1; d <= 11; d++) {
					if (d == 6) continue;
					Dungeon.depth = d;
					Level level = Dungeon.newLevel();
					int here = count(level);
					found += here;
					if (d == 10) {
						h.check((found == 0) == (seed == 922801), "覆盖缺少次甲与已经生成两种地图");
						Bundle state = new Bundle();
						Dungeon.LimitedDrops.store(state);
						Dungeon.LimitedDrops.reset();
						Dungeon.LimitedDrops.restore(state);
						h.check(quota.dropped() == (found > 0), "跨层存读档后保留生成记录");
					}
					if (d == 11 && seed == 922801) {
						h.check(here == 1, "仅补一件");
						for (Heap heap : level.heaps.valueList()) if (heap.peek() instanceof SecondaryArmor) {
							h.check(heap.type == Heap.Type.HEAP && !heap.hidden && level.traps.get(heap.pos) == null
								&& level.passable[heap.pos] && level.getTransition(heap.pos) == null
								&& level.findMob(heap.pos) == null, "普通可取落点，避开所有楼梯");
						}
					}
				}
				h.check(found == 1 && quota.dropped(), "有自然掉落的种子不补第二件");
				h.check(Dungeon.LimitedDrops.STRENGTH_POTIONS.count == 4 && Dungeon.LimitedDrops.UPGRADE_SCROLLS.count == 6
						&& Dungeon.LimitedDrops.ARCANE_STYLI.count == 2, "原有限量配额不变");
			}
			start(922801);
			Dungeon.layout = FloorLayout.CLASSIC;
			Dungeon.depth = 9;
			Dungeon.newLevel();
			h.check(!Dungeon.LimitedDrops.SECONDARY_ARMOR.dropped(), "经典档没有新增配额");
			return null;
		});
	}
}
