package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Jailer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Prisoner;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Torturer;
import com.shatteredpixel.shatteredpixeldungeon.items.LawFragment;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression.Aggression;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class PrisonFaction implements Scenario {
	public String describe() { return "三种狱警的优先目标，律法残页对普通怪和三个首领的实际效果"; }

	private Char target(Mob mob) {
		return Reflect.call(mob, "chooseEnemy", new Class<?>[0]);
	}

	public void run(H h) {
		Arena.start(h);
		Prisoner prisoner = new Prisoner();
		Mob[] mobs = {new Guard(), new Jailer(), new Torturer(), prisoner, new Warden(),
				new LegendaryFelon(), new Tengu(), new Rat()};
		int[][] offsets = {{2, 0}, {0, -2}, {0, 2}, {-2, 0}, {2, 2}, {-2, -2}, {2, -2}, {-2, 2}};
		int[] pos = new int[mobs.length];
		for (int i = 0; i < mobs.length; i++) {
			Mob m = mobs[i];
			m.state = m.PASSIVE;
			pos[i] = Arena.c(10 + offsets[i][0], 10 + offsets[i][1]);
			h.spawn(m, pos[i]);
			h.world("暂停目标的自主行动", () -> Actor.delayChar(m, 50f));
			h.require(h.get(() -> Dungeon.level.heroFOV[m.pos] && m.isAlive()), "视野内有" + m.name());
			if (i == 3) h.world("英雄和囚犯同时可见", () -> {
				for (int k = 0; k < 3; k++) checkGuard(h, mobs[k], prisoner);
			});
		}
		LawFragment page = h.give(new LawFragment());
		float start = h.now();
		h.useAndWait(page, LawFragment.AC_READ);
		h.check(h.now() == start + 1 && h.get(() -> Dungeon.hero.buff(Light.class) != null
				&& !Dungeon.hero.belongings.contains(page)), "消耗一张和一回合，附带照明");
		for (int i = 0; i < mobs.length; i++) {
			Mob m = mobs[i];
			int from = pos[i], distance = i < 4 ? 5 : i < 7 ? 3 : 0;
			h.check(h.get(() -> (m.buff(Paralysis.class) != null) == (distance > 0)
					&& Dungeon.level.distance(from, m.pos) == distance), m.name() + "的麻痹判定和击退距离 " + distance);
		}
	}

	private void checkGuard(H h, Mob guard, Prisoner prisoner) {
		guard.state = guard.HUNTING;
		guard.fieldOfView = new boolean[Dungeon.level.length()];
		Dungeon.level.updateFieldOfView(guard, guard.fieldOfView);
		h.require(guard.fieldOfView[prisoner.pos] && guard.fieldOfView[Dungeon.hero.pos], "两者均在狱警视野内");
		h.check(target(guard) == prisoner, guard.name() + "优先囚犯");
		prisoner.invisible++;
		h.check(target(guard) == Dungeon.hero, "隐形囚犯不吸引仇恨");
		prisoner.invisible--;
		guard.fieldOfView[prisoner.pos] = false;
		h.check(target(guard) == Dungeon.hero, "阴影中的囚犯不吸引仇恨");
		guard.fieldOfView[prisoner.pos] = true;
		Buff.prolong(Dungeon.hero, Aggression.class, 5f);
		h.check(target(guard) == Dungeon.hero, "敌意符石仍能引开狱警");
		Buff.detach(Dungeon.hero, Aggression.class);
		Buff.prolong(guard, Terror.class, 3f).object = Dungeon.hero.id();
		h.check(target(guard) == Dungeon.hero, "逃跑时不丢失恐惧来源");
		Buff.detach(guard, Terror.class);
		guard.alignment = prisoner.alignment = Char.Alignment.ALLY;
		h.check(target(guard) != prisoner, "同为英雄的友军时互不攻击");
		guard.alignment = prisoner.alignment = Char.Alignment.ENEMY;
		guard.state = guard.PASSIVE;
	}
}
