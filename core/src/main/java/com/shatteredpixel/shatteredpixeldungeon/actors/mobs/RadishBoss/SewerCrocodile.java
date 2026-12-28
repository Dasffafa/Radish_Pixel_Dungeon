package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.SkeletonKey;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.BossSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.watabou.utils.Bundle;

public class SewerCrocodile extends RegionBoss {

	{
		spriteClass = BossSprite.Crocodile.class;
		HP = HT = 120;
		defenseSkill = 8;
		EXP = 10;
		maxLvl = 15;
	}

	private boolean submerged;
	private boolean ambushing;

	public boolean inWater() {
		return Dungeon.level != null && Dungeon.level.mobs.contains(this) && Dungeon.level.water[pos];
	}

	@Override
	public String[] baseStats() {
		return inWater() ? new String[]{"3-9", "2-5", "12"} : new String[]{"2-8", "1-4", "12"};
	}

	@Override
	public float speed() {
		return super.speed() * (inWater() ? 1.25f : 1f);
	}

	@Override
	public int attackSkill(Char target) {
		return ambushing && target == Dungeon.hero ? INFINITE_ACCURACY : 12;
	}

	@Override
	public int damageRoll() {
		return combatRoll(2, 8) + (inWater() ? 1 : 0);
	}

	@Override
	public int drRoll() {
		return super.drRoll() + combatRoll(1, 4) + (inWater() ? 1 : 0);
	}

	private boolean huntingHero() {
		return state == HUNTING && alignment == Alignment.ENEMY && paralysed == 0
				&& !isCharmedBy(Dungeon.hero) && buff(Amok.class) == null
				&& buff(Terror.class) == null && buff(Dread.class) == null;
	}

	@Override
	public void move(int step, boolean travelling) {
		boolean onLand = !inWater();
		super.move(step, travelling);
		if (onLand && inWater() && isActive() && huntingHero() && enemy == Dungeon.hero
				&& Dungeon.level instanceof SewerBossLevel.Crocodile) {
			((SewerBossLevel.Crocodile) Dungeon.level).tryDive(this);
		}
	}

	@Override
	protected boolean moveSprite(int from, int to) {
		return submerged || super.moveSprite(from, to);
	}

	@Override
	public boolean isActive() {
		return !submerged && super.isActive();
	}

	@Override
	public boolean isInvulnerable(Class effect) {
		return submerged || super.isInvulnerable(effect);
	}

	// 潜水期间由本层保管原对象。离开占格、目标列表和行动队列，不触发死亡结算。
	public void dive() {
		engage();
		submerged = true;
		BossHealthBar.removeBoss(this);
		Dungeon.level.mobs.remove(this);
		Actor.remove(this);
		if (sprite != null) {
			sprite.visible = false;
			sprite.killAndErase();
		}
	}

	@Override
	protected synchronized void onRemove() {
		if (!submerged) {
			super.onRemove();
			return;
		}
		for (Buff b : buffs()) {
			b.time = Math.max(0, b.cooldown());
			Actor.remove(b);
		}
	}

	public void surface(int cell, boolean bite) {
		submerged = false;
		pos = cell;
		path = null;
		enemy = Dungeon.hero;
		target = enemy.pos;
		ambushing = bite;
		// 伏击要在下一次玩家输入前完成。提前上岸只冒头，不白送一次攻击。
		actPriority = bite ? HERO_PRIO + 1 : MOB_PRIO;
		time = bite ? 0 : TICK;
		GameScene.add(this);
		BossHealthBar.assignBoss(this);
		BossHealthBar.bleed(this, HP * 2 <= HT);
		Dungeon.level.occupyCell(this);
	}

	@Override
	protected boolean actAfterTerrain() {
		if (ambushing) {
			actPriority = MOB_PRIO;
			if (huntingHero() && Dungeon.hero.isActive() && Dungeon.level.adjacent(pos, Dungeon.hero.pos)) {
				enemy = Dungeon.hero;
				return doAttack(enemy);
			}
			ambushing = false;
		}
		return super.actAfterTerrain();
	}

	@Override
	public boolean attack(Char victim, float dmgMulti, float dmgBonus, float accMulti) {
		try {
			return super.attack(victim, dmgMulti, dmgBonus, accMulti);
		} finally {
			ambushing = false;
		}
	}

	@Override
	public int attackProc(Char victim, int damage) {
		if (ambushing && victim == Dungeon.hero) {
			Buff.prolong(victim, Roots.class, 2f);
			Statistics.qualifiedForBossChallengeBadge = false;
		}
		return super.attackProc(victim, damage);
	}

	@Override
	protected int region() {
		return 0;
	}

	@Override
	protected void finishFight() {
		Dungeon.level.drop(new SkeletonKey(Dungeon.depth), pos).sprite.drop();
		scatterParts();
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (submerged) bundle.put("submerged", true);
		if (ambushing) bundle.put("ambushing", true);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		submerged = bundle.getBoolean("submerged");
		if (submerged) BossHealthBar.removeBoss(this);
		ambushing = bundle.getBoolean("ambushing");
		if (ambushing) actPriority = HERO_PRIO + 1;
	}
}
