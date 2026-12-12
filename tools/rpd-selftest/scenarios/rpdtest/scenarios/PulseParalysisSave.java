package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.ParalysisResist;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.PulseWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.watabou.utils.Random;

import rpdtest.H;
import rpdtest.Scenario;

public class PulseParalysisSave implements Scenario {
	@Override
	public String describe() {
		return "脉冲麻痹产生的抗性在保存和读档时不归零，结束后按回合衰减";
	}

	private static int damage(Rat target) {
		ParalysisResist resist = target.buff(ParalysisResist.class);
		return resist == null ? 0 : rpdtest.Reflect.get(resist, "damage");
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		int pos = h.heroPos() + 5;
		Rat target = h.spawn(new Rat(), pos);
		h.world("准备麻痹目标", () -> {
			target.HP = target.HT = 1000;
			Dungeon.hero.HP = Dungeon.hero.HT = 300;
		});
		PulseWand kit = h.get(() -> Dungeon.hero.belongings.getItem(PulseWand.class));
		h.useOn(kit, Wand.AC_ZAP, pos);
		h.checkFatal(h.get(() -> target.buff(Paralysis.class) != null), "工具包命中使普通生物麻痹");
		h.world("麻痹期间承受二十点伤害", () -> {
			Buff.prolong(target, Paralysis.class, 10f);
			Random.pushGenerator(100);
			try {
				target.damage(new DamageInfo(20, DamageType.MAGICAL, Dungeon.hero));
			} finally {
				Random.popGenerator();
			}
		});
		h.checkFatal(h.get(() -> damage(target) == 20 && target.buff(Paralysis.class) != null), "麻痹抗性准确累计二十点伤害");
		h.saveAndReload();
		Rat restored = h.get(() -> (Rat) Dungeon.level.findMob(pos));
		h.check(h.get(() -> damage(target) == 20), "保存不修改原对象的累计值");
		h.check(h.get(() -> damage(restored) == 20), "读档保留累计伤害");
		h.world("麻痹结束", () -> Buff.detach(restored, Paralysis.class));
		h.rest(1);
		h.check(h.get(() -> damage(restored) == 18), "麻痹结束后一回合只衰减十分之一");
		h.rest(14);
		h.check(h.get(() -> restored.buff(ParalysisResist.class) == null), "衰减到零后移除抗性");
	}
}
