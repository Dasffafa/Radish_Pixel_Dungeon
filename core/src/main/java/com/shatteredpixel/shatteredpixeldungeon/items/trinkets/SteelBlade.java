package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class SteelBlade extends Trinket {

	{
		image = ItemSpriteSheet.STEEL_BLADE;
	}

	private static final int[] PERCENT = {31, 36, 42, 50};

	@Override
	protected int upgradeEnergyCost() {
		return 10 + 5 * level();
	}

	public static int matchupPercent() {
		int lvl = trinketLevel(SteelBlade.class);
		return lvl < 0 ? 25 : PERCENT[Math.min(lvl, 3)];
	}

	@Override
	public String statsDesc() {
		int lvl = isIdentified() ? Math.max(0, Math.min(buffedLvl(), 3)) : 0;
		return Messages.get(this, isIdentified() ? "stats_desc" : "typical_stats_desc", PERCENT[lvl]);
	}
}
