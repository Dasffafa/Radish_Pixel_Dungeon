package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.IncomingDamageModifier;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageResult;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.TrollGodSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/** 每个部件有自己的生命和防御。技能时钟保存在关卡中，身躯倒下后仍能继续运转。 */
public class TrollGod extends Mob implements IncomingDamageModifier {

	private boolean destroyed;

	public TrollGod() {
		spriteClass = TrollGodSprite.class;
		HP = HT = 1200;
		EXP = 0;
		state = HUNTING;
		enemySeen = true;
		viewDistance = 18;
		defenseSkill = 25;
		properties.add(Property.BOSS);
		properties.add(Property.STATIC);
		properties.add(Property.IMMOVABLE);
		flying = true;
		properties.add(Property.DEMONIC);
	}

	public int slot() {
		return TrollGodLevel.BODY;
	}

	public static class LeftHand extends TrollGod {
		public LeftHand() {
			spriteClass = TrollGodSprite.Left.class;
			HP = HT = 600;
			defenseSkill = 20;
		}

		@Override public int slot() { return TrollGodLevel.LEFT; }
	}

	public static class RightHand extends TrollGod {
		public RightHand() {
			spriteClass = TrollGodSprite.Right.class;
			HP = HT = 600;
			defenseSkill = 20;
		}

		@Override public int slot() { return TrollGodLevel.RIGHT; }
	}

	@Override
	protected boolean act() {
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView(this, fieldOfView);
		enemySeen = fieldOfView[Dungeon.hero.pos];
		throwItems();
		spend(TICK);
		return true;
	}

	@Override
	public int drRoll() {
		return slot() == TrollGodLevel.RIGHT ? 0 : Random.NormalIntRange(0, 15);
	}

	public boolean away() {
		return slot() != TrollGodLevel.BODY && Dungeon.level instanceof TrollGodLevel
				&& ((TrollGodLevel) Dungeon.level).away(slot());
	}

	@Override
	public boolean isInvulnerable(Class effect) {
		return away() || super.isInvulnerable(effect);
	}

	@Override
	protected void collectDamageModifiers(java.util.List<IncomingDamageModifier> modifiers) {
		super.collectDamageModifiers(modifiers);
		modifiers.add(this);
	}

	@Override
	public int onAllCalculationFinished(int damage, DamageInfo info) {
		return AttackBundle.limitLikeSlime(this, info, damage, slot() == TrollGodLevel.BODY ? 200 : 120);
	}

	@Override
	public DamageResult applyDamage(DamageInfo info) {
		if (slot() == TrollGodLevel.RIGHT && info.getType() != null && info.getType().isMagical()
				&& !info.getType().ignoresArmor() && !away() && info.getDamage() > 0) {
			info.addFlatModifier(-Random.NormalIntRange(0, 15), "troll magic guard", this);
		}
		DamageResult hit = super.applyDamage(info);
		if (hit.hpDamage > 0 && Dungeon.level instanceof TrollGodLevel) {
			LockedFloor lock = Dungeon.hero.buff(LockedFloor.class);
			if (lock != null) lock.addTime(hit.hpDamage * (Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? 0.5f : 1f));
			if (slot() == TrollGodLevel.BODY) ((TrollGodLevel) Dungeon.level).wounded(this);
			if (isAlive() && HP*2 <= HT) BossHealthBar.bleed(this, true);
		}
		return hit;
	}

	@Override
	public void die(Object cause) {
		if (destroyed) return;
		destroyed = true;
		TrollGodLevel level = Dungeon.level instanceof TrollGodLevel ? (TrollGodLevel) Dungeon.level : null;
		if (level != null && level.locked
				&& level.handsLost() + (level.intact(TrollGodLevel.BODY) ? 0 : 1) == 2) EXP = 50;
		super.die(cause);
		if (level != null) level.partLost(this);
	}

	@Override
	public void restoreFromBundle(Bundle b) {
		super.restoreFromBundle(b);
		if (HP > 0) {
			BossHealthBar.assignBoss(this);
			BossHealthBar.bleed(this, HP*2 <= HT);
		}
	}
}
