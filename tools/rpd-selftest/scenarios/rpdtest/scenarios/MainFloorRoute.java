package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonSpawner;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Wandmaker;
import com.shatteredpixel.shatteredpixeldungeon.levels.LastLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import rpdtest.H;
import rpdtest.Scenario;

public class MainFloorRoute implements Scenario {
	@Override public String describe() {
		return "整局生成 31 层，核对主线楼梯配对、关键资源、区域任务与血巢数量";
	}

	@Override public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "CLASSICPD");
		h.setHeroHP(1000, 1000);
		Set<Class<?>> quests = new HashSet<>();
		Set<Long> seeds = new HashSet<>();
		int[] spawners = {0};
		for (int d = 1; d <= 31; d++) {
			int f = d;
			if (d > 1) h.gotoLevel(d, null);
			h.world("主线第 " + d + " 层", () -> {
				h.require(Dungeon.layout == FloorLayout.EXPANDED && Dungeon.depth == f
						&& Branches.MAIN.equals(Dungeon.branchId), "新档使用真实层号");
				h.check(seeds.add(Dungeon.seedCurDepth()), "每层使用独立种子");
				h.check(Dungeon.bossLevel() == (f % 6 == 0), "首领层间距");
				h.check((Dungeon.level instanceof LastLevel) == (f == 31), "护符层");
				h.check(Dungeon.shopOnLevel() == (f == 7 || f == 13 || f == 19), "商店楼层");
				boolean up = false, down = false;
				for (LevelTransition t : Dungeon.level.transitions) {
					if (!Branches.MAIN.equals(t.destBranch)) continue;
					if (t.destDepth == f - 1) {
						up = t.linkId.equals(f == 1 ? "surface" : LevelTransition.regularLinkId(Branches.MAIN, f-1));
					} else if (t.destDepth == f + 1) {
						down = t.linkId.equals(LevelTransition.regularLinkId(Branches.MAIN, f));
					}
				}
				h.check(up && down == (f != 31), "上下层使用同一链接 " + f + " " + up + " " + down);
				if (f % 6 == 5) {
					int n = (f + 1) / 6;
					h.check(Dungeon.level instanceof RegularLevel, "新增普通楼 " + f);
					h.check(Dungeon.LimitedDrops.STRENGTH_POTIONS.count == 2*n
							&& Dungeon.LimitedDrops.UPGRADE_SCROLLS.count == 3*n
							&& Dungeon.LimitedDrops.ARCANE_STYLI.count == n, "区末固定配额 " + n);
				}
				for (Mob mob : Dungeon.level.mobs) {
					if (mob instanceof DemonSpawner) spawners[0]++;
					if (mob instanceof Ghost || mob instanceof Wandmaker || mob instanceof Blacksmith || mob instanceof Imp) {
						h.note("任务 " + mob.getClass().getSimpleName() + " " + f);
						h.check(quests.add(mob.getClass()), "任务只出现一次");
						h.check(mob instanceof Ghost && f >= 2 && f <= 4
								|| mob instanceof Wandmaker && f >= 8 && f <= 11
								|| mob instanceof Blacksmith && f >= 14 && f <= 17
								|| mob instanceof Imp && f >= 20 && f <= 23, "任务仍在对应区域");
					}
				}
			});
			if (d == 5 || d == 29 || d == 31) {
				h.saveAndReload();
				h.check(h.get(() -> Dungeon.depth == f && Dungeon.layout == FloorLayout.EXPANDED), "重载 " + d);
			}
		}
		h.check(quests.containsAll(Arrays.asList(Ghost.class, Wandmaker.class, Blacksmith.class, Imp.class)), "四个任务未丢失");
		h.check(spawners[0] == 4, "地狱保留四个血巢，实际 " + spawners[0]);
	}
}
