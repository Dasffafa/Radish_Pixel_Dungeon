package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.OutgoingDamageModifier;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfTenacity;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CompositeCrossbow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Crossbow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.lang.reflect.Constructor;

public class SharedBow implements Scenario {
	public String describe() { return "联动附魔的暴击、伤害、命中、落空、魔免和弩箭互斥"; }

	public static class Knife extends ThrowingKnife {
		float accuracy;
		boolean resonating;

		@Override public int proc(Char user, Char target, int damage) {
			resonating = Resonance.isResonanceActive(user, this);
			return super.proc(user, target, damage);
		}
		int saturation, harmony, reversal, fluctuation;

		@Override public float accuracyFactor(Char user, Char target) {
			return accuracy = super.accuracyFactor(user, target);
		}

		@Override public void modifyDamageInfo(Char user, Char target, DamageInfo info) {
			super.modifyDamageInfo(user, target, info);
			saturation = harmony = reversal = fluctuation = 0;
			for (OutgoingDamageModifier m : info.getFinalMultiplicatives()) {
				if ("saturation".equalsIgnoreCase(m.getSource())) saturation++;
				if ("harmony".equalsIgnoreCase(m.getSource())) harmony++;
				if ("reversal".equalsIgnoreCase(m.getSource())) reversal++;
				if ("fluctuation".equalsIgnoreCase(m.getSource())) fluctuation++;
			}
		}
	}

	private void checkChance(H h, Hero hero, Knife knife, SpiritBow bow) {
		int[] draws = new int[600];
		Random.pushGenerator(3900L);
		try {
			for (int i = 0; i < draws.length; i++) draws[i] = Random.Int(3);
		} finally {
			Random.popGenerator();
		}
		for (int points = 1; points <= 3; points++) {
			hero.talents.get(2).put(Talent.SHARED_ENCHANTMENT, points);
			Random.pushGenerator(3900L);
			int hits = 0;
			boolean correct = true;
			try {
				for (int die : draws) {
					SpiritBow preview = Reflect.call(knife, "rollSharedBow", new Class[]{Hero.class, boolean.class}, hero, true);
					SpiritBow shared = Reflect.call(knife, "rollSharedBow", new Class[]{Hero.class, boolean.class}, hero, false);
					if (shared == bow) hits++;
					correct &= preview == null && shared == (die < points ? bow : null);
				}
			} finally {
				Random.popGenerator();
			}
			h.check(correct, "联动 +" + points + " 逐次对照三面骰，普通附魔预览不消耗判定");
			h.note("联动 +" + points + " 实际 " + hits + "/" + draws.length);
		}
	}

