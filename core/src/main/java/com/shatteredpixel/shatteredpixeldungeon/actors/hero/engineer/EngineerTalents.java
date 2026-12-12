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

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WellFed;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamagePipeline;
import com.shatteredpixel.shatteredpixeldungeon.damage.IncomingDamageModifier;
import com.shatteredpixel.shatteredpixeldungeon.events.AttackHitEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.CharFinalDamageEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.PreAttackEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.ReadScrollEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.PulseWand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * 不属于其它子系统的工程师天赋：进食、卷轴、协同行动、黑魔法学 +4。
 */
public class EngineerTalents {

	public static class Coordinated extends Buff implements IncomingDamageModifier {
		@Override
		public float rawMultiply(int damage, DamageInfo info) {
			return info.getAttacker() == Dungeon.hero && Dungeon.hero != null
					? 1f + 0.1f * Dungeon.hero.pointsInTalent(Talent.COORDINATED_ACTION) : 1f;
		}
	}

	public static void markCoordinated(Char enemy) {
		if (enemy != null && enemy.isAlive() && enemy.alignment == Char.Alignment.ENEMY) {
			Buff.affect(enemy, Coordinated.class);
		}
	}

	@SubscribeEvent(event = AttackHitEvent.class)
	public static void onHit(AttackHitEvent event) {
		interruptMeal(event.getDefender());
		if (!(event.getAttacker() instanceof Hero) || !event.getDefender().isAlive()) return;
		Hero hero = (Hero) event.getAttacker();
		int rank = hero.pointsInTalent(Talent.ATTACHED_PULSE);
		if (rank == 0) return;
		PulseWand kit = hero.belongings.getItem(PulseWand.class);
		if (kit != null && kit.curCharges >= kit.maxCharges && Random.Float() < rank * 0.05f) {
			EngineerRules.applyPulse(hero, event.getDefender(), kit.level());
		}
	}

	public static class Meal extends Buff {
		{
			actPriority = HERO_PRIO + 1;
		}

		private float energy;
		private boolean pie;
		private boolean interruptible;

		private void begin(float energy, boolean pie, float time, int rank) {
			this.energy = energy;
			this.pie = pie;
			interruptible = rank == 1;
			spend(time);
		}

		@Override
		public boolean act() {
			if (target instanceof Hero && target.isAlive()) finishMeal((Hero) target, energy, pie);
			detach();
			return true;
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("energy", energy);
			bundle.put("pie", pie);
			bundle.put("interruptible", interruptible);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			energy = bundle.getFloat("energy");
			pie = bundle.getBoolean("pie");
			interruptible = bundle.getBoolean("interruptible");
		}
	}

	public static void eat(Hero hero, float energy, boolean pie, float time) {
		int planning = hero.pointsInTalent(Talent.RATION_PLANNING);
		if (planning > 0) energy *= planning == 1 ? 1.15f : 1.25f;
		int rank = hero.pointsInTalent(Talent.TOILSOME_MEAL);
		if (rank > 0 && time > 0) Buff.append(hero, Meal.class).begin(energy, pie, time, rank);
		else finishMeal(hero, energy, pie);
	}

	private static void finishMeal(Hero hero, float energy, boolean pie) {
		Hunger hunger = Buff.affect(hero, Hunger.class);
		int overflow = pie && hero.hasTalent(Talent.RATION_PLANNING)
				? Math.round(energy - hunger.hunger()) : 0;
		hunger.satisfy(energy);
		if (pie) Buff.affect(hero, WellFed.class).reset(overflow);
	}

	private static void interruptMeal(Char actor) {
		if (!(actor instanceof Hero) || actor.buff(Meal.class) == null) return;
		boolean interrupted = false;
		for (Meal meal : actor.buffs(Meal.class)) {
			if (meal.interruptible) {
				meal.detach();
				interrupted = true;
			}
		}
		if (interrupted) GLog.w(Messages.get(Meal.class, "interrupted"));
	}

	@SubscribeEvent(event = PreAttackEvent.class)
	public static void onAttack(PreAttackEvent event) {
		if (event.getAttacker() instanceof Hero && !(event.getAttacker().attackingWeapon() instanceof MissileWeapon)) {
			interruptMeal(event.getAttacker());
		}
	}

	@SubscribeEvent(event = CharFinalDamageEvent.class)
	public static void onDamage(CharFinalDamageEvent event) {
		Char attacker = event.getAttacker();
		DamageInfo info = DamagePipeline.activeInfo();
		if (attacker == null && info != null) attacker = info.getAttacker();
		if (attacker != null && attacker != event.getTarget() && event.getDamage() > 0) {
			interruptMeal(event.getTarget());
		}
	}

	public static class Dismantled extends Buff { }
	public static class Vigilance extends Buff { }

	@SubscribeEvent(event = ReadScrollEvent.class)
	public static void onRead(ReadScrollEvent event) {
		Hero hero = event.getUser();
		int rank = hero.pointsInTalent(Talent.SCROLL_VIGILANCE);
		if (rank == 0) return;
		for (int i = 0; i < Dungeon.level.length(); i++) {
			if (hero.fieldOfView[i] && Dungeon.level.map[i] == Terrain.SECRET_TRAP) {
				Dungeon.level.discover(i);
				GameScene.updateMap(i);
			}
		}
		if (rank >= 2) Buff.affect(hero, Vigilance.class);
	}
}
