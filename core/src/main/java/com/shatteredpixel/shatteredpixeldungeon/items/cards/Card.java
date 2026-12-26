package com.shatteredpixel.shatteredpixeldungeon.items.cards;

import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ToxicGasRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;

/** A card is a pure data object; it is never placed in the hero's belongings. */
public class Card implements Bundlable {

	public CardType type;
	public int power;
	public int gearTier;
	public int gearLevel;
	public Weapon.Enchantment enchantment;

	// 仅记录收录时的面板与本地化名称来源。旧档只保留了阶数和等级，不能据此推断具体装备。
	private Class<?> gearNameSource;
	private String gearCustomName;
	private Class<?> glyphNameSource;
	private int gearMin;
	private int gearMax;

	/** 陷阱卡记录的陷阱类（Trap 子类）。 */
	public Class<?> trapClass;
	/** 传送卡的传送距离。 */
	public int teleportRange;

	/** 运行时标记：这张卡是从临时存储槽打出的（不入档）。 */
	public boolean fromStorage;

	public Card() {
	}

	public Card(CardType type) {
		this(type, 1);
	}

	public Card(CardType type, int power) {
		this.type = type;
		this.power = power;
	}

	public String name() {
		return type == null ? Messages.get(CardType.class, "blank.name") : type.title();
	}

	void collect(EquipableItem item, int min, int max) {
		gearMin = min;
		gearMax = max;
		gearLevel = item.trueLevel();
		gearNameSource = item.getClass();
		gearCustomName = item.customName.isEmpty() ? null : item.customName;
		glyphNameSource = null;
		enchantment = null;
		if (item instanceof MeleeWeapon) {
			MeleeWeapon weapon = (MeleeWeapon) item;
			type = CardType.ATTACK;
			gearTier = weapon.tier;
			enchantment = weapon.enchantment;
			if (weapon instanceof MagesStaff && ((MagesStaff) weapon).wandClass() != null) {
				gearNameSource = ((MagesStaff) weapon).wandClass();
			}
		} else {
			Armor armor = (Armor) item;
			type = CardType.DEFENSE;
			gearTier = armor.tier;
			if (armor.glyph != null) glyphNameSource = armor.glyph.getClass();
		}
	}

	private String gearName() {
		String key = Wand.class.isAssignableFrom(gearNameSource) ? "staff_name" : "name";
		String name = gearCustomName != null ? gearCustomName : Messages.get(gearNameSource, key);
		if (enchantment != null) return enchantment.name(name);
		if (glyphNameSource != null) return Messages.get(glyphNameSource, "name", name);
		return name;
	}

	int finaleSpins() {
		return power >= 2 ? 3 : 2;
	}

	int finaleBonus(Hero hero) {
		if (power < 3 || hero == null) return 0;
		// 华丽收场没有收录装备。只取实际主手面板，避开临时投掷物和武器攻击特效。
		KindOfWeapon hand = hero.belongings.equippedWeapon();
		if (!(hand instanceof Weapon)) return 0;
		Weapon weapon = (Weapon) hand;
		return Math.round((weapon.displayDamage(false) + (float) weapon.displayDamage(true)) / 6f);
	}

	public String desc() {
		String text = type == null ? Messages.get(CardType.class, "blank.desc") : type.desc();
		if (type == CardType.GRAND_FINALE) {
			if (power >= 3) text += "\n" + Messages.get(this, "finale_bonus", finaleBonus(Dungeon.hero));
			return text + "\n" + Messages.get(this, "finale_spin", finaleSpins());
		}
		if (type != CardType.ATTACK && type != CardType.DEFENSE) return text;
		if (gearNameSource == null && gearTier <= 0) return text;

		boolean attack = type == CardType.ATTACK;
		String source;
		if (gearNameSource == null) {
			source = Messages.get(this, attack ? "old_weapon" : "old_armor", gearTier, gearLevel);
		} else if (attack) {
			source = Messages.get(this, "weapon", gearName(), gearLevel, gearTier, gearMin, gearMax);
		} else {
			source = Messages.get(this, "armor", gearName(), gearLevel, gearTier, gearMin, gearMax);
		}
		int rank = Dungeon.hero == null ? 0 : Dungeon.hero.pointsInTalent(Talent.CARD_ENCHANT);
		String bonus = rank == 0 ? Messages.get(this, "no_bonus")
				: Messages.get(this, attack ? "damage_bonus" : "shield_bonus", CardEffects.gearBonus(this, rank));
		return text + "\n\n" + source + "\n" + bonus;
	}