	private void checkSplit(H h, Hero hero, Knife knife, HuntressHits.Target target) {
		try {
			Constructor<MissileWeapon.SplitShot> ctor = MissileWeapon.SplitShot.class.getDeclaredConstructor(Hero.class);
			ctor.setAccessible(true);
			MissileWeapon.SplitShot split = ctor.newInstance(hero);
			int before = target.HP;
			knife.reversal = 0;
			hero.belongings.thrownWeapon = new ThrowingKnife();
			Weapon previous = (Weapon)hero.belongings.thrownWeapon;
			try {
				Reflect.call(knife, "resolveSplitProjectile", new Class[]{MissileWeapon.SplitShot.class, int.class}, split, target.pos);
				h.check(target.HP == before && knife.reversal == 1, "分裂投掷同样结算逆转");
				h.check(hero.belongings.thrownWeapon == previous, "分裂投掷结束后恢复此前的投掷物");
			} finally {
				hero.belongings.thrownWeapon = null;
			}
		} catch (ReflectiveOperationException ex) {
			throw new AssertionError(ex);
		}
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		HuntressHits.Target target = h.spawn(new HuntressHits.Target(), Arena.c(14, 10));
		h.world("同一把飞刀只判定一次联动", () -> {
			Hero hero = Dungeon.hero;
			hero.STR = 22;
			hero.HP = hero.HT / 2;
			hero.belongings.ring = new RingOfTenacity();
			hero.belongings.ring.activate(hero);
			Reflect.set(hero, "attackSkill", Char.INFINITE_ACCURACY);
			target.HP = target.HT = 2000;
			target.state = target.PASSIVE;
			SpiritBow bow = hero.belongings.getItem(SpiritBow.class);
			Knife knife = new Knife();
			bow.enchant(new Reversal());
			h.check(hero.shoot(target, knife) && target.HP < 2000, "未学天赋不借用逆转");
			checkChance(h, hero, knife, bow);
			checkSplit(h, hero, knife, target);
			bow.enchant(new Projecting());
			MissileWeapon bolt = new CompositeCrossbow().combinedArrow();
			Class<?>[] params = {Hero.class, boolean.class};
			h.check(Reflect.call(bolt, "rollSharedBow", params, hero, true) == bow
					&& Reflect.call(bolt, "rollSharedBow", params, hero, false) == null,
					"复合弩箭沿用索敌瞄准，命中时不再额外触发一次");
			bow.enchant(new Reversal());
			int hp = target.HP;
			h.check(hero.shoot(target, knife) && target.HP == hp && knife.reversal == 1, "满级联动只结算一次逆转，命中伤害归零");
			hp = target.HP;
			target.evasion = Char.INFINITE_EVASION;
			h.check(!hero.shoot(target, knife) && target.HP < hp, "联动逆转在落空时补上伤害");
			hp = target.HP;
			Buff.affect(hero, MagicImmune.class, 5f);
			h.check(!hero.shoot(target, knife) && target.HP == hp, "魔免时落空不补伤害");
			target.evasion = 0;
			h.check(hero.shoot(target, knife) && target.HP < hp && knife.reversal == 0, "魔免时命中不触发逆转");
			Buff.detach(hero, MagicImmune.class);
			hero.HP = hero.HT / 2;

			bow.enchant(new Insight());
			hero.shoot(target, knife);
			Insight.MindEyeTracker eye = hero.buff(Insight.MindEyeTracker.class);
			h.check(eye != null && eye.stacks == 1, "飞刀借用心眼积累一层");
			hero.shoot(target, bow.knockArrow());
			h.check(eye != null && eye == hero.buff(Insight.MindEyeTracker.class) && eye.stacks == 2,
					"借来的层数跟随弓，灵能箭不重复联动");
			bow.enchant(new Survival());
			float base = knife.accuracyFactor(hero, target);
			hero.shoot(target, knife);
			h.check(knife.accuracy > base, "联动求生时，命中检定前已经生效");
			h.check(knife.accuracyFactor(hero, target) == base && hero.belongings.thrownWeapon == null, "离手后联动不残留");

			knife.enchant(new Saturation());
			bow.enchant(new Harmony());
			h.check(hero.shoot(target, knife) && knife.saturation == 1 && knife.harmony == 1, "自身附魔和借用的附魔各生效一次");
			bow.enchant(new Fluctuation());
			h.check(hero.shoot(target, knife) && knife.fluctuation == 1, "联动伤害浮动生效");
			bow.enchant(new Saturation());
			h.check(hero.shoot(target, knife) && knife.saturation == 1, "相同伤害倍率不重复叠加");

			bow.enchant(new Clash());
			knife.enchant(new Clash());
			h.check(knife.proc(hero, target, 10) == 14, "交锋短弓与交锋飞刀只放大一次伤害");
			Buff.detach(target, Clash.ClashMark.class);

			Crossbow launcher = new Crossbow();
			hero.belongings.weapon = launcher;
			launcher.enchant(new Harmony());
			bow.enchant(new Reversal());
			Dart dart = new Dart();
			dart.throwPos(hero, target.pos);
			hp = target.HP;
			h.check(hero.shoot(target, dart) && target.HP < hp, "飞镖配附魔弩不会借用短弓");
			launcher.enchant((Weapon.Enchantment)null);
			hp = target.HP;
			h.check(hero.shoot(target, dart) && target.HP == hp, "普通弩的飞镖可以借用短弓");
			launcher.enchant(new Clash());
			hero.belongings.weapon = new Sword();
			h.check(!dart.crossbowHasEnchant(hero) && !dart.hasEnchant(Clash.class, hero)
					&& !dart.crossbowHasEnchant(target), "卸弩或其他角色攻击时不会沿用缓存");
			h.check(hero.shoot(target, dart) && target.HP == hp && target.buff(Clash.ClashMark.class) == null, "过期弩的缓存不触发交锋也不阻止联动");

			knife.enchant((Weapon.Enchantment)null);
			bow.enchant(new Resonance());
			hero.belongings.armor.inscribe(new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Resonance());
			h.check(hero.shoot(target, knife) && knife.resonating, "共鸣能与护甲配对");
			bow.enchantment = new Kinetic();
			Buff.affect(hero, Kinetic.ConservedDamage.class).setBonus(30);
			hp = target.HP;
			h.check(hero.shoot(target, knife) && target.HP < hp - 25 && hero.buff(Kinetic.ConservedDamage.class) == null,
					"旧档的联动恒动能释放并消耗已存伤害");
			Buff.affect(hero, Kinetic.ConservedDamage.class).setBonus(30);
			hp = target.HP;
			h.check(hero.shoot(target, bow.knockArrow()) && target.HP < hp - 25 && hero.buff(Kinetic.ConservedDamage.class) == null,
					"旧档的恒动灵箭能释放并消耗已存伤害");
		});
	}
}
