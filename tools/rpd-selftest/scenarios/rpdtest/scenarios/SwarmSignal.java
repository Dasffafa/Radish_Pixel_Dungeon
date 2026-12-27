package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnemyFlag;
import rpdtest.H;
import rpdtest.Scenario;

public class SwarmSignal implements Scenario {
	public String describe() { return "集群智能只通知附近可响应的敌人，前线旗落地不会示警"; }

	private static class Observer extends DM100 {
		int shots;

		protected boolean doAttack(Char target) {
			shots++;
			spend(attackDelay());
			return true;
		}

		void wakeWithoutTarget() {
			enemy = null;
			state.act(false, false);
		}

		void see() {
			enemy = Dungeon.hero;
			state.act(true, true);
		}
	}

	public void run(H h) {
		Arena.start(h);
		EnemyFlag flag = h.give(new EnemyFlag());
		Observer first = h.spawn(new Observer(), Arena.c(10, 9));
		Observer other = h.spawn(new Observer(), Arena.c(15, 10));
		Rat ally = h.spawn(new Rat(), Arena.c(10, 12));
		Rat neutral = h.spawn(new Rat(), Arena.c(11, 12));
		Rat sleeping = h.spawn(new Rat(), Arena.c(12, 12));
		Rat far = h.spawn(new Rat(), Arena.c(1, 10));
		h.world("旗子只在背包或地面", () -> {
			h.check(Dungeon.hero.buff(EnemyFlag.MobWarningProject.class) == null, "背包不示警");
			Dungeon.level.drop(flag.detachAll(Dungeon.hero.belongings.backpack), Arena.c(11, 10));
			h.check(Dungeon.hero.buff(EnemyFlag.MobWarningProject.class) == null, "地面不示警");
			ally.alignment = Char.Alignment.ALLY;
			neutral.alignment = Char.Alignment.NEUTRAL;
			Buff.affect(sleeping, MagicalSleep.class);
			Dungeon.challenges &= ~Challenges.SWARM_INTELLIGENCE;
			Buff.affect(first, Weakness.class, 4);
			float t = first.cooldown();
			first.see();
			h.check(first.shots == 0 && first.cooldown() == t + 1, "自己从睡眠中醒来耗时一回合");
			h.check(other.state == other.SLEEPING, "普通模式不传递发现信息");
			Dungeon.challenges |= Challenges.SWARM_INTELLIGENCE;
			first.state = first.SLEEPING;
			first.wakeWithoutTarget();
			h.check(other.state == other.SLEEPING, "受负面效果惊醒但没有发现目标时不发送随机坐标");
			for (boolean asleep : new boolean[]{true, false}) {
				first.state = asleep ? first.SLEEPING : first.WANDERING;
				other.state = other.SLEEPING;
				ally.state = ally.SLEEPING;
				neutral.state = neutral.SLEEPING;
				sleeping.state = sleeping.SLEEPING;
				String label = asleep ? "睡醒" : "巡逻";
				first.see();
				h.check(other.state == other.WANDERING, label + " 传递给附近的敌人");
				h.check(ally.state == ally.SLEEPING && neutral.state == neutral.SLEEPING, label + " 不指挥友方和中立单位");
				h.check(sleeping.state == sleeping.SLEEPING, label + " 不唤醒魔法睡眠");
				h.check(far.state == far.SLEEPING, label + " 远处无效");
			}
			t = other.cooldown();
			other.see();
			h.check(other.state == other.HUNTING && other.cooldown() == t, "接报后若立即发现，切换追猎不另耗回合");
			other.see();
			h.check(other.shots == 1 && other.cooldown() > t, "射程之内可立即出手，攻击正常耗时");
		});
	}
}
