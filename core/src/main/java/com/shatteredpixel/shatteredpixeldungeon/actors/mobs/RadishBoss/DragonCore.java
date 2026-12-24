package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.BossSprite;

public class DragonCore extends Mob {

	{
		spriteClass = BossSprite.Core.class;
		HP = HT = 100;
		defenseSkill = 0;
		EXP = 0;
		maxLvl = -2;
		state = PASSIVE;
		properties.add(Property.MINIBOSS);
		properties.add(Property.IMMOVABLE);
		properties.add(Property.STATIC);
	}

	@Override
	protected void onAdd() {
		super.onAdd();
		if (buff(Doom.class) == null) Buff.affect(this, Doom.class);
	}

	@Override
	public void beckon(int cell) {
	}
}
