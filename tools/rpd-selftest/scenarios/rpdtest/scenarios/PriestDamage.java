package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector.Belief;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SaltCube;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import rpdtest.H;
import rpdtest.Scenario;

public class PriestDamage implements Scenario {
	public String describe() { return "钢铁烈阳最终加算与盐晶立方各级回复"; }

	public static class Dummy extends Rat {
		int armor;
		@Override public int drRoll() { return armor; }
	}

	private static int expected(Hero hero) {
		int value = 0;
		for (Buff b : hero.buffs(Buff.class)) if (!BuffIndicator.NONE.equals(b.icon())) value += 3;
		return value;
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.RECTOR);
		Hero hero = h.get(() -> Dungeon.hero);
		Dummy rat = h.spawn(new Dummy(), hero.pos + 1);
		h.world("固定伤害、暴击及最终乘算", () -> {
			hero.subClass = HeroSubClasses.BATTLEPREIST;
			Talent.initSubclassTalents(hero);
			hero.belongings.weapon = new Shortsword();
			hero.STR = 20;
			rat.HT = rat.HP = 3000;
			rat.state = rat.PASSIVE;
			Buff.affect(hero, Bless.class, 15f);
			int extra = expected(hero);
			h.require(extra >= 3, "至少一个可见状态");
			for (int points : new int[]{0, 1, 3}) {
				hero.talents.get(2).put(Talent.IRON_SUN, points);
				int bonus = points > 0 ? extra : 0;
				int before = rat.HP;
				hero.attack(rat, 0f, 20f, Float.POSITIVE_INFINITY);
				h.check(before - rat.HP == 20 + bonus, "主伤害固定 20 时 +" + points + " 实扣 " + (before - rat.HP));
				DamageInfo info = AttackBundle.build(hero, rat, 10, true, 2f, 1.5f, 0f);
				info.addFinalMultModifier(2f, "test");
				AttackBundle bundle = new AttackBundle(hero, rat, info, hero.attackingWeapon(), null, null, null);
				int actual = bundle.foldPostProcessing();
				h.check(actual == 60 + bonus && info.getDamage() == actual,
						"暴击和倍率之后加 " + bonus + "，总计 " + actual);
			}
			h.check(hero.buff(Belief.class).desc().contains(String.valueOf(extra)), "信仰提示值与伤害加成一致");
			rat.armor = 4;
			int prior = rat.HP;
			hero.attack(rat, 0f, 20f, Float.POSITIVE_INFINITY);
			h.check(prior - rat.HP == 20 + extra - 4, "钢铁烈阳仍受护甲减免，实扣 " + (prior - rat.HP));
			rat.armor = 0;
			hero.belongings.thrownWeapon = new ThrowingStone();
			int before = rat.HP;
			hero.attack(rat, 0f, 20f, Float.POSITIVE_INFINITY);
			hero.belongings.thrownWeapon = null;
			h.check(before - rat.HP == 20, "投掷攻击没有近战加成");
			hero.belongings.weapon = null;
			before = rat.HP;
			hero.attack(rat, 0f, 20f, Float.POSITIVE_INFINITY);
			h.check(before - rat.HP == 20 + expected(hero), "空手近战也只加一次");
		});

		h.check(h.get(() -> SaltCube.healthRegenMultiplier() == 1f && SaltCube.hungerGainMultiplier() == 1f),
				"未携带盐晶立方时不变");
		SaltCube salt = h.give(new SaltCube());
		h.world("核对回复间隔和饰物说明", () -> {
			salt.identify();
			Regeneration regen = hero.buff(Regeneration.class);
			int[] penalties = {16, 27, 34, 40};
			for (int i = 0; i <= 3; i++) {
				salt.level(i);
				float ratio = 1 - penalties[i] / 100f;
				h.check(Math.abs(SaltCube.healthRegenMultiplier() - ratio) < 0.0001f
						&& salt.statsDesc().contains(penalties[i] + "%"), "等级 " + i + " 与面板一致");
				h.check(Math.abs(SaltCube.hungerGainMultiplier() - 1f/(1.25f + 0.25f*i)) < 0.0001f,
						"保留原饥饿速度 " + i);
				float before = regen.time;
				regen.act();
				h.check(Math.abs(regen.time - before - 10f/ratio) < 0.001f, "等级 " + i + " 实际回血间隔 " + (regen.time - before));
			}
		});
	}
}
