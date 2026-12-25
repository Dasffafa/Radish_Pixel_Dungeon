package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.RegionalSprite;

public class Wyvern extends RegionalMob {
	{
		spriteClass = RegionalSprite.Wyvern.class;
		HP = HT = 55;
		minDamage = 5;
		maxDamage = 20;
		minArmor = 5;
		maxArmor = 10;
		baseSpeed = 1.5f;
		defenseSkill = 15;
		accuracy = 22;
		flying = true;
		EXP = 10;
		maxLvl = 18;
	}

	@Override
	public int defenseSkill(Char attacker) {
		return state == SLEEPING ? 0 : super.defenseSkill(attacker);
	}

	@Override
	public boolean surprisedBy(Char attacker, boolean attacking) {
		return false;
	}
}
