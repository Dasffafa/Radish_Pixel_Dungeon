package com.shatteredpixel.shatteredpixeldungeon.actors.hero;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicPoint;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Preparation;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector.Belief;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.TalentSet;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.ItemArmorAttachable;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.ClassSpecificItems;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MultiTool;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;

public final class JumbleTalents {

	private JumbleTalents() { }

	public static void initClass(Hero hero) {
		ensureTiers(hero);
		fill(hero, 0, commonPool(0), 4);
		fill(hero, 1, commonPool(1), 5);
		fill(hero, 2, commonPool(2), 2);
		ensureReef(hero, 0);
		ensureReef(hero, 1);
		ensureReef(hero, 2);
	}

	public static void initSubclass(Hero hero) {
		initClass(hero);
		if (hero.jumbleFirst == HeroSubClasses.NONE || hero.jumbleSecond == HeroSubClasses.NONE) {
			ArrayList<HeroSubClass> pool = new ArrayList<>();
			for (HeroClass cls : HeroClasses.ALL) {
				if (cls == HeroClasses.JUMBLE) continue;
				for (HeroSubClass sub : cls.subClasses()) {
					if (sub != HeroSubClasses.NONE && sub != HeroSubClasses.JOKER
							&& sub != HeroSubClasses.JUTTE_CHAMPION && !pool.contains(sub)) pool.add(sub);
				}
			}
			ArrayList<HeroSubClass> pairs = new ArrayList<>();
			for (int first = 0; first < pool.size(); first++) {
				for (int second = first + 1; second < pool.size(); second++) {
					if (eligibleNewPair(hero, pool.get(first), pool.get(second))) {
						pairs.add(pool.get(first));
						pairs.add(pool.get(second));
					}
				}
			}
			int pair = 2 * Random.Int(pairs.size() / 2);
			hero.jumbleFirst = pairs.get(pair);
			hero.jumbleSecond = pairs.get(pair + 1);
		}
		Talent reef = Talent.reefForTier(2);
		fill(hero, 2, specialPool(hero, 2), 5 + (reef != null && hero.talents.get(2).containsKey(reef) ? 1 : 0));
		ensureReef(hero, 2);
		TalentRequirement.sync(hero);
	}

	// 新抽身份必须凑齐专属栏位。已经拥有这两个身份的旧档才允许以通用天赋补位。
	static boolean eligibleNewPair(Hero hero, HeroSubClass first, HeroSubClass second) {
		LinkedHashSet<Talent> tier4 = new LinkedHashSet<>();
		addTalents(tier4, first.subclassT4());
		addTalents(tier4, second.subclassT4());
		LinkedHashSet<Talent> tier3 = new LinkedHashSet<>();
		addTalents(tier3, first.subclassT3());
		addTalents(tier3, second.subclassT3());
		int existingMissing = 0;
		for (Talent talent : hero.talents.get(2).keySet()) {
			if (missingClassItem(hero, talent, null, null)) existingMissing++;
		}
		tier3.removeAll(hero.talents.get(2).keySet());
		return tier4.size() >= 2 && minimumMissing(hero, new ArrayList<>(tier4), 2, null, null) <= 1
				&& minimumMissing(hero, new ArrayList<>(tier3), 3, null, null) <= 1 - existingMissing;
	}

	public static void initImp(Hero hero) {
		initSubclass(hero);
		ArrayList<Talent> special = specialPool(hero, 3);
		ArrayList<Talent> common = commonPool(3);
		common.removeAll(special);
		// 旧档的两个固定身份可能已凑不齐两项有效专属天赋。保留身份，用通用槽补足空位。
		int count = Math.min(2, special.size());
		fill(hero, 3, common, 4 - count, minimumMissing(hero, special, count, null, null));
		fill(hero, 3, special, 4);
		ensureReef(hero, 3);
	}

	private static void ensureReef(Hero hero, int tier) {
		Talent reef = Talent.reefForTier(tier);
		if (reef == null) return;
		LinkedHashMap<Talent, Integer> map = hero.talents.get(tier);
		Integer existing = map.remove(reef);
		map.put(reef, existing != null ? existing : 0);
	}

	public static void lockTalent(Hero hero, int tier, Talent talent) {
		if (hero == null || tier < 0 || tier >= Talent.MAX_TALENT_TIERS) return;
		if (talent == null || Talent.isReef(talent) || tier >= hero.talents.size()
				|| !hero.talents.get(tier).containsKey(talent)) return;
		hero.jumbleLockedTalents[tier] = talent;
	}

	private static void ensureTiers(Hero hero) {
		while (hero.talents.size() < Talent.MAX_TALENT_TIERS) hero.talents.add(new LinkedHashMap<>());
	}

