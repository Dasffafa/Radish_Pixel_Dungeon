package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.events.AttackHitEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.RegionalSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

public class Phoenix extends RegionalMob {
	{
		spriteClass = RegionalSprite.Phoenix.class;
		HP = HT = 80;
		minDamage = 6;
		maxDamage = 18;
		minArmor = 4;
		maxArmor = 10;
		baseSpeed = 1.5f;
		delay = 0.8f;
		defenseSkill = 24;
		accuracy = 24;
		EXP = 15;
		maxLvl = 20;
		flying = true;
		properties.add(Property.FIERY);
	}

	@SubscribeEvent(event = AttackHitEvent.class)
	public static void ignite(AttackHitEvent event) {
		if (!(event.getAttacker() instanceof Phoenix)) return;
		Char victim = event.getDefender();
		if (!victim.isActive()) return;
		boolean alreadyBurning = victim.buff(Burning.class) != null;
		Burning fire = Buff.affect(victim, Burning.class);
		fire.reigniteFrom(victim, event.getAttacker());
		if (alreadyBurning && victim.buff(Burning.class) == fire && !victim.isImmune(Burning.class)) {
			Buff.prolong(victim, Scorch.class, 12f);
			fire.flashBurn(event.getAttacker());
		}
	}

	public static class Scorch extends FlavourBuff {
		{
			type = buffType.NEGATIVE;
			announced = true;
		}

		@Override
		public String icon() {
			return BuffIndicator.FIRE;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(1f, 0.3f, 0.8f);
		}
	}
}
