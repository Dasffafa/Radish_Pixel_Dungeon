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

package com.shatteredpixel.shatteredpixeldungeon.items.wands;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Berserk;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WandEmpower;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.LightKing;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.MagicFeather;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.RiverCrystal;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.noosa.audio.Sample;

//for wands that directly damage a target
//wands with AOE or circumstantial direct damage count here (e.g. fireblast, transfusion), but wands with indirect damage do not (e.g. corrosion)
public abstract class DamageWand extends Wand{

	public int min(){
		return min(buffedLvl());
	}

	public abstract int min(int lvl);

	public int max(){
		return max(buffedLvl());
	}

	public abstract int max(int lvl);

	// 骰子法师 4-2 鸡蛋篮子：最小伤害变为 1，最大伤害增加「最小值降低量 × 125% / 150% / 175% / 200%」
	private static float eggBasketFactor(){
		if (hero == null || !hero.hasSubClass(HeroSubClasses.DICE_MAGE)) return 0f;
		int points = hero.pointsInTalent(Talent.EGG_BASKET);
		return points > 0 ? 1f + 0.25f * points : 0f;
	}

	private int baseRollMin(int lvl){
		int min = min(lvl);
		return eggBasketFactor() > 0 && min > 1 ? 1 : min;
	}

	private int baseRollMax(int lvl){
		int min = min(lvl), max = max(lvl);
		float factor = eggBasketFactor();
		return factor > 0 && min > 1 ? max + Math.round((min - 1) * factor) : max;
	}

	public int rollMin(int lvl) {
		return (int)(baseRollMin(lvl) * MagicFeather.multiplier());
	}

	public int rollMax(int lvl) {
		return (int)(baseRollMax(lvl) * MagicFeather.multiplier());
	}

	public int damageRoll(){
		return damageRoll(buffedLvl());
	}

	@SuppressWarnings("DefaultLocale")
    public int damageRoll(int lvl){
		// 先按原范围掷点，塑形玻璃重掷和法杖强化结算后再统一放大。
		int low = baseRollMin(lvl), high = baseRollMax(lvl);
		int dmg = Char.combatRoll(low, high);

		if(hero.hasTalent(Talent.FANATICISM_MAGIC)){
			if (dmg > 0){
				Berserk berserk = Buff.affect(hero, Berserk.class);
				berserk.damage(dmg/2);
			}
		}

		RiverCrystal riverGlass = hero.belongings.getItem(RiverCrystal.class);
		if(riverGlass != null){
			dmg = Integer.MAX_VALUE;
			for (int i = 0; i < riverGlass.judgeTimes(); i++){
				dmg = Math.min(dmg, Char.combatRoll(low, high));
			}
		}


		LightKing lightKing = hero.belongings.getItem(LightKing.class);
		if (lightKing != null) {
			int lkLvl = lightKing.buffedLvl();
			float[] thresholds = {0.9f, 0.85f, 0.8f, 0.75f};
			float[] damageModifiers = {1.25f, 1.33f, 1.41f, 1.50f};

			float hpPercentage = (float) hero.HP / hero.HT;
			int originalDamage = dmg;

			if (hpPercentage >= thresholds[lkLvl]) {
				float modifiedDamage = dmg * damageModifiers[lkLvl];
				int bonusDamage = Math.round(modifiedDamage - dmg);
				if (bonusDamage < 1) {
					bonusDamage = 1;
				}
				dmg = dmg + bonusDamage;
			} else {
				dmg = Math.round(dmg / damageModifiers[lkLvl]);
			}
		}

		WandEmpower emp = hero.buff(WandEmpower.class);
		if (emp != null){
			dmg += emp.dmgBoost;
			emp.left--;
			if (emp.left <= 0) {
				emp.detach();
			}
			Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG, 0.75f, 1.2f);
		}
		return (int)(dmg * MagicFeather.multiplier());
	}

	@Override
	public String statsDesc() {
		if (levelKnown)
			return Messages.get(this, "stats_desc", rollMin(buffedLvl()), rollMax(buffedLvl()));
		else
			return Messages.get(this, "stats_desc", rollMin(0), rollMax(0));
	}

	@Override
	public String upgradeStat1(int level) {
		return rollMin(level) + "-" + rollMax(level);
	}
}
