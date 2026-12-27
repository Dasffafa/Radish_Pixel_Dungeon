package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deminion;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.HellFiend;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Scorpio;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.events.HitCheckEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class FlowerShots implements Scenario {
	@Override public String describe() { return "沉沦的花反击实际远程攻击，烙印附伤不重复触发，恶鬼命中烙印英雄才回盾"; }

	private static boolean miss;
	private static void aim(HitCheckEvent event) {
		if (miss) event.forceMiss();
		else event.forceHit();
	}

	public static class Caster extends Deminion {
		int shots;
		@Override public void damage(DamageInfo info) {
			if (info.getSource() instanceof FireCrystalFlower.ReflectedFireball) shots++;
			super.damage(info);
		}
	}

	private int guards(HellFiend fiend) { return Reflect.get(fiend, "guards"); }

	@Override public void run(H h) {
		Arena.start(h);
		FireCrystalFlower flower = h.spawn(new FireCrystalFlower(), Arena.c(13, 10));
		Scorpio scorpio = h.spawn(new Scorpio(), Arena.c(16, 10));
		Caster caster = h.spawn(new Caster(), Arena.c(13, 13));
		HellFiend fiend = h.spawn(new HellFiend(), Arena.c(9, 10));
		h.world("怪物实际出手与追加伤害", () -> {
			Char hero = Dungeon.hero;
			AllyBuff.affectAndLoot(flower, Dungeon.hero, ScrollOfSirensSong.Enthralled.class);
			caster.aggro(flower);
			EventManager.registerSubscriber(HitCheckEvent.class, FlowerShots.class, "aim", 0);
			try {
				miss = false;
				int hp = scorpio.HP;
				h.require(scorpio.attack(flower), "巨型蝎子射击命中");
				int loss = hp - scorpio.HP;
				h.check(loss >= 4 && loss <= 8 && scorpio.buff(Burning.class) != null,
						"反击射手，损失 " + loss);
				Reflect.call(caster, "zap", new Class<?>[0]);
				h.require(flower.buff(Deminion.Sigil.class) != null && caster.shots == 1, "首次法术反击一次");
				hp = flower.HP;
				Reflect.call(caster, "zap", new Class<?>[0]);
				h.check(hp - flower.HP >= 8 && caster.shots == 2, "烙印附伤不多触发火球，累计 " + caster.shots);
				int beforeMiss = caster.shots;
				miss = true;
				Reflect.call(caster, "zap", new Class<?>[0]);
				h.check(caster.shots == beforeMiss, "闪避不触发反击");

				fiend.damage(DamageInfo.trueDamage(1));
				fiend.damage(DamageInfo.trueDamage(1));
				miss = false;
				h.require(fiend.attack(hero) && guards(fiend) == 2, "无烙印不补盾");
				Buff.prolong(hero, Deminion.Sigil.class, 10f);
				miss = true;
				h.check(!fiend.attack(hero) && guards(fiend) == 2, "未命中不补盾");
				miss = false;
				h.check(fiend.attack(hero) && guards(fiend) == 3 && hero.buff(Deminion.Sigil.class) != null,
						"命中恢复一次抵挡，保留烙印");
				h.check(fiend.attack(hero) && fiend.attack(hero) && guards(fiend) == 4, "最多四次");
				for (int i = 0; i < 4; i++) fiend.damage(DamageInfo.trueDamage(1));
				h.require(guards(fiend) == 0, "护盾耗尽");
				h.check(fiend.attack(hero) && guards(fiend) == 1, "护盾耗尽后也能恢复一次");
				fiend.damage(DamageInfo.trueDamage(1));
				h.check(fiend.HP == fiend.HT && guards(fiend) == 0, "新恢复的抵挡确实生效");
			} finally {
				miss = false;
				EventManager.unregister(FlowerShots.class);
			}
		});
	}
}
