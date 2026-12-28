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

package com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.utils.Random;

public class Brimstone extends Armor.Glyph {

	private static ItemSprite.Glowing ORANGE = new ItemSprite.Glowing( 0xFF4400 );

	@Override
	public int proc(Armor armor, Char attacker, Char defender, int damage) {
		//no proc effect, see:
		// Hero.isImmune
		// GhostHero.isImmune
		// Shadowclone.isImmune
		// ArmoredStatue.isImmune
		// PrismaticImage.isImmune
		return damage;
	}

	public static void onIgnition(Char ch) {
		if (!(ch instanceof Hero) || !ch.isImmune(Burning.class)) return;
		Armor armor = ((Hero) ch).belongings.armor();
		if (armor == null || !armor.hasGlyph(Brimstone.class, ch)) return;

		// 每额外 50% 强度平均获得一点屏障，最多积累四次的平均值。
		float power = RingOfArcana.enchantPowerMultiplier(ch) * ch.sealGlyphMultiplier(Brimstone.class);
		float amount = 2f * (power - 1f);
		int cap = Math.round(amount * 4f);
		int gain = (int) amount;
		if (Random.Float() < amount % 1f) gain++;
		if (cap <= 0 || gain <= 0) return;

		Barrier barrier = Buff.affect(ch, Barrier.class);
		int missing = cap - barrier.shielding();
		if (missing > 0) barrier.incShield(Math.min(gain, missing));
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return ORANGE;
	}

}
