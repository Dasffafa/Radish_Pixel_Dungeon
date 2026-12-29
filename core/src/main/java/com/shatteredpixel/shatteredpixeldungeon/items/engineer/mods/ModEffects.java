/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2024 Evan Debenham
 *
 * Radish Pixel Dungeon
 * Copyright (C) 2026 TheCatist
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerLoot;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.events.AttackHitEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.AttackMissEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.CharFinalDamageEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.PreAttackEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.ArcaneResin;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.MetalPart;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 改装部件的效果实现。
 */
public class ModEffects {

	public static int reachBonus(Item item) {
		return ModState.has(item, ModType.LONG_HANDLE) ? 1 : 0;
	}

	public static void repairOnWait(Hero hero) {
		int rank = hero.pointsInTalent(Talent.INSTANT_REPAIR);
		if (rank == 0) return;
		int amount = 1 + rank;
		MetalPart part = hero.belongings.getItem(MetalPart.class);
		if (part == null) return;
		for (Item item : hero.belongings) {
			ModState state = ModState.of(item);
			if (state == null || !hero.belongings.contains(item)) continue;
			for (ModState.Entry e : state.entries()) {
				if (e.type.wears() && e.max - e.left >= amount && part.spendParts(hero, 1)) {
					e.left += amount;
					e.partsSpent++;
					return;
				}
			}
		}
	}

	public static float weaponPower(Char owner) {
		return weaponPower(owner, false);
	}

	public static float weaponPower(Char owner, boolean preview) {
		return owner == null ? 1f : weaponPower(owner, owner.attackingWeapon(), preview);
	}

	public static float weaponPower(Char owner, Item weapon, boolean preview) {
		if (owner == null) return 1f;
		return RingOfArcana.enchantPowerMultiplier(owner, preview)
				* (ModState.has(weapon, ModType.WEAPON_CONDUIT) ? 2f : 1f);
	}

	public static float glyphPower(Char owner) {
		return glyphPower(owner, false);
	}

	public static float glyphPower(Char owner, boolean preview) {
		return RingOfArcana.enchantPowerMultiplier(owner, preview) * (owner instanceof Hero
				&& ModState.has(((Hero) owner).belongings.armor(), ModType.ARMOR_CONDUIT) ? 2f : 1f);
	}

	public static float weaponDelay(Item weapon) {
		return (ModState.has(weapon, ModType.SPELL_MODULE) ? 1.5f : 1f)
				* (ModState.has(weapon, ModType.PNEUMATIC_MODULE) ? 0.625f : 1f);
	}

	public static float accuracy(Char owner, Item weapon) {
		float factor = ModState.has(weapon, ModType.PNEUMATIC_MODULE) ? 1.25f : 1f;
		if (ModState.of(weapon) != null && owner instanceof Hero && ((Hero) owner).hasTalent(Talent.ULTIMATE_DESIGN)) {
			factor *= 1.25f;
		}
		return factor;
	}

	private static float favoriteWork(Hero hero) {
		int rank = hero.pointsInTalent(Talent.FAVORITE_WORK);
		return rank >= 2 ? 1.25f : rank == 1 ? 1.1f : 1f;
	}

	public static float evasion(Char owner, Armor armor) {
		if (ModState.of(armor) == null) return 1f;
		return (ModState.has(armor, ModType.DEFLECTOR) ? 1.5f : 1f)
				* (owner instanceof Hero ? favoriteWork((Hero) owner) : 1f);
	}

	public static float speed(Char owner, Armor armor) {
		if (ModState.of(armor) == null) return 1f;
		float factor = ModState.has(armor, ModType.EXOSKELETON) ? 1.25f : 1f;
		if (owner instanceof Hero && ((Hero) owner).pointsInTalent(Talent.ULTIMATE_DESIGN) >= 2) factor *= 1.15f;
		return factor;
	}

