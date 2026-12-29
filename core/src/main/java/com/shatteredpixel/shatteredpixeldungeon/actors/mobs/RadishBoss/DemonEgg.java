package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Succubus;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa;
import com.shatteredpixel.shatteredpixeldungeon.effects.TrollGodEffects;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.TrollGodSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/** 恶魔卵只占一格。孵化属于替换单位，不发经验或击杀奖励。 */
public class DemonEgg extends Mob {

	private int turns = 2;

	{
		spriteClass = TrollGodSprite.Egg.class;
		HP = HT = 35;
		defenseSkill = EXP = 0;
		maxLvl = -2;
		state = PASSIVE;
		properties.add(Property.BOSS_MINION);
		properties.add(Property.DEMONIC);
		properties.add(Property.IMMOVABLE);
		properties.add(Property.STATIC);
	}

	@Override
	protected boolean act() {
		spend(TICK);
		if (paralysed > 0 || --turns > 0) return true;
		if (!(Dungeon.level instanceof TrollGodLevel) || !Dungeon.level.locked) {
			banish();
			return true;
		}

		Mob demon;
		switch (Random.Int(4)) {
			case 0: demon = new YogDzewa.YogRipper(); break;
			case 1: demon = new YogDzewa.YogEye(); break;
			case 2: demon = new Seductress(); break;
			default: demon = new YogDzewa.YogScorpio(); break;
		}
		int cell = pos;
		banish();
		if (Actor.findChar(cell) == null && Dungeon.level.passable[cell]) {
			demon.pos = cell;
			demon.state = demon.HUNTING;
			GameScene.add(demon, 1);
			TrollGodEffects.hatch(cell);
		}
		return true;
	}

	public static class Seductress extends Succubus {
		{
			maxLvl = -2;
			properties.add(Property.BOSS_MINION);
		}
	}

	public static boolean hatchling(Mob m) {
		return m instanceof YogDzewa.YogRipper || m instanceof YogDzewa.YogEye
				|| m instanceof Seductress || m instanceof YogDzewa.YogScorpio;
	}

	@Override
	public void storeInBundle(Bundle b) {
		super.storeInBundle(b);
		b.put("hatch_in", turns);
	}

	@Override
	public void restoreFromBundle(Bundle b) {
		super.restoreFromBundle(b);
		if (b.contains("hatch_in")) turns = b.getInt("hatch_in");
	}
}
