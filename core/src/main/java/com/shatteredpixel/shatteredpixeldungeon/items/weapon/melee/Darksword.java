package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class Darksword extends MeleeWeapon {

	private static final int WEAKNESS_TURNS = 3;

	{
		image = ItemSpriteSheet.DARKSWORD;
		hitSound = Assets.Sounds.HIT_SLASH;
		tier = 4;
	}

	@Override
	public int min(int lvl) {
		return 1 + lvl;
	}

	@Override
	public int max(int lvl) {
		return 3 * tier + lvl * (tier + 1);
	}

	private static int bonus(int lvl) {
		return Math.max(0, 12 + 3 * lvl);
	}

	@Override
	public String statsInfo() {
		return Messages.get(this, "stats_desc", bonus(levelKnown ? buffedLvl() : 0), WEAKNESS_TURNS);
	}

	private int stacks(Char attacker, Char defender) {
		boolean surprise = defender instanceof Mob && ((Mob) defender).surprisedBy(attacker);
		Class<?> first = null;
		for (Buff buff : defender.buffs()) {
			if (buff.type != Buff.buffType.NEGATIVE) continue;
			if (surprise || (first != null && first != buff.getClass())) return 2;
			first = buff.getClass();
		}
		return surprise || first != null ? 1 : 0;
	}

	@Override
	public int proc(Char attacker, Char defender, int damage) {
		int stacks = stacks(attacker, defender);
		if (stacks == 0 && defender.isActive()) {
			Buff.prolong(defender, Weakness.class, WEAKNESS_TURNS);
		}
		return super.proc(attacker, defender, damage + bonus(buffedLvl()) * stacks);
	}
}