	@SubscribeEvent(event = PreAttackEvent.class)
	public static void onPreAttack(PreAttackEvent event) {
		if (event.getAttacker() instanceof Hero && ModState.of(event.getAttacker().attackingWeapon()) != null) {
			event.multiplyDmgMulti(favoriteWork((Hero) event.getAttacker()));
		}
	}

	public static void addSpellDamage(AttackBundle bundle) {
		if (bundle.getEffectiveDamage() <= 0 || !(bundle.attacker instanceof Hero)
				|| !ModState.has(bundle.attackerWeapon, ModType.SPELL_MODULE)) return;
		bundle.addExtra(bundle.defender, new DamageInfo(Math.round(bundle.getEffectiveDamage() * 0.5f),
				DamageType.MAGICAL, bundle.attacker, bundle.attackerWeapon, ModType.SPELL_MODULE));
	}

	public static int zapCost(Hero hero, Wand wand, int charges) {
		if (ModState.of(wand) == null || hero.pointsInTalent(Talent.ULTIMATE_DESIGN) < 3) return charges;
		int cost = charges;
		for (int i = 0; i < charges; i++) {
			if (Random.Int(4) == 0) cost--;
		}
		return cost;
	}

	public static float zapTimeMultiplier(Wand wand, Char enemy, boolean doubleCast) {
		if (doubleCast) wear(wand, ModType.TWIN_FANG, enemy);
		float time = wear(wand, ModType.FINCH_THROAT, enemy) ? 0.5f : 1f;
		if (wear(wand, ModType.PRISM, enemy)) time *= 1.5f;
		return time;
	}

	public static float naturalCharge(Wand wand, float charge) {
		if (!ModState.has(wand, ModType.STATIC)) return charge;
		float boosted = charge * 2f;
		// 只统计自然充能跨过的整数点，忽略回充天赋、卷轴等外部来源。
		int before = (int) wand.partialCharge;
		int after = Math.min(wand.maxCharges - wand.curCharges, (int) (wand.partialCharge + boosted));
		for (int i = before; i < after; i++) wear(wand, ModType.STATIC, null);
		return boosted;
	}

	public static boolean throwFusionCore(Wand wand, Hero owner, int cell) {
		if (!ModState.has(wand, ModType.FUSION_CORE)) return false;
		Char enemy = Actor.findChar(cell);
		if (enemy == null || enemy.alignment != Char.Alignment.ENEMY) return false;
		int charges = Math.max(0, wand.curCharges);
		wand.curCharges = 0;
		wand.partialCharge = 0f;
		if (Dungeon.level.heroFOV[cell]) CellEmitter.center(cell).burst(BlastParticle.FACTORY, 30);
		for (int offset : PathFinder.NEIGHBOURS9) {
			Char ch = Actor.findChar(cell + offset);
			if (ch == null || !ch.isAlive()) continue;
			int damage = Random.NormalIntRange(5 + charges, 15 + charges * 5);
			ch.damage(new DamageInfo(damage, DamageType.PHYSICAL_NO_ARMOR, owner, wand, ModType.FUSION_CORE));
		}
		wear(wand, ModType.FUSION_CORE, enemy);
		if (ModState.has(wand, ModType.FUSION_CORE)) return false;
		ArrayList<Item> ingredients = new ArrayList<>();
		ingredients.add(wand);
		Item resin = new ArcaneResin.Recipe().sampleOutput(ingredients);
		if (resin.quantity() > 0) Dungeon.level.drop(resin, cell).sprite.drop();
		return true;
	}

