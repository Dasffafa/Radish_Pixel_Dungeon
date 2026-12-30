package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.ForceField;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.SummoningBeacon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class EngineerDefense implements Scenario {
	@Override
	public String describe() {
		return "英雄能量、力场强化与伤害类型、动能转换的下一击、主动防御和暴力折跃";
	}

	public static class FixedSword extends Shortsword {
		@Override
		public int damageRoll(Char owner) {
			return 10;
		}

		@Override
		public float critChanceBonus(Char attacker, Char defender, boolean surprise) {
			return -attacker.baseCritSkill();
		}
	}

	public static class LeapTarget extends EngineerTriggers.Target {
		int leapDamage;

		@Override
		public void damage(DamageInfo info) {
			int before = HP;
			super.damage(info);
			// 召唤出的机械可能在玩家再次可操作之前补击，同一回合只统计英雄造成的伤害。
			if (info.getAttacker() == Dungeon.hero) leapDamage += before - HP;
		}

		@Override
		protected boolean act() {
			spend(TICK);
			return true;
		}
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		KingsCrown crown = h.give(new KingsCrown());
		Hero hero = h.get(() -> Dungeon.hero);
		ForceField field = new ForceField();
		h.input("选择力场", () -> crown.upgradeArmor(hero, hero.belongings.armor, field));
		h.waitReady();
		ClassArmor armor = h.get(() -> (ClassArmor) hero.belongings.armor);
		float base = h.get(() -> field.chargeUse(hero));
		h.world("满级力场", () -> {
			// 加冕后减伤来自原甲。排除布甲的随机减伤，才能按实际掉血量验证力场。
			Armor original = Reflect.call(armor, "originalArmor", new Class<?>[0]);
			original.tier = armor.tier = 0;
			h.require(armor.DRMax() == 0 && armor.DRMin() == 0, "排除护甲减伤");
			hero.belongings.weapon = new FixedSword();
			armor.charge = 100;
			hero.HP = hero.HT = 500;
			hero.talents.get(3).put(Talent.MECHANICAL_REFINEMENT, 4);
			hero.talents.get(3).put(Talent.ACTIVE_DEFENSE, 4);
			hero.talents.get(3).put(Talent.MOMENTUM_TRANSFORM, 4);
			hero.talents.get(3).put(Talent.HEROIC_ENERGY, 4);
		});
		h.useAndWait(armor, armor.defaultAction());
		h.check(h.get(() -> Math.abs((100 - armor.charge) - base * 0.6f) < 1), "英雄能量四级按六成支付实际消耗");
		int pos = h.heroPos();
		Rat rat = h.spawn(new EngineerTriggers.Target(), pos + 1);
		h.affect(rat, Paralysis.class, 200);
		h.world("力场伤害与反击", () -> {
			rat.HP = rat.HT = 500;
			hero.damage(new DamageInfo(40, DamageType.PHYSICAL, rat));
			int absorbed = hero.HP - 460;
			h.check(absorbed >= 25 && absorbed <= 40, "强化后吸收二十五至四十点");
			int bonus = absorbed;
			hero.attack(rat, 1f, 0f, Float.POSITIVE_INFINITY);
			h.check(rat.HP == 490 - bonus && hero.buff(ForceField.Momentum.class) == null, "下一次实际命中追加全部吸收量，随后消失。吸收 " + bonus + "，实际伤害 " + (500 - rat.HP));
			int hp = hero.HP;
			hero.damage(new DamageInfo(10, DamageType.PHYSICAL, hero));
			hero.damage(new DamageInfo(10, DamageType.BLEEDING, rat));
			h.check(hero.HP == hp - 20, "自身物理伤害与流血均不吸收");
			hp = hero.HP;
			hero.damage(new DamageInfo(40, DamageType.PHYSICAL_NO_ARMOR, rat));
			h.check(hp - hero.HP >= 0 && hp - hero.HP <= 15, "忽视护甲的外来物理伤害仍受力场抵挡");
		});
		h.affect(rat, Paralysis.class, 200);
		h.rest(16);
		h.world("余效触发击退", () -> hero.damage(new DamageInfo(40, DamageType.PHYSICAL, rat)));
		h.rest(1);
		h.note(h.get(() -> "主动防御后目标相对位置 " + (rat.pos - pos)));
		h.check(h.get(() -> rat.pos == pos + 3), "主动防御四级把相邻目标击退两格");
		LeapTarget second = h.spawn(new LeapTarget(), pos - 1);
		h.world("折跃信标与相邻目标", () -> {
			second.HP = second.HT = 500;
			armor.charge = 100;
			hero.armorAbility = new SummoningBeacon();
			hero.talents.get(3).put(Talent.VIOLENT_LEAP, 4);
		});
		h.useAndWait(armor, armor.defaultAction());
		h.rest(1);
		h.check(h.get(() -> second.leapDamage == 0 && second.pos == pos - 1), "暴力折跃在信标生效前不触发");
		h.rest(1);
		h.frames(40);
		h.note(h.get(() -> "暴力折跃伤害 " + second.leapDamage + "，总损失 " + (500 - second.HP)));
		h.check(h.get(() -> second.pos == pos - 2 && second.leapDamage >= 25 && second.leapDamage <= 45),
				"暴力折跃四级命中相邻目标并击退一格");
		h.check(h.get(() -> second.buff(Paralysis.class) != null && second.buff(Paralysis.class).cooldown() == 5),
				"暴力折跃四级麻痹五回合");
	}
}
