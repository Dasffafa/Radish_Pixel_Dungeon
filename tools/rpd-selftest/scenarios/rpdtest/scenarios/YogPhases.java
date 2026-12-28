package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogFist;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogOrgan;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static rpdtest.scenarios.RegionBossSupport.*;

public class YogPhases implements Scenario {
	public String describe() { return "古神六轮召唤，绝命配对、分段限伤、战斗重载与最终结算"; }

	@Override
	public void run(H h) {
		Arena.start(h);
		h.setHeroHP(5000, 5000);
		fight(h, false);
		fight(h, true);
	}

	private static YogDzewa eye() { return find(YogDzewa.class); }

	private static List<YogFist> summons() {
		List<YogFist> guardians = new ArrayList<>();
		for (Mob m : Dungeon.level.mobs) if (m instanceof YogFist) guardians.add((YogFist) m);
		return guardians;
	}

	private static void strike(int amount) {
		eye().damage(DamageInfo.trueDamage(amount, Dungeon.hero));
	}

	private static void split(H h, int limit) {
		YogDzewa y = eye();
		int start = y.HP;
		AttackBundle bundle = new AttackBundle(Dungeon.hero, y, DamageInfo.trueDamage(12, Dungeon.hero),
				Dungeon.hero.belongings.weapon(), null, null, null);
		bundle.addExtra(y, DamageInfo.trueDamage(80, Dungeon.hero));
		bundle.addExtra(y, DamageInfo.trueDamage(5, Dungeon.hero));
		int dealt = bundle.applyToTarget();
		h.check(dealt == limit && y.HP == start - limit, "主伤和两段附伤合计上限 " + limit + "，实际 " + dealt);
	}

	private static void fight(H h, boolean challenge) {
		h.world("设置挑战", () -> {
			if (challenge) Dungeon.challenges |= Challenges.STRONGER_BOSSES;
			else Dungeon.challenges &= ~Challenges.STRONGER_BOSSES;
		});
		h.gotoLevel(30, HallsBossLevel.class);
		h.world("激活", () -> {
			if (!Dungeon.level.locked) Dungeon.level.seal();
			eye().notice();
			h.check(eye().HP == 2000 && eye().HT == 2000, "完整古神");
			Reflect.set(eye(), "abilityCooldown", 14f);
			Reflect.set(eye(), "summonCooldown", 10f);
			strike(60);
			h.check((float) Reflect.get(eye(), "abilityCooldown") == 11f
					&& (float) Reflect.get(eye(), "summonCooldown") == 7f, "每损失二十点血缩短一回合");
		});
		Map<Class<?>, Integer> count = new HashMap<>();
		for (int threshold : new int[]{1700, 1400, 1100, 700, 400, 100}) {
			h.world("到达 " + threshold, () -> {
				if (threshold == 700) {
					strike(10000);
					h.check(eye().HP == 1000 && summons().isEmpty(), "半血转场不多召唤");
				}
				if (threshold < 1000) split(h, threshold == 700 ? 50 : threshold == 400 ? 40 : 30);
				for (int i = 0; i < 12 && eye().HP > threshold; i++) strike(10000);
				h.require(eye().HP == threshold, "到达血线 " + threshold);
				List<YogFist> group = summons();
				h.check(group.size() == (challenge ? 2 : 1), "本轮召唤数量 " + group.size());
				if (challenge && group.size() == 2) {
					h.check(group.get(0).getClass() != group.get(1).getClass()
							&& group.get(0).pos != group.get(1).pos, "绝命不同种类、不同位置");
				}
				for (YogFist fist : group) {
					h.check((fist instanceof YogOrgan) == (threshold < 1000), "检查召唤顺序 " + fist.name());
					if (threshold < 1000) count.merge(fist.getClass(), 1, Integer::sum);
				}
				strike(999);
				h.check(eye().HP == threshold, "守卫存活时保护本体");
			});
			h.frames(15);
			if (threshold == 700 || threshold == 100) {
				h.saveAndReload();
				h.check(h.get(() -> eye().HP == threshold && eye().HT == 2000 && eye().isInvulnerable(YogPhases.class)
						&& summons().size() == (challenge ? 2 : 1) && !BossHealthBar.isBleeding(eye())), "读档保留本轮化身及无敌");
			}
			h.world("清除本轮化身", () -> {
				for (YogFist m : summons()) m.die(Dungeon.hero);
				h.check(summons().isEmpty(), "完成本轮");
			});
		}
		h.check(count.size() == 3 && count.values().stream().allMatch(n -> n == (challenge ? 2 : 1)), "三种化身次数 " + count);
		h.world("等待终局", () -> eye().timeToNow());
		advance(h, 1);
		h.check(h.get(() -> BossHealthBar.isBleeding(eye())), "最后一批消失才进入终局");
		h.saveAndReload();
		h.world("终局限伤", () -> {
			YogDzewa y = eye();
			h.check(BossHealthBar.isBleeding(y) && y.HP == 100, "重载终局血条");
			split(h, 20);
			int score = Statistics.bossScores[4];
			for (int i = 0; i < 4; i++) y.damage(DamageInfo.trueDamage(10000, Dungeon.hero));
			h.check(!y.isAlive() && !Dungeon.level.locked, "击杀后解除封锁");
			h.check(Statistics.bossScores[4] == score + 5000 + 1250 * Statistics.spawnersAlive, "只结算一次首领分数");
		});
		h.frames(12);
		h.closeWindows();
	}
}
