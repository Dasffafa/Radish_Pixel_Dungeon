package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerRules;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Succubus;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.StoneSpirit;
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

	static void guaranteedRoll(Runnable action) {
		roll(0f, 0.1f, action);
	}

	private static void roll(float min, float max, Runnable action) {
		for (long seed = 0; seed < 10000; seed++) {
			long key = seed * 65537;
			Random.pushGenerator(key);
			float first = Random.Float();
			Random.popGenerator();
			if (first >= min && first < max) {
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
			h.check(!EngineerRules.canEnthrall(Dungeon.hero, servant)
					&& !EngineerRules.canEnthrall(Dungeon.hero, new StoneSpirit())
					&& !EngineerRules.canEnthrall(Dungeon.hero, new Skeleton()), "未转职没有沉沦");
			Dungeon.hero.subClass = HeroSubClasses.HACKER;
			DwarfKing king = new DwarfKing();
			h.check(Char.hasProp(king, Char.Property.UNDEAD) && king.isImmune(ScrollOfSirensSong.Enthralled.class)
					&& !EngineerRules.canEnthrall(Dungeon.hero, king), "亡灵首领仍免疫沉沦");
			servant.aggro(Dungeon.hero);
		});
		h.check(h.get(() -> EngineerRules.canEnthrall(Dungeon.hero, servant)
				&& EngineerRules.canEnthrall(Dungeon.hero, new Skeleton())
				&& EngineerRules.canEnthrall(Dungeon.hero, new Succubus())
				&& !EngineerRules.canEnthrall(Dungeon.hero, new FireCrystalFlower())
				&& !EngineerRules.canEnthrall(Dungeon.hero, new DM300())), "常规脉冲只允许指定目标，排除首领");
		StoneSpirit stone = h.spawn(new StoneSpirit(), h.heroPos() + Arena.W * 2 + 2);
		StoneSpirit other = h.spawn(new StoneSpirit(), h.heroPos() + Arena.W * 2 + 3);
		h.world("土石灵沿用元素的沉沦概率，未沉沦时仍是无机生物", () -> {
			roll(0.10f, 0.11f, () -> EngineerRules.applyPulse(Dungeon.hero, other, 0));
			h.check(other.alignment == Char.Alignment.ENEMY && !EngineerRules.isMechanical(other)
					&& other.buff(Vertigo.class) != null, "超过 10% 未沉沦，仍眩晕");
			roll(0.09f, 0.10f, () -> EngineerRules.applyPulse(Dungeon.hero, stone, 0));
			h.check(stone.alignment == Char.Alignment.ALLY && stone.buff(Vertigo.class) == null
					&& stone.buff(ScrollOfSirensSong.Enthralled.class) != null, "低于 10% 转为友方，不吃本次眩晕");
		});
		h.world("机械仍有 10% 的基础几率", () -> roll(0.09f, 0.10f, () -> EngineerRules.applyPulse(Dungeon.hero, servant, 0)));
		h.checkFatal(h.get(() -> servant.alignment == Char.Alignment.ALLY
				&& !servant.isTargeting(Dungeon.hero) && servant.buff(ScrollOfSirensSong.Enthralled.class) != null),
				"转为己方且解除原敌意");
		Skeleton skeleton = h.spawn(new Skeleton(), h.heroPos() + Arena.W * 3);
		Succubus demon = h.spawn(new Succubus(), h.heroPos() - Arena.W * 3);
		h.world("亡灵和恶魔的不同沉沦几率", () -> {
			roll(0.05f, 0.10f, () -> EngineerRules.applyPulse(Dungeon.hero, skeleton, 0));
			h.check(skeleton.alignment == Char.Alignment.ENEMY, "未学时 5% 到 10% 之间不能沉沦亡灵");
			roll(0.04f, 0.05f, () -> EngineerRules.applyPulse(Dungeon.hero, demon, 0));
			h.check(demon.alignment == Char.Alignment.ALLY, "未学也能沉沦恶魔");
			Dungeon.hero.talents.get(3).put(Talent.DARK_MAGIC, 1);
			roll(0.05f, 0.06f, () -> EngineerRules.applyPulse(Dungeon.hero, skeleton, 0));
			h.check(skeleton.alignment == Char.Alignment.ENEMY, "一级保持 5%");
			Dungeon.hero.talents.get(3).put(Talent.DARK_MAGIC, 2);
			roll(0.10f, 0.11f, () -> EngineerRules.applyPulse(Dungeon.hero, skeleton, 0));
			h.check(skeleton.alignment == Char.Alignment.ENEMY, "二级仍低于三级概率");
			roll(0.09f, 0.10f, () -> EngineerRules.applyPulse(Dungeon.hero, skeleton, 0));
			h.check(skeleton.alignment == Char.Alignment.ALLY, "二级亡灵也提升至 10%");
		});
		Succubus next = h.spawn(new Succubus(), h.heroPos() + 4);
		h.world("三级沉沦", () -> {
			Dungeon.hero.talents.get(3).put(Talent.DARK_MAGIC, 3);
			roll(0.25f, 0.26f, () -> EngineerRules.applyPulse(Dungeon.hero, next, 0));
			h.check(next.alignment == Char.Alignment.ENEMY, "三级不超过 25%");
			roll(0.24f, 0.25f, () -> EngineerRules.applyPulse(Dungeon.hero, next, 0));
			h.check(next.alignment == Char.Alignment.ALLY, "三级恶魔提升至 25%");
		});
		h.world("升级黑魔法", () -> Dungeon.hero.talents.get(3).put(Talent.DARK_MAGIC, 4));
		h.check(h.get(() -> EngineerRules.canEnthrall(Dungeon.hero, new Skeleton())
				&& !EngineerRules.canEnthrall(Dungeon.hero, rat) && !EngineerRules.canEnthrall(Dungeon.hero, servant)),
				"仍然排除普通有机生物和友军");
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
