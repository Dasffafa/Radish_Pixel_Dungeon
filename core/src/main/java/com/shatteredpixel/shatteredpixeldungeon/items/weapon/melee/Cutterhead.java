package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.PathFinder;

public class Cutterhead extends MeleeWeapon {

	{
		image = ItemSpriteSheet.CUTTERHEAD;
		hitSound = Assets.Sounds.HIT_SLASH;
		tier = 5;
	}

	@Override
	public int min(int lvl) {
		return Math.round(super.min(lvl) * 0.5f);
	}

	@Override
	public int max(int lvl) {
		return Math.round(4 * (tier + 1) + lvl * tier * 0.5f);
	}

	private boolean bleed(Char attacker, Char target, int strength) {
		if (!target.isActive() || target.isInvulnerable(getClass()) || target.isImmune(Bleeding.class)) return false;
		Bleeding wound = Buff.affect(target, Bleeding.class);
		if (target.buff(Bleeding.class) != wound) return false;
		wound.inflict(strength, getClass(), attacker);
		return true;
	}

	@Override
	public int proc(Char attacker, Char defender, int damage) {
		// 在本次攻击扣血前溅出，致命一击也能触发。只施加流血，不再发动攻击或结清旧伤。
		if (damage > 0 && bleed(attacker, defender, damage)) {
			int splash = Math.max(1, Math.round(damage / 4f));
			for (int step : PathFinder.NEIGHBOURS8) {
				Char other = Actor.findChar(defender.pos + step);
				if (other == null || other == attacker || other.alignment == Char.Alignment.NEUTRAL
						|| other.alignment == attacker.alignment) continue;
				bleed(attacker, other, splash);
			}
		}
		return super.proc(attacker, defender, damage);
	}
}