	private static boolean wear(Item item, ModType type, Char enemy) {
		ModState.Entry entry = ModState.find(item, type);
		if (entry == null) return false;
		if (--entry.left > 0) return true;
		ModState.of(item).remove(entry);
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive()) return true;
		GLog.w(Messages.get(MetalPart.class, "worn_out", type.title()));
		int recycling = hero.pointsInTalent(Talent.PART_RECYCLING);
		if (recycling > 0 && Random.Int(3) < recycling) {
			EngineerLoot.give(hero, 2, entry.usedEnergy ? 1 : 0, hero.pos);
		}
		int fragments = hero.pointsInTalent(Talent.KINETIC_FRAGMENT);
		if (fragments > 0 && enemy != null && enemy != hero && enemy.isAlive()) {
			int damage = Random.IntRange(0, entry.partsSpent * (1 + fragments));
			enemy.damage(new DamageInfo(damage, DamageType.PHYSICAL_NO_ARMOR, hero, item, type));
		}
		return true;
	}

	public static void finishLauncherHit(MeleeWeapon launcher, Char target) {
		wear(launcher, ModType.WEAPON_CONDUIT, target);
	}

	@SubscribeEvent(event = AttackHitEvent.class)
	public static void onAttackHit(AttackHitEvent event) {
		Item weapon = event.getAttackerWeapon();
		Char target = event.getDefender();
		if (event.getAttacker() instanceof Hero && ModState.of(weapon) != null) {
			if (target.isAlive() && event.getEffectiveDamage() > 0 && ModState.has(weapon, ModType.SHARP_BLADE)
					&& Random.Int(4) == 0) {
				Buff.affect(target, Bleeding.class).set(event.getEffectiveDamage() * 0.25f);
				wear(weapon, ModType.SHARP_BLADE, target);
			}
			wear(weapon, ModType.LONG_HANDLE, target);
			wear(weapon, ModType.WEAPON_CONDUIT, target);
			wear(weapon, ModType.SPELL_MODULE, target);
			wear(weapon, ModType.PNEUMATIC_MODULE, target);
		}
		if (target instanceof Hero && event.getDefenderArmor() instanceof Armor
				&& ModState.of(event.getDefenderArmor()) != null) {
			Armor armor = (Armor) event.getDefenderArmor();
			Char attacker = event.getAttacker();
			wear(armor, ModType.REINFORCE, attacker);
			if (!(armor.glyph instanceof AntiMagic)) wear(armor, ModType.ARMOR_CONDUIT, attacker);
			wear(armor, ModType.EXOSKELETON, attacker);
			if (wear(armor, ModType.REACTIVE_ARMOR, attacker) && target.isAlive()) triggerArmor(target, armor);
		}
	}

	@SubscribeEvent(event = CharFinalDamageEvent.class)
	public static void onMagicDamage(CharFinalDamageEvent event) {
		if (!(event.getTarget() instanceof Hero)
				|| !(event.getType().isMagical() || AntiMagic.isMagicSource(event.getSource()))) return;
		Armor armor = ((Hero) event.getTarget()).belongings.armor();
		if (armor != null && armor.glyph instanceof AntiMagic) {
			wear(armor, ModType.ARMOR_CONDUIT, event.getAttacker());
		}
	}

	@SubscribeEvent(event = AttackMissEvent.class)
	public static void onAttackMiss(AttackMissEvent event) {
		if (event.getAttacker() instanceof Hero) {
			wear(event.getAttackerWeapon(), ModType.LONG_HANDLE, event.getDefender());
		}
		if (event.getDefender() instanceof Hero) {
			wear(event.getDefenderArmor(), ModType.DEFLECTOR, event.getAttacker());
		}
	}

	private static void triggerArmor(Char wearer, Armor armor) {
		int min = 2 * armor.tier;
		int max = min + 5 * Math.max(0, armor.buffedLvl());
		for (int offset : PathFinder.NEIGHBOURS8) {
			Char ch = Actor.findChar(wearer.pos + offset);
			if (ch == null || !ch.isAlive()) continue;
			ch.damage(new DamageInfo(Random.NormalIntRange(min, max), DamageType.PHYSICAL_NO_ARMOR,
					wearer, armor, ModType.REACTIVE_ARMOR));
			int next = ch.pos + offset;
			if (!ch.isAlive() || !Dungeon.level.insideMap(next)) continue;
			Ballistica line = new Ballistica(ch.pos, next, Ballistica.MAGIC_BOLT);
			WandOfBlastWave.throwChar(ch, line, 2, false, false, armor);
		}
	}
}
