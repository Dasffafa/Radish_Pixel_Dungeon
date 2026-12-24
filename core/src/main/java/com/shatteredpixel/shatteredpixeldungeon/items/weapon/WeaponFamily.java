package com.shatteredpixel.shatteredpixeldungeon.items.weapon;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.*;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import java.util.HashMap;

public enum WeaponFamily {
	SWORD(Form.SLASH, Aberforth.class, Sword.class, Greatsword.class, Shortsword.class, Longsword.class, WornShortsword.class, Bloodblade.class, DarkShadowSword.class, Darksword.class, FogSword.class, GiantKiller.class, Glasssword.class, KnightGS.class, RunicBlade.class, WhiteKingGodSword.class, WingSword.class, NamelessSword.class),
	BLADE(Form.SLASH, KillBoatSword.class, Glaive.class, AntiqueKatana.class, Masamune.class, Muramasa.class, Scimitar.class, Katana.class, Yamato.class, RuneSlade.class, MultiTool.class, PaperCutter.class, SpaceFragment.class, Cutterhead.class, CircleSword.class, HeadCleaver.class),
	AXE(Form.SLASH, Axe_D.class, BattleAxe.class, Greataxe.class, HandAxe.class, RavenousHydra.class, Tomahawk.class),
	ODACHI(Form.STRIKE, Taijutsu.class),
	CHAIN_SCYTHE(Form.STRIKE, LockChain.class),
	SCYTHE(Form.SLASH, Scythe.class, Sickle.class, WarScythe.class, SilentPriceBlade.class),
	CLAW(Form.SLASH, BoneClaw.class),
	SPEAR(Form.PIERCE, Chibayari.class, BoneSpear.class, RottenLance.class, Seekingspear.class, SnakeSpear.class, Spear.class, FishingSpear.class, Javelin.class, ThrowingSpear.class, Trident.class),
	DAGGER(Form.PIERCE, AssassinsBlade.class, Dagger.class, Dirk.class, DirkOfB.class, Grimtooth.class, Sai.class, SilverSting.class, SufferingDagger.class, Kunai.class, ThrowingKnife.class),
	THRUSTING_SWORD(Form.PIERCE, Rapier.class, DualDuelDaggers.class),
	SPIKE(Form.PIERCE, Katar.class, Pickaxe.class, ReplacePoint.class, Senbon.class, ThrowingSpike.class, GrapplingHook.class),
	ARROW(Form.PIERCE, Dart.class, SpiritBow.SpiritArrow.class, SpiritBow.ALTSpiritArrow.class, CompositeCrossbow.CrossbowArrow.class),
	BOW(Form.PIERCE, SpiritBow.class),
	BLUNT(Form.STRIKE, Crowbar.class, Spanner.class, Waterwheel.class),
	HAMMER(Form.STRIKE, EchoplexHammer.class, Mace.class, WarHammer.class, ThrowingHammer.class, ThrowingClub.class, Bolas.class),
	STAFF(Form.STRIKE, JutteChampionWeapon.class, Tonfa.class, Belladonna.class, EnemyFlag.class, LongStick.class, MagesStaff.class, Quarterstaff.class, ZenStaff.class),
	FIST(Form.STRIKE, Gauntlet.class, Gloves.class, PneumFistGloves.class, ZombieHand.class),
	SHIELD(Form.STRIKE, BladeShield.class, EndGuard.class, Greatshield.class, RoundShield.class),
	FLEXIBLE(Form.STRIKE, Flail.class, Whip.class, ThrowingChain.class),
	CROSSBOW(Form.STRIKE, Crossbow.class, CompositeCrossbow.class, ScorpionCrossbow.class),
	RELIC(Form.STRIKE, Beecomb.class, CelestialSphere.class, Holyankh.class, MetalCross.class, Morello.class, Rlyeh.class, ShadowBooks.class),
	HEAVY(Form.STRIKE, BreakBall.class, ForceCube.class, HeavyBoomerang.class, TheGreatDead.class, ThrowingStone.class),
	THROWING_BLADE(Form.SLASH, Shuriken.class),
	CANNON(Form.STRIKE, HeavyCannon.class, HolyDecree.class);

	public enum Form {
		STRIKE, PIERCE, SLASH;

		public String label() {
			return Messages.get(WeaponFamily.class, name());
		}
	}

	public final Form form;
	private final Class<?>[] weapons;
	private static final HashMap<Class<?>, WeaponFamily> families = new HashMap<>();

	static {
		for (WeaponFamily family : values()) {
			for (Class<?> weapon : family.weapons) families.put(weapon, family);
		}
	}

	WeaponFamily(Form form, Class<?>... weapons) {
		this.form = form;
		this.weapons = weapons;
	}

	public static WeaponFamily of(Item item) {
		if (!(item instanceof Weapon)) return null;
		for (Class<?> c = item.getClass(); c != Weapon.class && c != null; c = c.getSuperclass()) {
			WeaponFamily family = families.get(c);
			if (family != null) return family;
		}
		return null;
	}

	public enum Category {
		SWORD, BLADE, SPEAR, WHIP, STAFF, SHIELD, FIREARM, SCYTHE, HAMMER, OTHER;

		public String label() {
			return Messages.get(WeaponFamily.class, "category_" + name());
		}
	}

	public Category category() {
		switch (this) {
			case SWORD: case THRUSTING_SWORD: return Category.SWORD;
			case BLADE: case DAGGER: case THROWING_BLADE: case ODACHI: return Category.BLADE;
			case SCYTHE: case CHAIN_SCYTHE: return Category.SCYTHE;
			case HAMMER: return Category.HAMMER;
			case SPEAR: return Category.SPEAR;
			case FLEXIBLE: return Category.WHIP;
			case STAFF: return Category.STAFF;
			case SHIELD: return Category.SHIELD;
			case CROSSBOW: case CANNON: return Category.FIREARM;
			default: return Category.OTHER;
		}
	}

	public static String describe(Weapon weapon) {
		WeaponFamily family = of(weapon);
		if (family == null) return "";
		return "\n\n" + Messages.get(WeaponFamily.class, "summary",
				family.category().label(), family.form.label());
	}
}
