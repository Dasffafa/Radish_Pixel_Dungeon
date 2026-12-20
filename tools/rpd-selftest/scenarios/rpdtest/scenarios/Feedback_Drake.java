package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Drake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class Feedback_Drake implements Scenario {

	public static class Target extends Rat {
		int hits, physical;

		@Override
		public void damage(DamageInfo info) {
			if (info.getAttacker() instanceof Drake) {
				hits++;
				if (info.getType() == DamageType.PHYSICAL) physical++;
			}
		}
	}

	public static class TestDrake extends Drake {
		int reveals;

		@Override
		public void stopHiding() {
			reveals++;
			super.stopHiding();
		}

		void tick() { act(); }
	}

	public String describe() { return "地底亚龙倒计时出土仅造成物理伤害，等待时受减益不重复出土"; }

	public void run(H h) {
		Arena.start(h);
		Target target = new Target();
		target.state = target.PASSIVE;
		h.spawn(target, Arena.c(14, 10));
		TestDrake drake = h.spawn(new TestDrake(), Arena.c(13, 10));
		float before = h.get(() -> Dungeon.hero.time);
		h.world("倒计时出土", () -> {
			Reflect.set(drake, "gotClose", true);
			Reflect.set(drake, "ultimatum", 0);
			drake.tick();
		});
		h.require(h.waitUntil(() -> target.hits >= 2, 180), "出土命中附近目标");
		h.check(target.hits == 2 && target.physical == 2, "出土与击退均为物理伤害");
		h.frames(30);
		h.waitReady();
		h.check(h.get(() -> target.pos == Arena.c(16, 10) && !Pushing.pushingExistsForChar(target)),
				"交回控制前完成击退");
		h.world("等待期间施加残废", () -> {
			h.check(Dungeon.hero.time == before, "倒计时出土不扣英雄时间");
			h.check(drake.alignment == Char.Alignment.ENEMY, "出土立即敌对");
			Buff.affect(drake, Cripple.class, 3);
			h.check(drake.reveals == 1, "负面状态不会触发第二次出土");
		});
	}
}
