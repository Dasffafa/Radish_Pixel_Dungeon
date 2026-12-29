package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModState;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Masamune;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTransmutation;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;

import java.util.ArrayList;

/**
 * 杂散变身时负责已装备与背包内非职业专属装备的随机变换，保留等级与 BUC 状态并重新随机词条。
 */
public final class EquipmentTransmuter {

	private EquipmentTransmuter() { }

	public static void transmuteAll(Hero hero) {
		if (hero.belongings.lostInventory()) return;
		ArrayList<Item> items = new ArrayList<>(hero.belongings.backpack.items);
		items.add(hero.belongings.weapon());
		items.add(hero.belongings.secondWep());
		items.add(hero.belongings.armor());
		items.add(hero.belongings.artifact());
		items.add(hero.belongings.ring());
		items.add(hero.belongings.misc());
		for (Item item : items) {
			if (item == null || item.isClassSpecific() || item instanceof ClassArmor || item.quantity() <= 0) continue;
			Item result;
			if (item instanceof Armor) {
				result = createTransmutedArmor((Armor) item);
			} else if (item instanceof Artifact && item.isEquipped(hero)) {
				result = transmuteArtifact(hero, (Artifact) item);
			} else if (item instanceof Ring && item.isEquipped(hero)) {
				result = ScrollOfTransmutation.changeItem(item);
				if (result instanceof Ring && ((Ring) item).isKnown()) ((Ring) result).setKnown();
			} else if (item instanceof MeleeWeapon || item instanceof MissileWeapon || item instanceof Wand) {
				if (item instanceof MeleeWeapon && (((MeleeWeapon) item).tier < 1
						|| ((MeleeWeapon) item).tier > Generator.wepTiers.length)) continue;
				if (item instanceof MissileWeapon && (((MissileWeapon) item).tier < 1
						|| ((MissileWeapon) item).tier > Generator.misTiers.length)) continue;
				result = ScrollOfTransmutation.changeItem(item);
				if (item instanceof Weapon && result instanceof Weapon && result != item) {
					rerollWeaponEnchant((Weapon) item, (Weapon) result);
				}
				if (item instanceof MissileWeapon && result instanceof MissileWeapon) {
					((MissileWeapon) result).copyStackFrom((MissileWeapon) item);
				}
			} else {
				continue;
			}
			if (result == null || result == item) continue;
			result.cursed = item.cursed;
			result.cursedKnown = item.cursedKnown;
			result.levelKnown = item.levelKnown;
			replaceEquipped(hero, item, result);
		}
	}

	private static Artifact transmuteArtifact(Hero hero, Artifact old) {
		// 不消耗本局的唯一神器池，也不让神器在池耗尽后退化为零级戒指。
		ArrayList<Class<?>> choices = new ArrayList<>();
		for (Class<?> type : Generator.Category.ARTIFACT.classes) {
			if (!Artifact.wearingType(hero, type)) choices.add(type);
		}
		while (!choices.isEmpty()) {
			Artifact next = (Artifact) Reflection.newInstance(choices.remove(Random.Int(choices.size())));
			if (next == null || next.isClassSpecific() || Challenges.isItemBlocked(next)) continue;
			next.transferUpgrade(old.visiblyUpgraded());
			if (old instanceof DriedRose) {
				DriedRose rose = (DriedRose) old;
				if (rose.ghostWeapon() != null) Dungeon.level.drop(rose.ghostWeapon(), Dungeon.hero.pos);
				if (rose.ghostArmor() != null) Dungeon.level.drop(rose.ghostArmor(), Dungeon.hero.pos);
			}
			return next;
		}
		return null;
	}

	public static Armor createTransmutedArmor(Armor old) {
		int tier = old.tier;
		if (tier < 1 || tier > 5) return null;

		Generator.Category cat = Generator.armTiers[tier - 1];
		Armor replacement;
		do {
			replacement = (Armor) Generator.randomUsingDefaults(cat);
		} while (replacement.getClass() == old.getClass() && cat.classes.length > 1);
		if (replacement != null) {
			replacement.level(0);
			int level = old.trueLevel();
			if (level > 0) replacement.upgrade(level);
			else if (level < 0) replacement.degrade(-level);
			replacement.levelKnown = old.levelKnown;
			replacement.cursedKnown = old.cursedKnown;
			replacement.cursed = old.cursed;
			rerollArmorGlyph(old, replacement);
			replacement.curseInfusionBonus = old.curseInfusionBonus;
			replacement.glyphHardened = old.glyphHardened;
			replacement.masteryPotionBonus = old.masteryPotionBonus;
			replacement.augment = old.augment;
			ModState.copyTo(old, replacement);
		}
		return replacement;
	}