	public Card copyPower(int newPower) {
		power = newPower;
		return this;
	}

	public Card copy() {
		Card c = new Card(type, power);
		c.gearTier = gearTier;
		c.gearLevel = gearLevel;
		c.enchantment = enchantment;
		c.gearNameSource = gearNameSource;
		c.gearCustomName = gearCustomName;
		c.glyphNameSource = glyphNameSource;
		c.gearMin = gearMin;
		c.gearMax = gearMax;
		c.trapClass = trapClass;
		c.teleportRange = teleportRange;
		return c;
	}

	private static final String TYPE = "type";
	private static final String POWER = "power";
	private static final String GEAR_TIER = "gear_tier";
	private static final String GEAR_LEVEL = "gear_level";
	private static final String GEAR_NAME = "gear_name";
	private static final String CUSTOM_NAME = "gear_custom_name";
	private static final String GLYPH_NAME = "glyph_name";
	private static final String GEAR_MIN = "gear_min";
	private static final String GEAR_MAX = "gear_max";
	private static final String ENCHANTMENT = "enchantment";
	private static final String TRAP_CLASS = "trap_class";
	private static final String TELEPORT_RANGE = "teleport_range";

	@Override
	public void storeInBundle(Bundle bundle) {
		bundle.put(TYPE, type.name());
		bundle.put(POWER, power);
		bundle.put(GEAR_TIER, gearTier);
		bundle.put(GEAR_LEVEL, gearLevel);
		if (gearNameSource != null) {
			bundle.put(GEAR_NAME, gearNameSource);
			if (gearCustomName != null) bundle.put(CUSTOM_NAME, gearCustomName);
			if (glyphNameSource != null) bundle.put(GLYPH_NAME, glyphNameSource);
			bundle.put(GEAR_MIN, gearMin);
			bundle.put(GEAR_MAX, gearMax);
		}
		bundle.put(ENCHANTMENT, enchantment);
		bundle.put(TRAP_CLASS, trapClass == null ? "" : trapClass.getName());
		bundle.put(TELEPORT_RANGE, teleportRange);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		try {
			type = CardType.valueOf(bundle.getString(TYPE));
		} catch (Exception e) {
			type = CardType.BLANK;
		}
		power = bundle.getInt(POWER);
		gearTier = bundle.getInt(GEAR_TIER);
		gearLevel = bundle.getInt(GEAR_LEVEL);
		gearNameSource = bundle.contains(GEAR_NAME) ? bundle.getClass(GEAR_NAME) : null;
		gearCustomName = bundle.contains(CUSTOM_NAME) ? bundle.getString(CUSTOM_NAME) : null;
		glyphNameSource = bundle.contains(GLYPH_NAME) ? bundle.getClass(GLYPH_NAME) : null;
		gearMin = bundle.getInt(GEAR_MIN);
		gearMax = bundle.getInt(GEAR_MAX);
		enchantment = (Weapon.Enchantment) bundle.get(ENCHANTMENT);
		trapClass = null;
		String tc = bundle.getString(TRAP_CLASS);
		if (tc != null && !tc.isEmpty()) {
			try {
				trapClass = Class.forName(tc);
			} catch (ClassNotFoundException e) {
				trapClass = null;
			}
		}
		// 旧版随机池会抽到只作地形标记、没有触发效果的陷阱。保留牌数，退回空白卡。
		if (type == CardType.TRAP && (trapClass == null || !Trap.class.isAssignableFrom(trapClass)
				|| trapClass == VaultLevel.VaultFlameTrap.class || trapClass == ToxicGasRoom.ToxicVent.class)) {
			type = CardType.BLANK;
			trapClass = null;
		}
		teleportRange = bundle.getInt(TELEPORT_RANGE);
	}
}
