/*
 * Radish Pixel Dungeon
 * Corrupt Spirit - 术士4-4天赋：腐化怨灵
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.LoyalServants;
import com.shatteredpixel.shatteredpixeldungeon.events.HitCheckEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.WraithSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class CorruptSpirit extends Mob {

	{
		spriteClass = WraithSprite.class;

		HP = HT = 10 + Dungeon.floorScalingDepth() * 2;
		EXP = 0;
		maxLvl = -2;

		flying = true;
		alignment = Alignment.ALLY;
		state = WANDERING;

		properties.add(Property.UNDEAD);
		properties.add(Property.INORGANIC);
	}

	private int level;
	private static final String LEVEL = "level";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(LEVEL, level);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		level = bundle.getInt(LEVEL);
		adjustStats(level);
	}

	@Override
	public int damageRoll() {
		return Char.combatRoll(2 + level / 2, 4 + level);
	}

	@Override
	public int attackSkill(Char target) {
		return 10 + level;
	}

	@Override
	public int defenseSkill(Char target) {
		return 5 + level;
	}

	public void adjustStats(int level) {
		this.level = level;
		defenseSkill = 5 + level;
	}

	@Override
	public float spawningWeight() {
		return 0f;
	}

	@Override
	public boolean reset() {
		state = WANDERING;
		return true;
	}

	private static int lossPerDeath() {
		int rank = Dungeon.hero == null ? 0 : Dungeon.hero.pointsInTalent(Talent.CORRUPT_SPIRIT);
		if (rank <= 1) return rank;
		return rank >= 4 ? 3 : 2;
	}

	@Override
	public void die(Object cause) {
		int loss = lossPerDeath();
		if (loss > 0 && Dungeon.level.mobs.contains(this)) {
			for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
				if (mob != this && mob.alignment == Alignment.ENEMY && mob.isAlive()) {
					Buff.affect(mob, CorruptSpiritDebuff.class).amount += loss;
				}
			}
		}
		super.die(cause);
	}

	@SubscribeEvent(event = HitCheckEvent.class, priority = -50)
	public static void onHitCheck(HitCheckEvent event) {
		CorruptSpiritDebuff attack = event.getAttacker().buff(CorruptSpiritDebuff.class);
		if (attack != null && event.getAccuracy() < Char.INFINITE_ACCURACY) {
			event.setAccuracy(Math.max(0, event.getAccuracy() - attack.amount));
		}
		CorruptSpiritDebuff defense = event.getDefender().buff(CorruptSpiritDebuff.class);
		if (defense != null && event.getEvasion() < Char.INFINITE_EVASION) {
			event.setEvasion(Math.max(0, event.getEvasion() - defense.amount));
		}
	}

	@Override
	public String description() {
		return Messages.get(this, "desc");
	}

	public static void spawnAround(int pos, int count) {
		for (int i = 0; i < count; i++) {
			CorruptSpirit spirit = new CorruptSpirit();
			// 角落里的相邻格不够时，沿可通行的地面优先在同一房间寻找空位。
			int cell = LoyalServants.findSpace(Dungeon.level, pos, spirit);
			if (cell == pos || Actor.findChar(cell) != null) break;
			spirit.pos = cell;
			spirit.adjustStats(Dungeon.floorScalingDepth());
			Dungeon.level.mobs.add(spirit);
			Actor.add(spirit);
			Dungeon.level.occupyCell(spirit);
		}
	}

	public static class CorruptSpiritDebuff extends Buff {
		private static final String AMOUNT = "amount";
		private int amount;

		{
			type = buffType.NEGATIVE;
		}

		public int getAmount() {
			return amount;
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(AMOUNT, amount);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			// 旧档只保存了状态，无法推断当时有几只怨灵死亡。
			amount = bundle.contains(AMOUNT) ? bundle.getInt(AMOUNT) : lossPerDeath();
		}

		@Override
		public String icon() {
			return BuffIndicator.CORRUPT_SPIRIT;
		}

		@Override
		public String desc() {
			return Messages.get(this, "desc", amount);
		}
	}
}