	private static ArrayList<Talent> commonPool(int tier) {
		LinkedHashSet<Talent> pool = new LinkedHashSet<>();
		for (HeroClass cls : HeroClasses.ALL) {
			if (cls == HeroClasses.JUMBLE) continue;
			TalentSet set = cls.definition().talents();
			Talent[] source;
			switch (tier) {
				case 0: source = set.getTier1(); break;
				case 1: source = set.getTier2(); break;
				case 2: source = set.getTier3(); break;
				case 3: source = set.getTier4(); break;
				default: throw new IllegalArgumentException("Invalid talent tier: " + tier);
			}
			addTalents(pool, source);
		}
		return new ArrayList<>(pool);
	}

	private static ArrayList<Talent> specialPool(Hero hero, int tier) {
		LinkedHashSet<Talent> pool = new LinkedHashSet<>();
		addTalents(pool, tier == 2 ? hero.jumbleFirst.subclassT3() : hero.jumbleFirst.subclassT4());
		addTalents(pool, tier == 2 ? hero.jumbleSecond.subclassT3() : hero.jumbleSecond.subclassT4());
		return new ArrayList<>(pool);
	}

	private static void addTalents(LinkedHashSet<Talent> pool, Talent[] source) {
		if (source == null) return;
		for (Talent talent : source) {
			// 计数槽、礁石和原职业尚未实装的占位天赋不能成为随机奖励。
			if (talent != Talent.D3_SKIPPED && !Talent.isReef(talent) && talent != Talent.ERROR
					&& !talent.name().startsWith("PLACEHOLDER_")) pool.add(talent);
		}
	}

	private static void fill(Hero hero, int tier, ArrayList<Talent> pool, int size) {
		fill(hero, tier, pool, size, 0);
	}

	private static void fill(Hero hero, int tier, ArrayList<Talent> pool, int size, int reservedMissing) {
		LinkedHashMap<Talent, Integer> talents = hero.talents.get(tier);
		int budget = 1 - reservedMissing;
		for (Talent talent : talents.keySet()) if (missingClassItem(hero, talent, null, null)) budget--;
		pool.removeAll(talents.keySet());
		if (tier < 2) pool.removeAll(hero.talents.get(1 - tier).keySet());
		while (talents.size() < size && !pool.isEmpty()) {
			Talent candidate = pool.remove(Random.Int(pool.size()));
			boolean missing = missingClassItem(hero, candidate, null, null);
			if (missing && budget <= 0) continue;
			talents.put(candidate, 0);
			if (missing) budget--;
		}
		if (talents.size() < size) throw new IllegalStateException("Insufficient usable Jumble talent pool for tier " + tier);
	}

	private static Class<? extends Item> classItem(Talent talent) {
		if (talent == Talent.IRON_WILL || talent == Talent.RUNIC_TRANSFERENCE) return BrokenSeal.class;
		if (talent == Talent.LIGHT_CLOAK) return CloakOfShadows.class;
		if (talent == Talent.EFFICIENT_DISMANTLING) return MultiTool.class;
		Class<? extends com.watabou.utils.Bundlable> requirement = talent.requirement();
		if (requirement == null || !Item.class.isAssignableFrom(requirement)) return null;
		Class<? extends Item> type = requirement.asSubclass(Item.class);
		return ClassSpecificItems.ownerOfType(type) == null ? null : type;
	}

