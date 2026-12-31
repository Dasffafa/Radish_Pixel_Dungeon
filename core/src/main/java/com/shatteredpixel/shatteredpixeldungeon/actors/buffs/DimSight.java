package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

public class DimSight extends FlavourBuff {
	public static final int RANGE = 3;
	public static final float DURATION = 10f;

	{
		// 供桌的代价固定，不受酊剂和祝福之戒的时长修正。
		type = buffType.NEUTRAL;
	}

	@Override public String icon() { return BuffIndicator.SHADOWS; }

	@Override
	public float iconFadePercent() {
		return Math.max(0, (DURATION - visualcooldown()) / DURATION);
	}

	@Override
	public void detach() {
		super.detach();
		if (target == Dungeon.hero && Dungeon.level != null) Dungeon.observe();
	}
}
