package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerRules;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.watabou.utils.Random;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerEnthrall implements Scenario {
	@Override
	public String describe() {
		return "骇客沉沦与黑魔法的目标限制、致死转化、敌我切换";
	}

	private static void guaranteedRoll(Runnable action) {
		for (long seed = 0; seed < 100; seed++) {
			long key = seed * 65537;
			Random.pushGenerator(key);
			float first = Random.Float();
			Random.popGenerator();
			if (first < 0.1f) {
				Random.pushGenerator(key);
				try {
					action.run();
				} finally {
					Random.popGenerator();
				}
				return;
			}
		}
		throw new AssertionError("找不到满足概率条件的测试种子");
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		DM100 servant = h.spawn(new DM100(), h.heroPos() + 2);
		Rat rat = h.spawn(new Rat(), h.heroPos() + 3);
		h.world("骇客转职", () -> {
			Dungeon.hero.subClass = HeroSubClasses.HACKER;
			servant.aggro(Dungeon.hero);
		});
		h.check(h.get(() -> EngineerRules.canEnthrall(Dungeon.hero, servant)
				&& !EngineerRules.canEnthrall(Dungeon.hero, new Skeleton())
				&& !EngineerRules.canEnthrall(Dungeon.hero, new DM300())), "常规脉冲只允许指定目标，排除首领");
		h.world("命中可沉沦敌人", () -> guaranteedRoll(() -> EngineerRules.applyPulse(Dungeon.hero, servant, 0)));
		h.checkFatal(h.get(() -> servant.alignment == Char.Alignment.ALLY
				&& !servant.isTargeting(Dungeon.hero) && servant.buff(ScrollOfSirensSong.Enthralled.class) != null),
				"转为己方且解除原敌意");
		h.world("升级黑魔法", () -> Dungeon.hero.talents.get(3).put(Talent.DARK_MAGIC, 4));
		h.check(h.get(() -> EngineerRules.canEnthrall(Dungeon.hero, new Skeleton())
				&& !EngineerRules.canEnthrall(Dungeon.hero, rat) && !EngineerRules.canEnthrall(Dungeon.hero, servant)),
				"扩大至亡灵但不把普通有机生物或友军变成脉冲目标");
		h.world("沉沦仆从造成致死伤害", () -> guaranteedRoll(() ->
				rat.damage(new DamageInfo(50, DamageType.PHYSICAL_NO_ARMOR, servant))));
		h.check(h.get(() -> rat.isAlive() && rat.alignment == Char.Alignment.ALLY
				&& rat.buff(ScrollOfSirensSong.Enthralled.class) != null && Dungeon.level.mobs.contains(rat)),
				"黑魔法四级使被仆从击败的单位复活并沉沦");
		Rat normal = h.spawn(new Rat(), h.heroPos() - 2);
		h.world("英雄造成同样伤害", () -> guaranteedRoll(() ->
				normal.damage(new DamageInfo(50, DamageType.PHYSICAL_NO_ARMOR, Dungeon.hero))));
		h.check(h.get(() -> !normal.isAlive() && normal.buff(ScrollOfSirensSong.Enthralled.class) == null),
				"英雄直接击杀不触发仆从复活");
	}
}
