package com.shatteredpixel.shatteredpixeldungeon.damage;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.WeaponFamily;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.WeaponFamily.Form;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import java.util.HashMap;

import static com.shatteredpixel.shatteredpixeldungeon.items.weapon.WeaponFamily.Form.*;

public enum WeaponMatchup {
	NEUTRAL(null, null),
	BRITTLE(PIERCE, STRIKE, Skeleton.class, Statue.class, ArmoredStatue.class, Golem.class),
	SHELL(SLASH, STRIKE, Crab.class, Headcrab.class, Scorpio.class, DM100.class, DM200.class, DM201.class),
	ARMORED(SLASH, PIERCE, Guard.class, ArmoredBrute.class),
	MASSIVE(STRIKE, PIERCE, Brute.class, Ghoul.class),
	NIMBLE(STRIKE, SLASH, Bat.class, Snake.class, Spinner.class, RipperDemon.class),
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
		if (target.alignment != Char.Alignment.ENEMY) return NEUTRAL;
		WeaponMatchup profile = profiles.get(target.getClass());
		return profile == null ? NEUTRAL : profile;
	}

	public static WeaponFamily family(DamageInfo info) {
		WeaponFamily family = WeaponFamily.of(info.getSourceItem());
		if (info.getSourceItem() == null && info.getSource() instanceof Weapon) {
			family = WeaponFamily.of((Weapon) info.getSource());
		}
		return family;
	}

	public static float factor(Char target, DamageInfo info, DamageType component) {
		if (component != DamageType.PHYSICAL && component != DamageType.PHYSICAL_NO_ARMOR) return 1f;
		if (info.getType() == null || info.getType() == DamageType.UNKNOWN) return 1f;
		WeaponMatchup profile = of(target);
		if (profile == NEUTRAL) return 1f;
		WeaponFamily family = family(info);
		if (family == null) return 1f;
		return profile.factor(family.form);
	}

	public float factor(Form form) {
		return form == strong ? 0.75f : form == weak ? 1.25f : 1f;
	}

	public String description() {
		return this == NEUTRAL ? "" : "\n\n" + Messages.get(WeaponFamily.class, "matchup", strong.label(), weak.label());
	}
}
