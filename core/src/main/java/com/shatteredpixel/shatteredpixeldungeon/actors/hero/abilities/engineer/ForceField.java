/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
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
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PhysicalEmpower;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.damage.IncomingDamageModifier;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class ForceField extends ArmorAbility {

	@Override
	protected void activate(ClassArmor armor, Hero hero, Integer target) {

		hero.sprite.operate(hero.pos);
		Sample.INSTANCE.play(Assets.Sounds.CHARGEUP);

		Field field = hero.buff(Field.class);
		if (field != null && field.canDetach) {
			field.canDetach = false;
			field.timeToNow();
		}
		Buff.prolong(hero, Field.class, 15);
		armor.charge -= chargeUse(hero);
		hero.spendAndNext(Actor.TICK);
		Item.updateQuickslot();

	}

	@Override
	public String icon(){
		return HeroIcon.FORCE_FIELD;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.MECHANICAL_REFINEMENT, Talent.MOMENTUM_TRANSFORM, Talent.ACTIVE_DEFENSE, Talent.HEROIC_ENERGY};
	}

	public static class Field extends FlavourBuff implements IncomingDamageModifier {

		{
			announced = false;
			type = buffType.POSITIVE;
		}

		private boolean canDetach = false;

		private int min(){
			return 5 + 5 * Dungeon.hero.pointsInTalent(Talent.MECHANICAL_REFINEMENT);
		}

		private int max(){
			return 15 + 5 * Dungeon.hero.pointsInTalent(Talent.MECHANICAL_REFINEMENT);
		}

		@Override
		public boolean act() {
			canDetach = true;
			diactivate();
			return true;
		}

		@Override
		public void fx(boolean on) {
			if (on) {
				target.sprite.add(CharSprite.State.SHIELDED);
			} else if (target.buff(Barrier.class) == null) {
				target.sprite.remove(CharSprite.State.SHIELDED);
			}
		}

		@Override
		public String icon() {
			return BuffIndicator.ARMOR;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(0x3287CA);
		}

		@Override
		public String desc() {
			if (!canDetach) return Messages.get(this, "desc", min(), max(), dispTurns());
			return Messages.get(this, "desc_detach", min(), max());
		}

		//flavour buffs can all just rely on cooldown()
		protected String dispTurns() {
			if (!canDetach) return dispTurns(visualcooldown());
			return "";
		}

		@Override
		public String iconTextDisplay() {
			if (!canDetach) return Integer.toString((int)visualcooldown());
			return "";
		}

		private void discharge(Hero hero) {
			for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
				if (mob.alignment != Char.Alignment.ENEMY || !mob.isAlive()
						|| Dungeon.level.distance(hero.pos, mob.pos) > 2) continue;
				if (new Ballistica(hero.pos, mob.pos, Ballistica.PROJECTILE).collisionPos != mob.pos
						&& new Ballistica(mob.pos, hero.pos, Ballistica.PROJECTILE).collisionPos != hero.pos) continue;
				Buff.prolong(mob, Blindness.class, 5f);
				Buff.prolong(mob, Vertigo.class, 5f);
				if (hero.hasTalent(Talent.ACTIVE_DEFENSE)) {
					Ballistica ray = new Ballistica(hero.pos, mob.pos, Ballistica.STOP_TARGET);
					if (ray.dist + 1 < ray.path.size()) {
						Ballistica line = new Ballistica(mob.pos, ray.path.get(ray.dist + 1), Ballistica.MAGIC_BOLT);
						WandOfBlastWave.throwChar(mob, line, 1 + hero.pointsInTalent(Talent.ACTIVE_DEFENSE), true, false, hero);
					}
				}
			}
			WandOfBlastWave.BlastWave.blast(hero.pos, 2);
			Sample.INSTANCE.play(Assets.Sounds.MISS);
			if (hero.hasTalent(Talent.REPAIR_ABILITY)) {
				hero.heal(3 * hero.pointsInTalent(Talent.REPAIR_ABILITY));
				Buff.detach(hero, Bleeding.class);
			}
			detach();
		}

		@Override
		public int onAllCalculationFinished(int damage, DamageInfo info) {
			if (!(target instanceof Hero) || damage <= 0 || info.getAttacker() == target) return damage;
			if (info.getType() != DamageType.PHYSICAL && info.getType() != DamageType.PHYSICAL_NO_ARMOR) return damage;
			Hero hero = (Hero) target;
			int absorbed = Math.min(damage, Random.IntRange(min(), max()));
			int bonus = Math.round(absorbed * hero.pointsInTalent(Talent.MOMENTUM_TRANSFORM) / 5f);
			if (bonus > 0) Buff.affect(hero, PhysicalEmpower.class).set(bonus, 1);
			if (canDetach) discharge(hero);
			return damage - absorbed;
		}

		private static final String CAN_DETACH = "can_detach";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(CAN_DETACH, canDetach);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			canDetach   = bundle.getBoolean(CAN_DETACH);
		}
	}
}