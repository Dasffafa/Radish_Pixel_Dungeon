/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2024 Evan Debenham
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

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class PhysicalEmpower extends Buff {

	{
		type = buffType.POSITIVE;
	}

	@Override
	public String icon() {
		return BuffIndicator.UPGRADE;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(1, 0.5f, 0);
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, 1f - left / (float) Math.max(1, initialHits));
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(left);
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", dmgBoost, left);
	}

	public int dmgBoost;
	public int left;
	private int initialHits;

	public void applyToHit(DamageInfo info) {
		if (left <= 0 || !info.isPhysical()) return;
		info.addPreFinalAddModifier(dmgBoost, "physical empower", this);
		if (--left == 0) detach();
	}

	public void set(int dmg, int hits){
		if (dmg*hits > dmgBoost*left) {
			dmgBoost = dmg;
			initialHits = left = hits;
		}
	}

	private static final String BOOST = "boost";
	private static final String LEFT = "left";
	private static final String INITIAL_HITS = "initial_hits";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put( BOOST, dmgBoost );
		bundle.put( LEFT, left );
		bundle.put(INITIAL_HITS, initialHits);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		dmgBoost = bundle.getInt( BOOST );
		left = bundle.getInt( LEFT );
		initialHits = Math.max(left, bundle.getInt(INITIAL_HITS));
	}

}
