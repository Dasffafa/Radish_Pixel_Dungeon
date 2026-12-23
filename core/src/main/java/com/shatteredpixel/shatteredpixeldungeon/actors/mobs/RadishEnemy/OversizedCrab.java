package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.RegionalSprite;

public class OversizedCrab extends RegionalMob {
	{
		spriteClass = RegionalSprite.Crab.class;
		HP = HT = 60;
		minDamage = 3;
		maxDamage = 15;
		minArmor = 3;
		maxArmor = 8;
		delay = 2f;
		baseSpeed = 0.5f;
		defenseSkill = 4;
		accuracy = 16;
		EXP = 15;
		maxLvl = 15;
	}

	@Override
	protected boolean canAttack(Char enemy) {
		return super.canAttack(enemy)
				|| (Dungeon.level.distance(pos, enemy.pos) == 2
				&& new Ballistica(pos, enemy.pos, Ballistica.PROJECTILE).collisionPos == enemy.pos);
	}
}
