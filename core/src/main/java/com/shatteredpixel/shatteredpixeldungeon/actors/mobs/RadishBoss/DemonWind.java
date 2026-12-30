package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.TrollGodSprite;
import com.watabou.utils.Bundle;

/** 妖风带着起点、方向和进度往返。逐格计时，穿行时不抢占其他角色的格子。 */
public class DemonWind extends Mob {

	private int start, step, index;
	private boolean vulnerable;
	private boolean passing;

	@Override
	public boolean occupiesCell() {
		return !passing;
	}

	{
		spriteClass = TrollGodSprite.Wind.class;
		HP = HT = 1;
		maxLvl = -2;
		EXP = defenseSkill = 0;
		baseSpeed = 3f;
		state = PASSIVE;
		flying = true;
		properties.add(Property.BOSS_MINION);
		properties.add(Property.INORGANIC);
		properties.add(Property.IMMOVABLE);
	}

	public static void summon(int first, int direction) {
		DemonWind gust = new DemonWind();
		gust.start = first;
		gust.step = direction;
		gust.index = -1;
		gust.advance(true);
	}

	@Override
	public boolean isInvulnerable(Class effect) {
		return !vulnerable || super.isInvulnerable(effect);
	}

	@Override
	public boolean add(Buff effect) {
		if (!super.add(effect)) return false;
		if (effect instanceof Frost) vulnerable = true;
		return true;
	}

	@Override
	protected boolean act() {
		if (paralysed > 0 || buff(Frost.class) != null) spend(TICK);
		else advance(false);
		return true;
	}

	private void advance(boolean entering) {
		if (!(Dungeon.level instanceof TrollGodLevel) || !Dungeon.level.locked) {
			if (!entering) banish();
			return;
		}
		int length = Math.abs(step) == 1 ? Dungeon.level.width()-2
				: Dungeon.level.height()-1-((TrollGodLevel)Dungeon.level).fieldTop();
		int last = 2*(length-1);
		if (++index > last) {
			if (!entering) banish();
			return;
		}
		int next = start + step*Math.min(index, last-index);
		if (!Dungeon.level.insideMap(next)) {
			if (!entering) banish();
			return;
		}
		Char crossed = Actor.findChar(next);
		passing = crossed != null || Dungeon.level.solid[next] || !Dungeon.level.passable[next];
		int from = pos;
		pos = next;
		if (entering) {
			GameScene.add(this, TICK/speed());
		} else {
			if (sprite != null) {
				sprite.visible = Dungeon.level.heroFOV[from] || Dungeon.level.heroFOV[pos];
				sprite.move(from, pos);
			}
			spend(TICK/speed());
			// 每格耗时 1/3 回合。消除整数下方的浮点误差，避免下一步抢在英雄之前结算。
			if (Math.abs(time - Math.round(time)) < 0.0001f) time = Math.round(time);
		}
		if (crossed != null && !(crossed instanceof TrollGod || crossed instanceof DemonWind)) {
			TrollRitual.fall(crossed, this);
		}
	}

	@Override
	public void storeInBundle(Bundle b) {
		super.storeInBundle(b);
		b.put("start", start);
		b.put("step", step);
		b.put("index", index);
		b.put("brittle", vulnerable);
		b.put("passing", passing);
	}

	@Override
	public void restoreFromBundle(Bundle b) {
		start = b.getInt("start");
		step = b.getInt("step");
		index = b.getInt("index");
		vulnerable = b.getBoolean("brittle");
		passing = b.getBoolean("passing");
		super.restoreFromBundle(b);
	}
}
