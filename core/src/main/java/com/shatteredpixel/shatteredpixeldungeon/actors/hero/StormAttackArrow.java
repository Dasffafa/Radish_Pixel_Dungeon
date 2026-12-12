package com.shatteredpixel.shatteredpixeldungeon.actors.hero;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.events.AttackEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.AttackHitEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Midas;

// 在主箭命中回调内结算，沿用原目标和灵能弓，不再次瞄准或推进回合。
public final class StormAttackArrow extends DamageInfo {

	private StormAttackArrow(AttackBundle main, int damage) {
		super(damage, DamageType.PHYSICAL_NO_ARMOR, main.attacker, main.attackerWeapon, main.attacker);
	}

	static boolean isFollowUp() {
		AttackBundle current = AttackBundle.active();
		return current != null && current.getPrimaryDamage() instanceof StormAttackArrow;
	}

	@SubscribeEvent(event = AttackHitEvent.class, priority = -500)
	public static void onHit(AttackHitEvent event) {
		if (!(event.getAttacker() instanceof Hero) || event.getDamage() instanceof StormAttackArrow
				|| !(event.getAttackerWeapon() instanceof SpiritBow.SpiritArrow)
				|| !((SpiritBow.SpiritArrow) event.getAttackerWeapon()).canTriggerStorm()) return;
		AttackBundle main = AttackBundle.active();
		if (main == null || main.getPrimaryDamage() != event.getDamage()) return;
		int points = ((Hero) main.attacker).pointsInTalent(Talent.STORM_ATTACK);
		if (points <= 0) return;

		int damage = points % 2 == 1 ? 1 : Math.round(main.getPrimaryDealt() * 0.25f);
		int count = points >= 3 ? 2 : 1;
		for (int i = 0; i < count && main.attacker.isAlive() && main.defender.isAlive(); i++) {
			new StormAttackArrow(main, damage).strike(main);
		}
	}

	private void strike(AttackBundle main) {
		Char target = main.defender;
		AttackEvent event = new AttackEvent(main.attacker, target, getDamage(),
				main.attackerWeapon, main.defenderWeapon, main.defenderArmor);
		EventManager.emit(event);
		if (event.isCancelled() || !target.isAlive()) return;

		AttackBundle arrow = new AttackBundle(main.attacker, target, this,
				main.attackerWeapon, main.defenderWeapon, main.defenderArmor, null);
		AttackBundle previous = AttackBundle.begin(arrow);
		try {
			int effective = arrow.foldPostProcessing();
			if (!target.isAlive()) return;
			int dealt = arrow.applyToTarget();
			Midas.flushPending(main.attacker, target, dealt);
			EventManager.emit(new AttackHitEvent(main.attacker, target, effective, this,
					main.attackerWeapon, main.defenderArmor, null));
			if (target.sprite != null && target.sprite.visible) Splash.at(target.pos, 0xCC99FFFF, 3);
		} finally {
			AttackBundle.end(previous);
		}
	}
}