	private static boolean missingClassItem(Hero hero, Talent talent, Item removed, Class<? extends Item> replacement) {
		Class<? extends Item> type = classItem(talent);
		if (type == null) return false;
		if (replacement != null && type.isAssignableFrom(replacement)) return false;
		for (Item item : hero.belongings) {
			if (item != removed && type.isInstance(item)) return false;
			if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor) {
				for (ItemArmorAttachable attachment : ((com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor) item).getToys()) {
					if (attachment != removed && type.isInstance(attachment)) return false;
				}
			}
		}
		// 尚未发放的依赖会在首次加点时提供，不能当成永久不可用。
		return talent.requirement() != type || hero.talentRequirementItems.contains(type.getName());
	}

	private static int minimumMissing(Hero hero, ArrayList<Talent> pool, int count, Item removed, Class<? extends Item> replacement) {
		if (pool.size() < count) return Integer.MAX_VALUE;
		int available = 0;
		for (Talent talent : pool) if (!missingClassItem(hero, talent, removed, replacement)) available++;
		return Math.max(0, count - available);
	}

	// 礁石不占普通槽。先保留锁定天赋和它的缺失额度，再抽其余槽位。
	private static class TierRoll {
		final ArrayList<Talent> previous;
		final ArrayList<Talent> common;
		final ArrayList<Talent> special;
		final Talent locked;
		final int commonCount, specialCount, lockedIndex;

		TierRoll(Hero hero, int tier) {
			previous = new ArrayList<>(hero.talents.get(tier).keySet());
			previous.remove(Talent.reefForTier(tier));
			lockedIndex = previous.indexOf(hero.jumbleLockedTalents[tier]);
			locked = lockedIndex < 0 ? null : previous.get(lockedIndex);
			boolean hasSubclass = hero.jumbleFirst != HeroSubClasses.NONE && hero.jumbleSecond != HeroSubClasses.NONE;
			common = commonPool(tier);
			// 旧档可能锁定了调阶前的进食天赋，不能在另一阶再抽到同一个。
			if (tier < 2) common.removeAll(hero.talents.get(1 - tier).keySet());
			if (tier == 2 && hero.powerOfImp) common.removeAll(hero.talents.get(3).keySet());
			special = tier >= 2 && hasSubclass ? specialPool(hero, tier) : new ArrayList<>();
			if (tier == 3) {
				int slots = Math.min(2, special.size());
				// 旧档锁定的专属槽可能已经在补足后的通用区域内，不能再抽一次同一天赋。
				if (lockedIndex >= 0 && lockedIndex < 4 - slots && special.contains(locked)) {
					slots = Math.min(slots, special.size() - 1);
				}
				specialCount = slots;
				commonCount = 4 - slots;
			} else {
				specialCount = tier == 2 && hasSubclass ? 3 : 0;
				commonCount = tier == 2 ? 2 : 4 + tier;
			}
			common.removeAll(special);
			common.remove(locked);
			special.remove(locked);
		}

		int budget(Hero hero, Item removed, Class<? extends Item> replacement) {
			return locked != null && missingClassItem(hero, locked, removed, replacement) ? 0 : 1;
		}

		int reserve(Hero hero, Item removed, Class<? extends Item> replacement) {
			return minimumMissing(hero, special, specialCount - (lockedIndex >= commonCount ? 1 : 0),
					removed, replacement);
		}

		boolean possible(Hero hero, Item removed, Class<? extends Item> replacement) {
			int openCommon = commonCount - (lockedIndex >= 0 && lockedIndex < commonCount ? 1 : 0);
			return minimumMissing(hero, common, openCommon, removed, replacement)
					<= budget(hero, removed, replacement) - reserve(hero, removed, replacement);
		}

		LinkedHashMap<Talent, Integer> roll(Hero hero, int tier) {
			LinkedHashMap<Talent, Integer> old = hero.talents.get(tier);
			if (!possible(hero, null, null)) return old;
			LinkedHashMap<Talent, Integer> next = new LinkedHashMap<>();
			int remaining = budget(hero, null, null);
			int reserved = reserve(hero, null, null);
			for (int index = 0; index < commonCount + specialCount; index++) {
				if (index == lockedIndex) {
					next.put(locked, old.get(locked));
					continue;
				}
				ArrayList<Talent> pool = index < commonCount ? common : special;
				int available = remaining - (index < commonCount ? reserved : 0);
				Talent talent;
				boolean missing;
				do {
					talent = pool.remove(Random.Int(pool.size()));
					missing = missingClassItem(hero, talent, null, null);
				} while (missing && available <= 0);
				if (missing) remaining--;
				int points = index < previous.size() ? old.get(previous.get(index)) : 0;
				next.put(talent, Math.min(points, talent.maxPoints()));
			}
			Talent reef = Talent.reefForTier(tier);
			next.put(reef, old.containsKey(reef) ? old.get(reef) : 0);
			return next;
		}
	}

	public static boolean canRollWithReplacement(Hero hero, Item removed, Class<? extends Item> replacement) {
		if (hero.jumbleFirst == HeroSubClasses.NONE || hero.jumbleSecond == HeroSubClasses.NONE) return true;
		ensureTiers(hero);
		for (int tier = 2; tier < 4; tier++) {
			if (!new TierRoll(hero, tier).possible(hero, removed, replacement)) return false;
		}
		return true;
	}

	public static void metamorph(Hero hero) {
		int tiers = hero.powerOfImp ? 4 : 3;
		ArrayList<LinkedHashMap<Talent, Integer>> previous = new ArrayList<>(hero.talents);
		ArrayList<LinkedHashMap<Talent, Integer>> rolls = new ArrayList<>();
		for (int tier = 0; tier < tiers; tier++) rolls.add(new TierRoll(hero, tier).roll(hero, tier));

		// 跨层资源同步只能看到整套新天赋，避免逐层发放再移除。
		for (int tier = 0; tier < tiers; tier++) hero.talents.set(tier, rolls.get(tier));
		boolean suppress = Talent.suppressGain;
		Talent.suppressGain = true;
		try {
			for (int tier = 0; tier < tiers; tier++) {
				LinkedHashMap<Talent, Integer> old = previous.get(tier);
				LinkedHashMap<Talent, Integer> next = rolls.get(tier);
				for (Talent talent : old.keySet()) {
					if (old.get(talent) > 0 && (!next.containsKey(talent) || next.get(talent) == 0)) talent.onLoss(hero);
				}
				for (Talent talent : next.keySet()) {
					if (next.get(talent) <= 0 || next.get(talent).equals(old.get(talent))) continue;
					if (!old.containsKey(talent) || old.get(talent) == 0) talent.onGain(hero);
					Talent.onTalentUpgraded(hero, talent);
				}
			}
		} finally {
			Talent.suppressGain = suppress;
		}
		TalentRequirement.sync(hero);
	}

	public static void store(Bundle bundle, Hero hero) {
		bundle.put("jumble_loadout", hero.jumbleLoadout == null ? "" : hero.jumbleLoadout.name());
		bundle.put("jumble_first", hero.jumbleFirst.name());
		bundle.put("jumble_second", hero.jumbleSecond.name());
		for (int tier = 0; tier < Talent.MAX_TALENT_TIERS; tier++) {
			ArrayList<String> names = new ArrayList<>();
			for (Talent talent : hero.talents.get(tier).keySet()) names.add(talent.name());
			bundle.put("jumble_tier_" + tier, names.toArray(new String[0]));
			Talent locked = hero.jumbleLockedTalents[tier];
			bundle.put("jumble_locked_" + tier, locked == null ? "" : locked.name());
		}
	}

	static boolean hasWardenPair(Bundle bundle) {
		HeroSubClass first = HeroSubClasses.fromSaveName(bundle.getString("jumble_first"));
		HeroSubClass second = HeroSubClasses.fromSaveName(bundle.getString("jumble_second"));
		return first != HeroSubClasses.NONE && second != HeroSubClasses.NONE && first != second
				&& (first == HeroSubClasses.WARDEN || second == HeroSubClasses.WARDEN);
	}

	public static boolean restore(Bundle bundle, Hero hero) {
		if (!bundle.contains("jumble_tier_0")) return false;
		hero.jumbleLoadout = HeroClasses.fromSaveName(bundle.getString("jumble_loadout"));
		hero.jumbleFirst = HeroSubClasses.fromSaveName(bundle.getString("jumble_first"));
		hero.jumbleSecond = HeroSubClasses.fromSaveName(bundle.getString("jumble_second"));
		ensureTiers(hero);
		for (int tier = 0; tier < Talent.MAX_TALENT_TIERS; tier++) {
			LinkedHashMap<Talent, Integer> talents = hero.talents.get(tier);
			talents.clear();
			for (String name : bundle.getStringArray("jumble_tier_" + tier)) {
				Talent talent = Talent.byName(name);
				if (tier == 3 && hero.powerOfImp && hero.talents.get(2).containsKey(talent)) continue;
				if (tier == 3 && talent == Talent.REVENGE_ROAR && !hero.hasSubClass(HeroSubClasses.BERSERKER)) continue;
				if (talent != null) talents.put(talent, 0);
			}
			String lockedName = bundle.getString("jumble_locked_" + tier);
			Talent locked = lockedName.isEmpty() ? null : Talent.byName(lockedName);
			hero.jumbleLockedTalents[tier] = talents.containsKey(locked) && !Talent.isReef(locked) ? locked : null;
			if (tier < 3 || hero.powerOfImp) ensureReef(hero, tier);
		}
		return true;
	}

	public static void migrate(Hero hero) {
		hero.jumbleLoadout = hero.heroClass;
		ArrayList<LinkedHashMap<Talent, Integer>> previous = new ArrayList<>(hero.talents);
		hero.heroClass = HeroClasses.JUMBLE;
		hero.skin = 0;
		hero.talents.clear();
		hero.metamorphedTalents.clear();
		initClass(hero);
		if (hero.subClass != HeroSubClasses.NONE) {
			hero.subClass = HeroSubClasses.JUMBLE;
			initSubclass(hero);
		}
		if (hero.powerOfImp) initImp(hero);
		else if (hero.armorAbility != null) Talent.initArmorTalents(hero);
		for (int tier = 0; tier < Math.min(previous.size(), hero.talents.size()); tier++) {
			if (tier == 3 && !hero.powerOfImp && hero.armorAbility != null) {
				hero.talents.set(tier, previous.get(tier));
				continue;
			}
			ArrayList<Integer> points = new ArrayList<>(previous.get(tier).values());
			int index = 0;
			for (Talent talent : hero.talents.get(tier).keySet()) {
				if (index < points.size()) hero.talents.get(tier).put(talent, Math.min(points.get(index), talent.maxPoints()));
				index++;
			}
		}
	}
}
