package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import java.util.HashSet;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class TenguBlocked implements Scenario {
	@Override public String describe() {
		return "绝命天狗第三次施法时，两种投掷都没有落点也能正常结束行动";
	}

	private static class RepeatedSearch extends RuntimeException {}

	// 只计数，不改变合法落点或随机数。旧实现若反复搜索就终止本次检查。
	public static class Probe extends Tengu {
		int bombs, shockers;
		boolean watching;

		@Override public synchronized <T extends Buff> HashSet<T> buffs(Class<T> type) {
			if (watching) {
				if (type == BombAbility.class) bombs++;
				if (type == ShockerAbility.class) shockers++;
				if (bombs + shockers > 1024) throw new RepeatedSearch();
			}
			return super.buffs(type);
		}
	}

	@Override public void run(H h) {
		Arena.start(h);
		int original = Dungeon.challenges;
		h.world("开绝命头目", () -> Dungeon.challenges |= Challenges.STRONGER_BOSSES);
		Probe boss = h.spawn(new Probe(), Arena.c(14, 10));
		h.world("唯一出口有炸弹，紧邻电击装置，英雄仍在天狗的射线上", () -> {
			int target = Dungeon.hero.pos;
			for (int i : PathFinder.NEIGHBOURS8) if (i != 1) Level.set(target + i, Terrain.WALL);
			boss.HP = boss.HT * 2 / 5;
			boss.state = boss.HUNTING;
			Reflect.set(boss, "enemy", Dungeon.hero);
			Reflect.set(boss, "abilitiesUsed", 2);
			Reflect.set(boss, "arenaJumps", 1);
			Reflect.set(boss, "lastAbility", 2);
			Reflect.set(boss, "abilityCooldown", 1);
			Buff.append(boss, Tengu.BombAbility.class).bombPos = target + 1;
			Buff.append(boss, Tengu.ShockerAbility.class).shockerPos = target + 2;
			h.require(!Tengu.throwBomb(boss, Dungeon.hero) && !Tengu.throwShocker(boss, Dungeon.hero),
					"炸弹和电击都没有合法落点");
			h.require(boss.canUseAbility(), "已到第三次施法");
			float start = boss.cooldown();
			Random.pushGenerator(2643);
			boss.watching = true;
			try {
				h.check(boss.useAbility(), "只喷火时不等待不存在的投掷回调");
			} catch (RepeatedSearch ex) {
				h.fail("无落点时反复搜索，炸弹检查 " + boss.bombs + " 次，电击检查 " + boss.shockers + " 次");
			} finally {
				boss.watching = false;
				Random.popGenerator();
			}
			h.check(boss.buffs(Tengu.FireAbility.class).size() == 1, "只喷一次火");
			h.check((int) Reflect.get(boss, "lastAbility") == 1 && (int) Reflect.get(boss, "abilitiesUsed") == 3,
					"只记一次火焰技能");
			h.check(boss.cooldown() - start == 1f, "本轮按绝命规则消耗一回合");
			h.note("炸弹检查 " + boss.bombs + " 次，电击检查 " + boss.shockers + " 次");
		});
		h.rest(1);
		h.world("行动权回到英雄", () -> Dungeon.challenges = original);
	}
}
