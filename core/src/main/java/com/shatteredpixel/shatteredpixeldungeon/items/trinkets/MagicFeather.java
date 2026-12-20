package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfElements;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class MagicFeather extends Trinket {

	{
		image = ItemSpriteSheet.MAGIC_FEATHER;
	}

	@Override
	protected int upgradeEnergyCost() {
		return 10 + 5 * level();
	}

	private static float bonus(int level) {
		return 0.075f * Math.max(0, level + 1);
	}

	public static float multiplier() {
		return 1f + bonus(trinketLevel(MagicFeather.class));
	}

	public static float damageMultiplier(DamageType type, Class<?> source) {
		// 来源名单中的伤害和状态已在元素之戒的抗性入口结算，按类型补算时不能再乘一次。
		if (type == DamageType.MAGICAL || type == DamageType.HOLY || type.isElemental()
				|| type == DamageType.WATER || type == DamageType.POISON || type == DamageType.OOZE
				|| type == DamageType.BURNING_STATUS || type == DamageType.CHILL) {
			if (!RingOfElements.resists(source)) return multiplier();
		}
		return 1f;
	}

	@Override
	public String statsDesc() {
		boolean known = isIdentified();
		return Messages.get(this, known ? "stats_desc" : "typical_stats_desc",
				Messages.decimalFormat("#.##", 100f * bonus(known ? buffedLvl() : 0)));
	}
}
