package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.noosa.Image;

public class RavenousHydra extends MeleeWeapon {

	{
		image = ItemSpriteSheet.RAVENOUS_HYDRA;
		hitSound = Assets.Sounds.HIT_SLASH;
		tier = 5;
	}

	@Override
	public int min(int lvl) {
		return 4 + lvl;
	}

	@Override
	public int max(int lvl) {
		return 40 + 6 * lvl;
	}

	@Override
	public int STRReq(int lvl) {
		return STRReq(tier + 1, lvl);
	}

	@Override
	public int proc(Char attacker, Char defender, int damage) {
		if (attacker.isAlive() && ShieldBuff.canGainShield(attacker)) convertShield(attacker);
		return super.proc(attacker, defender, damage);
	}

	private static int shieldGain(int level) {
		return Math.max(0, 4 + level);
	}

	@Override
	public String statsInfo() {
		return Messages.get(this, "stats_desc", shieldGain(levelKnown ? buffedLvl() : 0));
	}

	private void convertShield(Char attacker) {
		int gain = shieldGain(buffedLvl());
		if (gain > 0) Buff.affect(attacker, Barrier.class);
		Barrier barrier = attacker.buff(Barrier.class);
		if (gain > 0 && barrier != null) barrier.incShieldAndShow(gain);

		int amount = Math.round(attacker.shielding() / 5f);
		if (amount <= 0) return;
		Recovery recovery = Buff.affect(attacker, Recovery.class);
		if (attacker.buff(Recovery.class) != recovery) return;

		// 按总量取整一次，优先使用奥术护盾，再按获得顺序扣其他护盾。
		int left = barrier == null ? amount : barrier.absorbDamage(amount);
		if (left > 0) {
			for (Buff buff : attacker.buffs()) {
				if (buff instanceof ShieldBuff && buff != barrier) {
					left = ((ShieldBuff) buff).absorbDamage(left);
					if (left == 0) break;
				}
			}
		}
		recovery.add(amount - left);
	}

	public static class Recovery extends Healing {
		private void add(int amount) {
			addHeal(amount, 0, 1);
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(0.45f, 1f, 0.55f);
		}

		@Override
		public void fx(boolean on) {
			// 普通治疗可能同时生效，保留它独立控制的粒子，缓回只显示状态和实际治疗量。
		}
	}
}
