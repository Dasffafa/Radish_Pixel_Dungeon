package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PhysicalEmpower;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.ForceField;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Kinetic;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import rpdtest.Reflect;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerFieldRules implements Scenario {

	@Override
	public String describe() {
		return "力场防御区间、动能转存、余效状态与主动防御边界";
	}

	private static int stored(Hero hero) {
		int damage = 0;
		for (Kinetic.ConservedDamage buff : hero.buffs(Kinetic.ConservedDamage.class)) damage += buff.damageBonus();
		return damage;
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		int pos = h.heroPos(), width = h.get(() -> Dungeon.level.width());
		Hero hero = h.get(() -> Dungeon.hero);
		EngineerTriggers.Target close = h.spawn(new EngineerTriggers.Target(), pos + 1);
		h.spawn(new Rat(), pos - 2 * width - 2);
		h.spawn(new Rat(), pos + 3 * width);
		h.world("护甲基础消耗与五档力场", () -> {
			h.check(new ForceField().chargeUse(hero) == 35, "力场消耗 35");
			hero.armorAbility = new ForceField();
			hero.HP = hero.HT = 500;
			close.HP = close.HT = 500;
			for (int rank = 0; rank <= 4; rank++) {
				hero.talents.get(3).put(Talent.MECHANICAL_REFINEMENT, rank);
				hero.talents.get(3).put(Talent.MOMENTUM_TRANSFORM, rank);
				ForceField.Field field = Buff.affect(hero, ForceField.Field.class, 15);
				h.check(Reflect.<Integer>call(field, "min", new Class<?>[0]) == 5 + 5 * rank
						&& Reflect.<Integer>call(field, "max", new Class<?>[0]) == 20 + 5 * rank,
						"力学精研的吸收区间 +" + rank);
				for (Kinetic.ConservedDamage buff : hero.buffs(Kinetic.ConservedDamage.class)) buff.detach();
				Buff.affect(hero, PhysicalEmpower.class).set(3, 3);
				hero.damage(new DamageInfo(4, DamageType.PHYSICAL_NO_ARMOR, close));
				h.check(stored(hero) == rank && hero.HP == 500, "实际吸收四点后按四分之一递增转存 +" + rank + " 实得 " + stored(hero));
				h.check(hero.buff(PhysicalEmpower.class).left == 3 && hero.buff(PhysicalEmpower.class).dmgBoost == 3,
						"不覆盖广义拆卸的增伤 +" + rank);
			}
			Buff.detach(hero, PhysicalEmpower.class);
			AttackBundle.build(hero, close, 10, false, 1, 1, 0);
			h.check(stored(hero) == 4, "伤害预览不消耗蓄能");
			hero.shoot(close, new ThrowingStone());
			h.check(stored(hero) == 4, "投掷武器不能带走主手的蓄能");
			close.dodge = true;
			hero.attack(close);
			h.check(stored(hero) == 4, "闪避不消耗蓄能");
			close.dodge = false;
		});
		h.saveAndReload();
		h.world("叠加与余效", () -> {
			Hero restored = Dungeon.hero;
			Rat near = (Rat) Dungeon.level.findMob(pos + 1);
			Rat edge = (Rat) Dungeon.level.findMob(pos - 2 * width - 2);
			Rat far = (Rat) Dungeon.level.findMob(pos + 3 * width);
			h.check(stored(restored) == 4, "蓄能读档保留");
			restored.damage(new DamageInfo(4, DamageType.PHYSICAL_NO_ARMOR, near));
			h.check(stored(restored) == 8, "同一武器连续吸收伤害可累积");
			restored.talents.get(3).put(Talent.ACTIVE_DEFENSE, 4);
			Reflect.set(restored.buff(ForceField.Field.class), "canDetach", true);
			restored.damage(new DamageInfo(4, DamageType.PHYSICAL_NO_ARMOR, near));
			h.check(near.buff(Blindness.class) != null && near.buff(Vertigo.class) != null
					&& near.buff(Cripple.class) != null && near.buff(Weakness.class) != null
					&& near.buff(Vulnerable.class) != null, "内圈完整附加三种五回合负面效果");
			h.check(edge.buff(Blindness.class) != null && edge.buff(Vertigo.class) != null
					&& edge.buff(Cripple.class) == null && edge.buff(Weakness.class) == null
					&& edge.buff(Vulnerable.class) == null && far.buff(Blindness.class) == null,
					"五格方阵外圈仅失明和眩晕，范围外无影响");
			h.check(stored(restored) == 12, "最后一次吸收也能转存");
			h.check(restored.belongings.weapon.doUnequip(restored, true, false) && stored(restored) == 0,
					"卸下主武器清除附着于它的动能");
		});
	}
}