	public static void rerollWeaponEnchant(Weapon oldW, Weapon newW) {
		if (oldW.hasCurseEnchant()) {
			newW.enchant(Weapon.Enchantment.randomCurseFor(newW));
		} else if (oldW.hasGoodEnchant()) {
			newW.enchant();
		} else {
			newW.enchant(null);
		}
	}

	public static void rerollArmorGlyph(Armor oldA, Armor newA) {
		if (oldA.hasCurseGlyph()) {
			newA.inscribe(Armor.Glyph.randomCurse());
		} else if (oldA.hasGoodGlyph()) {
			newA.inscribe();
		} else {
			newA.inscribe(null);
		}
	}

	public static void replaceEquipped(Hero hero, Item oldItem, Item newItem) {
		if (oldItem == null || newItem == null || oldItem == newItem) return;

		Bundle bindings = Dungeon.quickslot.bindingsFor(oldItem);
		boolean equipped = oldItem.isEquipped(hero);
		if (equipped) {
			oldItem.onDetach();
			((EquipableItem) oldItem).onLoss(hero);
			if (oldItem instanceof Armor) {
				Armor armor = (Armor) oldItem;
				if (armor.glyph != null) armor.glyph.onLoss(hero);
				armor.removeFromWearer(hero);
			}
		} else {
			oldItem.detachAll(hero.belongings.backpack);
		}
		Dungeon.quickslot.clearItem(oldItem);
		if (oldItem instanceof Armor && newItem instanceof Armor) {
			((Armor) oldItem).transferToysTo((Armor) newItem);
		}
		if (equipped) {
			if (hero.belongings.weapon == oldItem) {
				hero.belongings.setWeapon(newItem instanceof KindOfWeapon ? (KindOfWeapon) newItem : null);
			} else if (hero.belongings.secondWep == oldItem) {
				hero.belongings.secondWep = newItem instanceof KindOfWeapon ? (KindOfWeapon) newItem : null;
				if (oldItem instanceof Masamune) Masamune.refreshBlessing(hero);
			} else if (oldItem instanceof Armor && newItem instanceof Armor) {
				hero.belongings.armor = (Armor) newItem;
			} else if (hero.belongings.artifact == oldItem) {
				hero.belongings.artifact = newItem instanceof Artifact ? (Artifact) newItem : null;
			} else if (hero.belongings.ring == oldItem) {
				hero.belongings.ring = newItem instanceof Ring ? (Ring) newItem : null;
			} else if (hero.belongings.misc == oldItem) {
				hero.belongings.misc = newItem instanceof KindofMisc ? (KindofMisc) newItem : null;
			}
		}
		if (newItem instanceof EquipableItem && newItem.isEquipped(hero)) {
			((EquipableItem) newItem).activate(hero);
			((EquipableItem) newItem).onGain(hero);
		} else if (!newItem.collect(hero.belongings.backpack)) {
			Dungeon.level.drop(newItem, hero.pos).sprite.drop();
			newItem = null;
		} else if (newItem.quantity() == 0) {
			newItem = hero.belongings.getSimilar(newItem);
		}
		if (equipped) hero.updateHT(false);
		if (newItem != null && bindings != null) {
			ArrayList<String> actions = newItem.actions(hero);
			boolean bound = false;
			int first = -1;
			for (int slot = 0; slot < QuickSlot.SIZE; slot++) {
				String key = String.valueOf(slot);
				if (!bindings.contains(key)) continue;
				if (first < 0) first = slot;
				String action = bindings.getString(key);
				if (action.isEmpty() || actions.contains(action)) {
					Dungeon.quickslot.setSlot(slot, newItem, action.isEmpty() ? null : action);
					bound = true;
				}
			}
			if (!bound && first >= 0) Dungeon.quickslot.setSlot(first, newItem);
		}
		Item.updateQuickslot();
	}
}
