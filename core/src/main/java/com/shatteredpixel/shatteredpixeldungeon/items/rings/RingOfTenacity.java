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

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.IncomingDamageModifier;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CircleSword;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class RingOfTenacity extends Ring {

	{
		icon = ItemSpriteSheet.Icons.RING_TENACITY;
	}

	@Override
	public String statsInfo() {
		if (!isIdentified()) {
			if (wieldingCircleSword()) return Messages.get(this, "typical_stats_sword", attackText(1));
			return Messages.get(this, "typical_stats", 5, 10);
		}
		int bonus = soloBuffedBonus();
		String info = statsFor(bonus, false);
		if (isEquipped(Dungeon.hero) && bonus != combinedBuffedBonus(Dungeon.hero)) {
			info += "\n\n" + statsFor(combinedBuffedBonus(Dungeon.hero), true);
		}
		return info;
	}

	private String statsFor(int bonus, boolean combined) {
		String key = combined ? "combined_stats" : "stats";
		if (wieldingCircleSword()) return Messages.get(this, key + "_sword", attackText(bonus));
		return Messages.get(this, key, attackText(bonus), reductionText(bonus));
	}

	private String attackText(int bonus) {
		if (wieldingCircleSword()) bonus = 2 * bonus + 1;
		return Messages.decimalFormat("#.##", 100 * (Math.pow(1.05, bonus) - 1));
	}

	private String reductionText(int bonus) {
		if (wieldingCircleSword()) return "0";
		return Messages.decimalFormat("#.##", 100f * (1f - damageMultiplier(bonus)));
	}

	private boolean wieldingCircleSword(){
		return Dungeon.hero != null && Dungeon.hero.belongings.weapon() instanceof CircleSword;
	}

	private static boolean wieldingCircleSword( Char t ){
		return t != null && t.attackingWeapon() instanceof CircleSword;
	}

	@Override
	protected RingBuff buff( ) {
		return new Tenacity();
	}

	@Override
	public String upgradeStat1(int level) {
		return reductionText(previewBonus(level)) + "%";
	}

	@Override
	public String upgradeStat2(int level) {
		return attackText(previewBonus(level)) + "%";
	}

	public static boolean blocksRandomCrits(Char target) {
		return target.buff(Tenacity.class) != null && target.buff(MagicImmune.class) == null;
	}

	public static float damageMultiplier( Char t ){
		if (wieldingCircleSword(t)) return 1f;
		return damageMultiplier(getBuffedBonus( t, Tenacity.class));
	}

	private static float damageMultiplier( int gbb ){
		if (gbb>0)
			return Math.max(0.01f,(float)Math.pow(0.944,gbb-1)-0.1f);
		else
			return (float)(Math.pow(0.944,gbb));
	}
	public static float attackMultiplier( Char t ){
		if (t.buff(MagicImmune.class) != null) return 1f;
		int gbb=getBuffedBonus( t, Tenacity.class);
		if (wieldingCircleSword(t)) {
			gbb = 2*gbb + 1;
		}
		return (float)Math.pow(1.05,gbb);
	}

	public class Tenacity extends RingBuff implements IncomingDamageModifier {

		// attackMultiplier / damageMultiplier 取的已经是两枚戒指合计的效果等级，
		// 而同时戴两枚时身上有两个 Tenacity，各算一遍就成了平方。只让第一个生效。
		private boolean firstOnTarget() {
			return target != null && target.buff(Tenacity.class) == this;
		}

		@Override
		public void modifyOutgoingAttackDamage(Char attacker, Char defender, DamageInfo info) {
			if (!firstOnTarget()) return;
			info.addDirectMultModifier(attackMultiplier(attacker), "tenacity", this);
		}

		@Override
		public float finalMultiply(int dmg, DamageInfo info) {
			if (!firstOnTarget()) return 1f;
			return RingOfTenacity.damageMultiplier(target);
		}
	}
}
