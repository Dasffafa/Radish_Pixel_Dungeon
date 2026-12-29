package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MirrorSprite;

public class ShadowDecoy extends NPC {

	{
		spriteClass = DecoySprite.class;
		alignment = Alignment.ALLY;
		flying = true;
		defenseSkill = 0;
		// 到期先消散，玩家下一次行动时已可走回起点。
		actPriority = HERO_PRIO + 1;
		properties.add(Property.INORGANIC);
		properties.add(Property.IMMOVABLE);
	}

	public static void leave(int cell, int turns) {
		if (turns <= 0 || Actor.findChar(cell) != null || !Dungeon.level.passable[cell]) return;

		for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (mob instanceof ShadowDecoy) mob.die(null);
		}

		ShadowDecoy decoy = new ShadowDecoy();
		decoy.pos = cell;
		// 只在生成时吸引注意。第一次行动即消散，剩余时间随行动顺序保存。
		GameScene.add(decoy, turns);
		for (Mob mob : Dungeon.level.mobs) {
			if (mob.alignment != Alignment.ENEMY || (mob.state != mob.WANDERING && mob.state != mob.HUNTING)
					|| Char.hasProp(mob, Property.BOSS) || Char.hasProp(mob, Property.MINIBOSS)
					|| Char.hasProp(mob, Property.NPC) || Dungeon.level.distance(mob.pos, cell) > 5) continue;
			if (mob.buff(Terror.class) != null || mob.buff(Dread.class) != null || mob.buff(Sleep.class) != null
					|| mob.buff(Amok.class) != null || mob.buff(Charm.class) != null) continue;
			Char enemy = mob.getEnemy();
			if (enemy != null && enemy.buff(StoneOfAggression.Aggression.class) != null) continue;
			if (Dungeon.level.canSeeNow(mob, cell)) mob.aggroDirectly(decoy);
		}
	}

	@Override
	protected boolean act() {
		die(null);
		return true;
	}

	@Override
	public boolean interact(Char ch) {
		if (ch != Dungeon.hero) return false;
		die(null);
		return true;
	}

	@Override
	public boolean add(Buff buff) {
		return false;
	}

	@Override
	protected boolean isDamageable() {
		return true;
	}

	@Override
	public void damage(DamageInfo info) {
		die(null);
	}

	@Override
	public void die(Object cause) {
		if (!Dungeon.level.mobs.contains(this)) return;
		// 残影消散不应发放击杀奖励或触发死亡特效。
		destroy();
		if (sprite != null) sprite.killAndErase();
	}

	public static class DecoySprite extends MirrorSprite {
		@Override
		public void updateArmor() {
			updateArmor(Dungeon.hero != null ? Dungeon.hero.tier() : 0);
			hardlight(0x9374CE);
			alpha(0.65f);
		}
	}
}
