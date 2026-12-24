package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.SkeletonKey;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.BossSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

public class SewerCrocodile extends RegionBoss {

	{
		spriteClass = BossSprite.Crocodile.class;
		HP = HT = 120;
		defenseSkill = 8;
		EXP = 10;
		maxLvl = 15;
	}

	private boolean frenzy;
	private boolean rolling;

	private boolean inWater() {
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
		return 12;
	}

	@Override
	public int damageRoll() {
		return combatRoll(2, 8) + (inWater() ? 1 : 0);
	}

	@Override
	public int drRoll() {
		return super.drRoll() + combatRoll(1, 4) + (inWater() ? 1 : 0);
	}

	@Override
	public void damage(DamageInfo info) {
		super.damage(info);
		if (!frenzy && isAlive() && HP * 2 <= HT) {
			frenzy = true;
			GLog.w(Messages.get(this, "frenzy"));
		}
	}

	// 用真实行走地形再过滤一次弹道，避免穿过深渊、地形障碍或其他单位。
	private int landing(Char victim) {
		if (victim == null || pos == victim.pos || !victim.isAlive()) return -1;
		if (Dungeon.level.adjacent(pos, victim.pos)) return pos;
		if (rooted) return -1;
		Ballistica path = new Ballistica(pos, victim.pos, Ballistica.PROJECTILE);
		if (path.collisionPos != victim.pos || path.dist < 2) return -1;
		for (int i = 1; i < path.dist; i++) {
			int cell = path.path.get(i);
			if (!Dungeon.level.passable[cell] || Dungeon.level.solid[cell]
					|| Dungeon.level.pit[cell] || Actor.findChar(cell) != null) return -1;
		}
		return path.path.get(path.dist - 1);
	}

	@Override
	protected boolean canAttack(Char victim) {
		return frenzy ? landing(victim) != -1 : super.canAttack(victim);
	}

	@Override
	protected boolean doAttack(Char victim) {
		if (!frenzy) return super.doAttack(victim);
		final int to = landing(victim);
		if (to < 0) {
			spendConstant(TICK);
			return true;
		}
		if (sprite != null && sprite.parent != null && (sprite.visible || Dungeon.level.heroFOV[to])) {
			final CharSprite view = sprite;
			float duration = Math.min(0.35f, 0.18f + 0.03f * distance(victim));
			view.visible = true;
			view.angularSpeed = (victim.pos % Dungeon.level.width() < pos % Dungeon.level.width() ? -360f : 360f) / duration;
			view.jump(pos, to, 3f, duration, () -> {
				view.angularSpeed = view.angle = 0;
				finishRoll(victim, to);
				next();
			});
			return false;
		}
		finishRoll(victim, to);
		return true;
	}

	private void finishRoll(Char victim, int to) {
		if (isAlive() && to != pos && landing(victim) == to) move(to, false);
		if (sprite != null && isAlive()) sprite.place(pos);
		if (isAlive() && victim.isAlive() && Dungeon.level.adjacent(pos, victim.pos)
				&& Actor.findChar(victim.pos) == victim && !isCharmedBy(victim)) {
			rolling = true;
			try {
				attack(victim);
			} finally {
				rolling = false;
			}
			Invisibility.dispel(this);
		}
		spendConstant(TICK);
	}

	@Override
	public int attackProc(Char victim, int damage) {
		if (rolling) {
			Bleeding bleed = Buff.affect(victim, Bleeding.class);
			if (bleed != null) bleed.inflict(2, SewerCrocodile.class, this);
			if (victim == Dungeon.hero) Statistics.qualifiedForBossChallengeBadge = false;
		}
		return super.attackProc(victim, damage);
	}

	@Override
	protected String heroKilledMessage() {
		return rolling ? Messages.get(this, "roll_kill") : super.heroKilledMessage();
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
		bundle.put("frenzy", frenzy);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		frenzy = bundle.getBoolean("frenzy") || HP * 2 <= HT;
	}
}
