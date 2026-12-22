package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector.Belief;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.JumbleTalents;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.TalentRequirement;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Wheelchair;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.SmallWoodenCross;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.PulseWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** 职业开局专属物品登记表。 */
public final class ClassSpecificItems {

	private static final List<Entry> ENTRIES = Collections.unmodifiableList(Arrays.asList(
			new Entry(HeroClasses.WARRIOR, BrokenSeal.class),
			new Entry(HeroClasses.MAGE, MagesStaff.class),
			new Entry(HeroClasses.ROGUE, CloakOfShadows.class),
			new Entry(HeroClasses.HUNTRESS, SpiritBow.class),
			new Entry(HeroClasses.RECTOR, SmallWoodenCross.class),
			new Entry(HeroClasses.MOONLIGHT, Wheelchair.class),
			new Entry(HeroClasses.CARDTRICKSTER, CardDrawer.class),
			new Entry(HeroClasses.ENGINEER, PulseWand.class)
	));

	private ClassSpecificItems() { }

	public static HeroClass ownerOf(Item item) {
		return item == null ? null : ownerOfType(item.getClass());
	}

	public static HeroClass ownerOfType(Class<? extends Item> type) {
		for (Entry entry : ENTRIES) {
			if (entry.owns(type)) return entry.owner;
		}
		return null;
	}

	public static List<Class<? extends Item>> itemsFor(HeroClass owner) {
		for (Entry entry : ENTRIES) {
			if (entry.owner == owner) return entry.itemClasses;
		}
		return Collections.emptyList();
	}

	// 杂散的镜像和后续变身共用候选条件。没有信仰或牌组时避开无法使用的专属物品。
	public static boolean canMirror(Hero hero, HeroClass owner) {
		if (owner == HeroClasses.RECTOR) return hero.buff(Belief.class) != null && TalentRequirement.isActive(hero, Belief.class);
		if (owner == HeroClasses.CARDTRICKSTER) return hero.cardDeck != null;
		return !itemsFor(owner).isEmpty();
	}

	/** 创建其他职业的专属物品，首次出现时使用自身初始状态。 */
	public static Item replacementFor(Item oldItem) {
		return replacementFor(oldItem, null);
	}

	public static Item replacementFor(Item oldItem, Hero hero) {
		HeroClass oldOwner = ownerOf(oldItem);
		if (oldOwner == null) return null;

		boolean inVault = hero != null && EscapeCrystal.holdsBelongings(hero);
		ArrayList<Class<? extends Item>> candidates = new ArrayList<>();
		for (Entry entry : ENTRIES) {
			if (entry.owner != oldOwner && (!inVault || canMirror(hero, entry.owner))) {
				for (Class<? extends Item> candidate : entry.itemClasses) {
					if (hero != null && oldItem instanceof Artifact && oldItem.isEquipped(hero)
							&& Artifact.wearingType(hero, candidate)) continue;
					if (hero == null || JumbleTalents.canRollWithReplacement(hero, oldItem, candidate)) {
						candidates.add(candidate);
					}
				}
			}
		}
		if (candidates.isEmpty()) return null;

		Class<? extends Item> chosen = Random.element(candidates);
		if (inVault) {
			if (chosen == CardDrawer.class) chosen = CardDrawer.Mirror.class;
			if (chosen == Wheelchair.class) chosen = Wheelchair.Mirror.class;
		}
		// 宝库的魔杖与黑镜一样不自带法杖，否则会被棱晶认作已经灌注的战利品。
		Item replacement = chosen == MagesStaff.class && !inVault
				? new MagesStaff(new WandOfMagicMissile())
				: Reflection.newInstance(chosen);
		if (replacement == null) return null;
		replacement.identify();

		return replacement;
	}

	private static final class Entry {
		final HeroClass owner;
		final List<Class<? extends Item>> itemClasses;

		@SafeVarargs
		Entry(HeroClass owner, Class<? extends Item>... itemClasses) {
			this.owner = owner;
			this.itemClasses = Collections.unmodifiableList(Arrays.asList(itemClasses));
		}

		boolean owns(Class<?> itemClass) {
			for (Class<? extends Item> registered : itemClasses) {
				if (registered.isAssignableFrom(itemClass)) return true;
			}
			return false;
		}
	}
}
