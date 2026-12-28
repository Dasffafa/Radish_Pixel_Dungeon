package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CrossLevelChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.watabou.utils.Random;
import java.util.HashSet;
import java.util.Set;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class MainFloorChallenge implements Scenario {
	@Override public String describe() {
		return "主支线种子互不覆盖，蛇咬跨区怪物的整组强度在读档后保持";
	}

	@Override public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "SNAKE");
		h.setHeroHP(1000, 1000);
		h.world("新旧布局都要有独立种子", () -> {
			FloorLayout original = Dungeon.layout;
			try {
				for (FloorLayout layout : FloorLayout.values()) {
					Dungeon.layout = layout;
					Set<Long> seeds = new HashSet<>();
					for (String branch : Branches.getAllIds()) {
						for (int i = 1; i <= Branches.get(branch).maxDepth; i++) {
							h.check(seeds.add(Dungeon.seedForDepth(i, branch)), "独立种子 " + layout + " " + branch + " " + i);
						}
					}
				}
			} finally {
				Dungeon.layout = original;
			}
			Dungeon.challenges |= Challenges.SNAKE_BITE;
		});
		for (int floor : new int[]{5, 7}) {
			int direction = floor == 5 ? 1 : 2;
			h.gotoLevel(floor, null);
			h.world("找到一组跨区怪物", () -> {
				Random.pushGenerator(810 + floor);
				try {
					for (int n = 0; n < 8192; n++) {
						Mob next = Dungeon.level.createMob();
						CrossLevelChallenge shift = next.buff(CrossLevelChallenge.class);
						if (shift != null) {
							h.check(shift.direction == direction, "跨区方向 " + direction);
						h.check(next.spawnPower() == (direction == 1 ? 1.125f : 1f), "强度跟随怪物来源区");
							h.check(CrossLevelChallenge.statModifier(next) == (direction == 1 ? 0.7f : 1.3f), "强度修正");
							return;
						}
					}
					h.require(false, "未抽到相邻区的怪物 " + floor);
				} finally {
					Random.popGenerator();
				}
			});
			h.saveAndReload();
			h.world("整组保留方向，换组后重置", () -> {
				int remaining = Reflect.<java.util.List<?>>get(Dungeon.level, "mobsToSpawn").size();
				h.require(remaining > 0, "尚有同一组待生成的怪物");
				for (int i = 0; i < remaining; i++) {
					Mob other = Dungeon.level.createMob();
					CrossLevelChallenge buff = other.buff(CrossLevelChallenge.class);
					h.check(other.spawnPower() == (direction == 1 ? 1.125f : 1f), "读档后来源区 " + i);
					h.check(buff != null && buff.direction == direction, "保留方向 " + i);
				}
				Dungeon.challenges &= ~Challenges.SNAKE_BITE;
				h.check(Dungeon.level.createMob().buff(CrossLevelChallenge.class) == null, "本区新一组不继承修正");
				Dungeon.challenges |= Challenges.SNAKE_BITE;
			});
		}
	}
}
