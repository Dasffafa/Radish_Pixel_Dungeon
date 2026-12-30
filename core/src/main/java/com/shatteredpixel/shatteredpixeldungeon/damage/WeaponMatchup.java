package com.shatteredpixel.shatteredpixeldungeon.damage;

import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SteelBlade;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.MechStatue;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.WeaponFamily;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.WeaponFamily.Form;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import java.util.HashMap;

import static com.shatteredpixel.shatteredpixeldungeon.items.weapon.WeaponFamily.Form.*;

public enum WeaponMatchup {
	NEUTRAL(null, null),
	BRITTLE(PIERCE, STRIKE, Skeleton.class, Statue.class, ArmoredStatue.class, Golem.class, FireCrystalFlower.class),
	SHELL(SLASH, STRIKE, Crab.class, Headcrab.class, Scorpio.class, DM100.class, DM200.class, DM201.class, MD100.class, OversizedCrab.class),
	ARMORED(SLASH, PIERCE, Guard.class, ArmoredBrute.class),
	MASSIVE(STRIKE, PIERCE, Brute.class, Ghoul.class, WoodSpirit.class),
	NIMBLE(STRIKE, SLASH, Bat.class, Snake.class, Spinner.class, RipperDemon.class, SewerRabbit.class, Wyvern.class, Phoenix.class),
	DISPERSED(PIERCE, SLASH, Swarm.class);

	private final Form strong, weak;
	private final Class<?>[] monsters;
	private static final HashMap<Class<?>, WeaponMatchup> profiles = new HashMap<>();

	static {
		for (WeaponMatchup entry : values()) {
			for (Class<?> monster : entry.monsters) profiles.put(monster, entry);
		}
	}

	WeaponMatchup(Form strong, Form weak, Class<?>... monsters) {
		this.strong = strong;
		this.weak = weak;
		this.monsters = monsters;
	}

	// 召唤物和首领变体也会继承普通怪，只有表中明确列出的敌人使用新倍率。
	public static WeaponMatchup of(Char target) {
		if (target instanceof MechStatue) return BRITTLE;
		if (target.alignment != Char.Alignment.ENEMY) return NEUTRAL;
		WeaponMatchup profile = profiles.get(target.getClass());
		return profile == null ? NEUTRAL : profile;
	}

	// 职业护甲会保留原甲阶级，转职或重载不改变强弱关系。次要护甲不叠加。
	public static WeaponMatchup armor(Armor armor) {
		armor = Armor.baseOf(armor);
		if (armor == null) return NEUTRAL;
		switch (armor.tier) {
			case 1: return armor instanceof ClothArmor || armor instanceof ClassArmor ? NEUTRAL : NIMBLE;
			case 2: return ARMORED;
			case 3: return SHELL;
			case 4: return MASSIVE;
			case 5: return BRITTLE;
			default: return NEUTRAL;
		}
	}

	public static Form attackForm(Mob mob) {
		WeaponFamily family = WeaponFamily.of(mob.attackingWeapon());
		if (family != null) return family.form;
		if (mob instanceof Rat || mob instanceof Snake || mob instanceof Bat || mob instanceof Bee
				|| mob instanceof Swarm || mob instanceof Spinner || mob instanceof Scorpio
				|| mob instanceof Piranha || mob instanceof Dog || mob instanceof GiantWorm
				|| mob instanceof Artillerist || mob instanceof RipperDemon || mob instanceof SewerRabbit
				|| mob instanceof Phoenix || mob instanceof FireCrystalFlower) return PIERCE;
		if (mob instanceof Crab || mob instanceof Skeleton || mob instanceof Thief
				|| mob instanceof Guard || mob instanceof Ghoul || mob instanceof Succubus
				|| mob instanceof GnollTrickster || mob instanceof Tengu || mob instanceof ClusteredSkeleton
				|| mob instanceof DesperateAdventurer || mob instanceof OversizedCrab
				|| mob instanceof Wyvern || mob instanceof HellFiend) return SLASH;
		return STRIKE;
	}

	public static Form form(DamageInfo info) {
		if (info.mobAttackForm != null) return info.mobAttackForm;
		WeaponFamily family = WeaponFamily.of(info.getSourceItem());
		if (info.getSourceItem() == null && info.getSource() instanceof Weapon) {
			family = WeaponFamily.of((Weapon) info.getSource());
		}
		return family == null ? null : family.form;
	}

	public static float factor(Char target, DamageInfo info, DamageType component) {
		if (component != DamageType.PHYSICAL && component != DamageType.PHYSICAL_NO_ARMOR) return 1f;
		if (info.getType() == null || info.getType() == DamageType.UNKNOWN) return 1f;
		if (target instanceof Hero) {
			if (info.mobAttackForm == null) return 1f;
			return armor(((Hero)target).belongings.armor()).factor(info.mobAttackForm);
		}
		return of(target).factor(form(info));
	}

	public float factor(Form form) {
		if (form == null) return 1f;
		if (form != strong && form != weak) return 1f;
		int percent = SteelBlade.matchupPercent();
		return (form == strong ? 100 - percent : 100 + percent) / 100f;
	}

	public String description() {
		return this == NEUTRAL ? "" : "\n\n" + Messages.get(WeaponFamily.class, "matchup", strong.label(), weak.label(), SteelBlade.matchupPercent());
	}
}
