package rpdtest.scenarios;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.DM175;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.GnollZealot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.StoneSpirit;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;

import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_Sleep implements Scenario {
	public String describe() { return "核对睡眠期间三种被动"; }

	public void run(H h) {
		Arena.start(h);
		DM175 dm = h.spawn(new DM175(), Arena.c(13, 10));
		GnollZealot zealot = h.spawn(new GnollZealot(), Arena.c(12, 11));
		StoneSpirit stone = h.spawn(new StoneSpirit(), Arena.c(10, 13));
		h.world("让三个怪物保持魔法睡眠", () -> {
			for (Mob m : new Mob[]{dm, zealot, stone}) Buff.affect(m, MagicalSleep.class);
			Dungeon.hero.HP = 100;
			zealot.HP = 8;
		});
		h.rest(3);
		h.world("睡眠状态下主动治疗", () -> {
			for (Mob m : new Mob[]{dm, zealot, stone}) h.check(m.state == m.SLEEPING && m.paralysed > 0, m.getClass().getSimpleName()+" 保持魔法睡眠");
			int old = zealot.HP;
			int healed = Dungeon.hero.heal(5);
			h.check(dm.shielding() == 0, "睡眠时不起盾");
			h.check(healed == 5 && zealot.HP == old, "睡眠时不共享治疗");
			h.check(stone.damageRoll() <= 8, "睡眠时无地面增伤");
			for (Mob mob : new Mob[]{dm, zealot, stone}) {
				Buff.detach(mob, MagicalSleep.class);
				mob.state = mob.PASSIVE;
			}
			Dungeon.hero.heal(5);
			h.check(zealot.HP == old + 5, "醒后共享治疗");
			h.check(stone.damageRoll() >= 10, "醒后地面增强");
		});
		h.rest(2);
		h.check(h.get(() -> dm.shielding() == 0), "醒后待机仍不起盾");
		h.world("开始追猎", () -> dm.state = dm.HUNTING);
		h.rest(2);
		h.check(h.get(() -> dm.shielding() > 0), "追猎时发现目标才起盾");
	}
}
