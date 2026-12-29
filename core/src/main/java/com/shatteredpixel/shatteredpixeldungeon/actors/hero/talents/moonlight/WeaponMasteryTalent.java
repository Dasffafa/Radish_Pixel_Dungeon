package com.shatteredpixel.shatteredpixeldungeon.actors.hero.talents.moonlight;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.events.HeroActEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class WeaponMasteryTalent {

	public static class MasteryTracker extends Buff {
		{
			type = buffType.POSITIVE;
			revivePersists = true;
		}

		private static final int MAX_STACKS = 5;
		public int turnCount;
		private KindOfWeapon trackedWeapon;

		private KindOfWeapon mainHand() {
			if (!(target instanceof Hero)) return null;
			Hero hero = (Hero) target;
			return hero.hasTalent(Talent.WEAPON_MASTERY) && hero.belongings != null
					? hero.belongings.equippedWeapon() : null;
		}

		private boolean sameType(KindOfWeapon weapon) {
			return weapon != null && trackedWeapon != null && weapon.getClass() == trackedWeapon.getClass();
		}

		private void syncWeapon(boolean tick) {
			KindOfWeapon weapon = mainHand();
			if (weapon != null) {
				// 空手只暂停。旧档若从未记录武器，空手积累的回合不能转给第一把武器。
				if (!sameType(weapon)) reset();
				setTrackedWeapon(weapon);
				if (tick) turnCount++;
			}
			if (target != null && target.sprite instanceof HeroSprite) {
				((HeroSprite) target.sprite).refreshWeaponMastery(stacksFor(weapon) == MAX_STACKS);
			}
		}

		@Override
		public String icon() { return BuffIndicator.WEAPON; }

		@Override
		public void tintIcon(Image icon) {
			float brightness = getStacks() / (float) MAX_STACKS;
			icon.hardlight(1f, 0.5f + brightness * 0.5f, brightness);
		}

		@Override
		public String desc() {
			if (target == null) return Messages.get(this, "journal_desc");
			KindOfWeapon weapon = mainHand();
			if (weapon == null) return Messages.get(this, "desc_no_weapon");
			int stacks = stacksFor(weapon);
			if (stacks >= MAX_STACKS) return Messages.get(this, "desc_max", stacks);
			int threshold = getThreshold();
			int turnsToNext = (stacks + 1) * threshold - (sameType(weapon) ? turnCount : 0);
			return Messages.get(this, "desc", stacks, turnsToNext, threshold);
		}

		private int getThreshold() {
			return ((Hero) target).pointsInTalent(Talent.WEAPON_MASTERY) == 1 ? 125 : 100;
		}

		private int stacksFor(KindOfWeapon weapon) {
			return sameType(weapon) ? Math.min(turnCount / getThreshold(), MAX_STACKS) : 0;
		}

		public int getStacks() {
			return stacksFor(mainHand());
		}

		public boolean isFull() {
			return getStacks() == MAX_STACKS;
		}

		public int getBonusDamage() {
			int stacks = getStacks();
			return stacks > 0 ? Random.Int(stacks + 1) : 0;
		}

		@Override
		public void modifyPreFinalOutgoingAttackDamage(Char attacker, Char defender, DamageInfo info) {
			if (attacker != target) return;
			KindOfWeapon weapon = mainHand();
			if (!(weapon instanceof MeleeWeapon) || info.getSourceItem() != weapon) return;

			int bonus = getBonusDamage();
			if (bonus > 0) info.addPreFinalAddModifier(bonus, "weapon mastery", this);
		}

		public void reset() { turnCount = 0; }

		public void setTrackedWeapon(KindOfWeapon weapon) {
			trackedWeapon = weapon;
		}

		public KindOfWeapon getTrackedWeapon() {
			return trackedWeapon;
		}

		@Override
		public boolean act() {
			syncWeapon(true);
			spend(TICK);
			return true;
		}

		private static final String TURN_COUNT = "turn_count";
		private static final String TRACKED_WEAPON = "tracked_weapon";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(TURN_COUNT, turnCount);
			bundle.put(TRACKED_WEAPON, trackedWeapon);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			turnCount = bundle.getInt(TURN_COUNT);
			trackedWeapon = (KindOfWeapon) bundle.get(TRACKED_WEAPON);
		}
	}

	// 不耗时的主副手互换也要立即换算，不能等到下一次英雄行动。
	public static void onMainHandChanged(Hero hero) {
		MasteryTracker tracker = hero.buff(MasteryTracker.class);
		if (tracker != null) tracker.syncWeapon(false);
	}

	@SubscribeEvent(event = HeroActEvent.class, priority = 0)
	public static void onHeroAct(HeroActEvent event) {
		Hero hero = event.getHero();
		if (hero.hasTalent(Talent.WEAPON_MASTERY)) {
			Buff.affect(hero, MasteryTracker.class).syncWeapon(false);
		}
	}
}
