package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.RegionalSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

public class MD100 extends RegionalMob {
	{
		spriteClass = RegionalSprite.Machine.class;
		HP = HT = 70;
		minDamage = 6;
		maxDamage = 15;
		minArmor = 6;
		maxArmor = 12;
		defenseSkill = 18;
		accuracy = 22;
		EXP = 12;
		maxLvl = 21;
		properties.add(Property.INORGANIC);
	}

	@Override
	protected void onAdd() {
		super.onAdd();
		if (buff(Sweep.class) == null) Buff.affect(this, Sweep.class).start();
	}

	@Override
	public String description() {
		Sweep sweep = buff(Sweep.class);
		return super.description() + (sweep == null ? "" :
				"\n\n" + Messages.get(this, "next", Messages.get(this, "dir" + sweep.direction)));
	}

	// 射线有独立的时钟。移动、近战和睡眠既不占用射击次数，也不会改变旋转顺序。
	public static class Sweep extends Buff {
		{
			// 和移动同时到期时先从原地扫射，仍按独立时钟转向。
			actPriority = MOB_PRIO + 1;
		}

		private int direction = 1;

		void start() {
			spend(TICK);
		}

		@Override
		public boolean act() {
			if (!(target instanceof MD100) || !target.isActive()) {
				detach();
				return true;
			}
			int step = PathFinder.CIRCLE8[direction];
			direction = (direction + 1) % 8;
			((MD100) target).fire(step);
			spend(TICK);
			return true;
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("direction", direction);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			direction = bundle.getInt("direction") & 7;
		}
	}

	private void fire(int step) {
		int from = pos;
		int last = from;
		boolean visible = Dungeon.level.heroFOV[from];
		for (int i = 0; i < 3; i++) {
			int cell = last + step;
			if (!Dungeon.level.insideMap(cell) || Dungeon.level.solid[cell]) break;
			last = cell;
			visible |= Dungeon.level.heroFOV[cell];
			Char victim = Actor.findChar(cell);
			if (victim != null && victim != this) {
				strike(victim, Math.round(Char.combatRoll(9, 18) * spawnPower()), DamageType.MAGICAL, new Ray());
			}
		}
		if (visible && last != from && sprite != null && sprite.parent != null) {
			sprite.parent.add(new Beam.DeathRay(DungeonTilemap.raisedTileCenterToWorld(from),
					DungeonTilemap.raisedTileCenterToWorld(last)));
		}
	}

	public static class Ray {}
}
