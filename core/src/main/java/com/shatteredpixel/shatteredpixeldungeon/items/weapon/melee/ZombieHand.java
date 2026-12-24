package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.events.AttackHitEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

public class ZombieHand extends MeleeWeapon {

	{
		image = ItemSpriteSheet.ZOMBIE_HAND;
		hitSound = Assets.Sounds.HIT_CRUSH;
		tier = 3;
	}

	@Override
	public int min(int lvl) {
		return 2 + 2 * lvl;
	}

	@Override
	public int max(int lvl) {
		return 20 + 3 * lvl;
	}

	private static int delay(int lvl) {
		return Math.max(0, 100 - 4 * lvl);
	}

	@Override
	public String statsInfo() {
		return Messages.get(this, "stats_desc", delay(levelKnown ? buffedLvl() : 0));
	}

	private static boolean susceptible(Mob mob) {
		return Dungeon.hero != null && Dungeon.level != null && mob.alignment == Char.Alignment.ENEMY
				&& mob.HP > 0 && mob.isActive()
				&& Dungeon.level.mobs.contains(mob) && !mob.isInvulnerable(ZombieHand.class)
				&& mob.buff(Corruption.class) == null && mob.buff(Doom.class) == null;
	}

	@SubscribeEvent(event = AttackHitEvent.class, priority = -550)
	public static void onHit(AttackHitEvent event) {
		if (!(event.getAttackerWeapon() instanceof ZombieHand) || event.getAttacker() != Dungeon.hero
				|| !(event.getDefender() instanceof Mob)) return;
		Mob mob = (Mob) event.getDefender();
		if (!susceptible(mob) || mob.buff(Infection.class) != null || mob.isImmune(Infection.class)) return;

		int turns = delay(event.getAttackerWeapon().buffedLvl());
		if (turns > 0) Buff.affect(mob, Infection.class, turns);
		else convert(mob);
	}

	private static void convert(Mob mob) {
		if (mob.isImmune(Corruption.class)) {
			Buff.affect(mob, Doom.class);
		} else {
			Corruption.corruptionHeal(mob);
			AllyBuff.affectAndLoot(mob, Dungeon.hero, Corruption.class);
		}
	}

	public static class Infection extends FlavourBuff {
		{
			type = buffType.NEGATIVE;
			announced = true;
		}

		@Override
		public String icon() {
			return BuffIndicator.INFECTION;
		}

		@Override
		public boolean act() {
			// 只在倒计时自然结束时转化，死亡、净化和提前收服都不结算第二次。
			Char victim = target;
			detach();
			if (victim instanceof Mob && susceptible((Mob) victim)) convert((Mob) victim);
			return true;
		}
	}
}
