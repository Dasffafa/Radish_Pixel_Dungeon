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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;

public class Resonance extends Armor.Glyph {

	private static final ItemSprite.Glowing RESONANCE = new ItemSprite.Glowing(0x66CCFF);

	@Override
	public int proc(Armor armor, Char attacker, Char defender, int damage) {
		return damage;
	}

	public static boolean isResonanceActive(Char wearer) {
		if (wearer == null) return false;
		Item weapon = Char.defendingWeapon(wearer);
		return weapon instanceof Weapon
				&& com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Resonance
						.isResonanceActive(wearer, (Weapon) weapon);
	}

	// 只按力量惩罚后的主甲格挡加成，不能倒扣其他来源的格挡。
	public static int bonus(Char wearer, int armorRoll) {
		if (armorRoll <= 0 || !isResonanceActive(wearer)) return 0;
		return Math.round(armorRoll * fraction(wearer, false));
	}

	private static float fraction(Char wearer, boolean preview) {
		return 0.5f * ModEffects.glyphPower(wearer, preview) * wearer.sealGlyphMultiplier(Resonance.class);
	}

	@Override
	public String desc() {
		Hero hero = Dungeon.hero;
		Armor armor = hero == null || hero.belongings == null ? null : hero.belongings.armor();
		BrokenSeal seal = armor == null ? null : armor.checkSeal();
		boolean worn = armor != null && armor.levelKnown
				&& (armor.glyph == this || seal != null && seal.getGlyph() == this);
		float amount = worn ? fraction(hero, true) : 0.5f;
		return amount == 0.5f ? super.desc()
				: Messages.get(this, "active_desc", Messages.decimalFormat("0.##", amount * 100f));
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return RESONANCE;
	}
}
