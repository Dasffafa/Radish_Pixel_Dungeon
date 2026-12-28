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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfBenediction;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EndGuard;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Bundle;

public abstract class ShieldBuff extends Buff {
	
	private int shielding;
	
	@Override
	public boolean attachTo(Char target) {
		if (super.attachTo(target)) {
			target.needsShieldUpdate = true;
			return true;
		} else {
			return false;
		}
	}
	
	@Override
	public void detach() {
		target.needsShieldUpdate = true;
		super.detach();
	}
	
	public int shielding(){
		return shielding;
	}

	public static boolean canGainShield(Char target) {
		return target != null && target.buff(BarkskinToyBuff.class) == null;
	}
	
	// 只在原本就有飘字的来源调用。以本层护盾实际增加的值为准，覆盖时扣除已有量。
	public void setShieldAndShow(int shield) {
		int before = shielding();
		setShield(shield);
		showGain(before);
	}

	public int incShieldAndShow(int amount) {
		int before = shielding();
		incShield(amount);
		return showGain(before);
	}

	private int showGain(int before) {
		int gain = shielding() - before;
		if (gain > 0 && target != null && target.sprite != null) {
			target.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(gain), FloatingText.SHIELDING);
		}
		return gain;
	}

	public void setShield( int shield ) {
		if (!canGainShield(target)) return;

		if (target == Dungeon.hero){
			Buff ben=Dungeon.hero.buff(RingOfBenediction.Benediction.class);
			if (ben!=null){
				shield *= RingOfBenediction.periodMultiplier(target);
			}
			if (Dungeon.hero.belongings.weapon() instanceof EndGuard) {
				EndGuard w2 = (EndGuard) Dungeon.hero.belongings.weapon;
				if (w2 != null) {
					shield += (int) ( shield * ( 0.2f * ( w2.level() +1 ) ) );
				}
			}
		}

		if (this.shielding <= shield) this.shielding = shield;
		if (target != null) target.needsShieldUpdate = true;
	}
	
	public void incShield(){
		incShield(1);
	}

	public void incShield( int amt ){
		if (amt > 0 && !canGainShield(target)) return;
		if (target == Dungeon.hero){
			Buff ben=Dungeon.hero.buff(RingOfBenediction.Benediction.class);
			if (ben!=null){
				amt=Math.round(amt*RingOfBenediction.periodMultiplier(target));
			}
		}
		shielding += amt;
		if (target != null) target.needsShieldUpdate = true;
	}
	
	public void decShield(){
		decShield(1);
	}

	public void decShield( int amt ){
		shielding -= amt;
		if (target != null) target.needsShieldUpdate = true;
	}
	
	// 只有受伤管线经过这里。护盾衰减和主动消耗仍直接调用 absorbDamage。
	public int absorbIncomingDamage(int damage) {
		return absorbDamage(damage);
	}

	//returns the amount of damage leftover
	public int absorbDamage( int dmg ){
		if (shielding >= dmg){
			shielding -= dmg;
			dmg = 0;
		} else {
			dmg -= shielding;
			shielding = 0;
		}
		if (shielding == 0){
			detach();
		}
		if (target != null) target.needsShieldUpdate = true;
		return dmg;
	}
	
	private static final String SHIELDING = "shielding";
	
	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( SHIELDING, shielding);
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		shielding = bundle.getInt( SHIELDING );
	}
	
}
