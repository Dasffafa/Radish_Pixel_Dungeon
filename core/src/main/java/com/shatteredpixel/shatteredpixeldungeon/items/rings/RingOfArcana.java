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

package com.shatteredpixel.shatteredpixeldungeon.items.rings;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class RingOfArcana extends Ring {

	{
		icon = ItemSpriteSheet.Icons.RING_ARCANA;
	}

	public String statsInfo() {
		if (isIdentified()){
			String info = Messages.get(this, "stats",
					Messages.decimalFormat("#.##", 100f * (Math.pow(1.175f, soloBuffedBonus()) - 1f)));
			int combined = isEquipped(Dungeon.hero) ? knownBonus(Dungeon.hero) : soloBuffedBonus();
			if (soloBuffedBonus() != combined){
				info += "\n\n" + Messages.get(this, "combined_stats",
						Messages.decimalFormat("#.##", 100f * (Math.pow(1.175f, combined) - 1f)));
			}
			return info;
		} else {
			return Messages.get(this, "typical_stats", Messages.decimalFormat("#.##", 17.5f));
		}
	}

	public String upgradeStat1(int level){
		return Messages.decimalFormat("#.##", 100f * (Math.pow(1.175f, previewBonus(level)) - 1f)) + "%";
	}

	@Override
	protected RingBuff buff( ) {
		return new Arcana();
	}

	public static float enchantPowerMultiplier(Char target ){
		return enchantPowerMultiplier(target, false);
	}

	public static float enchantPowerMultiplier(Char target, boolean preview) {
		if (target == null) return 1f;
		int bonus = 0;
		if (!preview) {
			bonus = getBuffedBonus(target, Arcana.class);
		} else if (target.buff(MagicImmune.class) == null) {
			// 检视装备时不借用未鉴定戒指的真实等级。
			bonus = knownBonus(target);
		}
		float base = (float)Math.pow(1.175f, bonus);
		return base * com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.MagicWarrior.stormAssaultMultiplier(target);
	}

	private static int knownBonus(Char target) {
		int bonus = 0;
		for (Arcana buff : target.buffs(Arcana.class)) bonus += buff.knownBonus();
		return bonus;
	}

	public class Arcana extends RingBuff {
		private int knownBonus() {
			return RingOfArcana.this.isIdentified() ? buffedLvl() : 0;
		}
	}

}
