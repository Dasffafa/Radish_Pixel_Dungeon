package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

public class CoilShield extends Barrier {

	private float chargedUntil;

	private float remainingCharge() {
		return chargedUntil - (Statistics.duration + Actor.now());
	}

	public boolean charge() {
		if (incShieldAndShow(12) <= 0) return false;
		chargedUntil = Statistics.duration + Actor.now() + 3f;
		return true;
	}

	@Override
	public int absorbIncomingDamage(int damage) {
		int before = shielding();
		int left = super.absorbIncomingDamage(damage);
		if (before > 0 && shielding() == 0 && remainingCharge() > 0 && target == Dungeon.hero) {
			for (int step : PathFinder.NEIGHBOURS8) {
				Char enemy = Actor.findChar(target.pos + step);
				if (enemy != null && enemy.isActive() && enemy.alignment == Char.Alignment.ENEMY) {
					Ballistica path = new Ballistica(enemy.pos, enemy.pos + step, Ballistica.PROJECTILE);
					WandOfBlastWave.throwFixed(enemy, path, 1);
				}
			}
		}
		return left;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(remainingCharge() > 0 ? 0xFFBB50 : 0xB3B3B3);
	}

	@Override
	public String desc() {
		String text = Messages.get(this, "desc", shielding());
		float left = remainingCharge();
		return left <= 0 ? text : text + "\n\n" + Messages.get(this, "charged", dispTurns(left));
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("charged_until", chargedUntil);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		chargedUntil = bundle.getFloat("charged_until");
	}
}
