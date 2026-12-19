package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.OutgoingDamageModifier;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CompositeCrossbow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Crossbow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class BowDamage implements Scenario {
	public String describe() { return "灵能箭、复合弩箭和弩射飞镖的附魔来源与魔法免疫"; }

	private void checkModifiers(H h, Hero hero, Char target, MissileWeapon arrow, boolean immune) {
		Weapon bow = arrow.enchantmentSource(hero);
		for (Weapon.Enchantment e : new Weapon.Enchantment[]{new Harmony(), new Saturation(), new Reversal(), new Fluctuation()}) {
			bow.enchant(e);
			hero.belongings.thrownWeapon = arrow;
			try {
				DamageInfo info = AttackBundle.build(hero, target, 100, false, 1, 1, 0);
				int count = 0;
				for (OutgoingDamageModifier m : info.getFinalMultiplicatives()) {
					if (e.getClass().getSimpleName().equalsIgnoreCase(m.getSource())) count++;
				}
				h.check(info.getSourceItem() == arrow && count == (immune ? 0 : 1), arrow.getClass().getSimpleName() + " " + e.name()
						+ (immune ? " 魔免时不生效" : " 仅结算一次") + "，实际 " + count);
			} finally {
				hero.belongings.thrownWeapon = null;
			}
		}
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		HuntressHits.Target target = h.spawn(new HuntressHits.Target(), Arena.c(14, 10));
		h.world("对照附魔叠加次数", () -> {
			Hero hero = Dungeon.hero;
			SpiritBow bow = hero.belongings.getItem(SpiritBow.class);
			CompositeCrossbow crossbow = new CompositeCrossbow();
			hero.belongings.weapon = crossbow;
			hero.belongings.armor = null;
			hero.STR = 22;
			for (boolean immune : new boolean[]{false, true}) {
				if (immune) Buff.affect(hero, MagicImmune.class, 5f);
				checkModifiers(h, hero, target, bow.knockArrow(), immune);
				checkModifiers(h, hero, target, bow.altknockArrow(), immune);
				checkModifiers(h, hero, target, crossbow.combinedArrow(), immune);
				Crossbow launcher = new Crossbow();
				hero.belongings.weapon = launcher;
				Dart dart = new Dart();
				dart.throwPos(hero, target.pos);
				h.check(dart.enchantmentSource(hero) == launcher && dart.enchantmentSource(target) == dart,
						"飞镖只借玩家手中的弩，同场怪物不借用玩家的附魔");
				checkModifiers(h, hero, target, dart, immune);
				dart.enchant(new Saturation());
				h.check(dart.enchantmentSource(hero) == dart, "有自身附魔的飞镖使用自己的伤害修正");
				checkModifiers(h, hero, target, dart, immune);
				dart.enchant((Weapon.Enchantment) null);
				hero.belongings.weapon = crossbow;
				h.check(dart.enchantmentSource(hero) == dart, "卸弩后不能沿用上一发缓存的附魔");
			}
			Buff.detach(hero, MagicImmune.class);
			Reflect.set(hero, "attackSkill", Char.INFINITE_ACCURACY);
			target.HP = target.HT = 1000;
			target.state = target.PASSIVE;
			crossbow.enchant((Weapon.Enchantment) null);
			bow.enchant(new Reversal());
			h.check(hero.shoot(target, bow.knockArrow()) && target.HP == 1000, "逆转的命中一击不造成直接伤害");
			int hp = target.HP;
			target.evasion = Char.INFINITE_EVASION;
			h.check(!hero.shoot(target, bow.knockArrow()) && target.HP < hp, "逆转的落空一击造成短弓伤害");
			hp = target.HP;
			Buff.affect(hero, MagicImmune.class, 5f);
			h.check(!hero.shoot(target, bow.knockArrow()) && target.HP == hp, "魔法免疫时逆转落空不再补伤害");
		});
	}
}
