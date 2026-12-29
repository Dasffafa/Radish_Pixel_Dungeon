package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

import java.util.function.BooleanSupplier;
import com.shatteredpixel.shatteredpixeldungeon.damage.IncomingDamageModifier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.BossSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;

import java.util.ArrayList;
import java.util.LinkedHashSet;

public abstract class ChargingBoss extends RegionBoss implements IncomingDamageModifier {

	@Override
	protected void collectDamageModifiers(java.util.List<IncomingDamageModifier> modifiers) {
		super.collectDamageModifiers(modifiers);
		// 易伤属于承伤修正，在算完护甲与抗性后生效，同时覆盖出伤管线末尾的加数。
		modifiers.add(this);
	}

	protected enum Skill {
		AWAKEN, THROW, BURROW, BREATH, METEORS, ROCKS, GUN, SHELL, HOOK, PHASE
	}

	protected Skill pending;
	protected int aim = -1;
	protected int[] points = new int[0];
	protected int[] area = new int[0];
	private volatile int windup;
	private volatile int warningId;
	protected int phase;

	{
		HUNTING = new Battle();
	}

	// 普通技能冷却在玩家行动前结算。
	public abstract static class Timer extends FlavourBuff {
		{
			actPriority = HERO_PRIO + 1;
		}
	}

	protected int rank() {
		return Math.min(phase, 2);
	}

	// 渲染线程只读当前蓄力，预警不另设计时器。
	protected final int warningTurns() {
		return windup;
	}

	@Override
	public void damage(DamageInfo info) {
		super.damage(info);
		if (!isAlive()) return;
		int previous = phase;
		int nextPhase = phase;
		while (nextPhase < 3 && reachedPhase(nextPhase)) nextPhase++;
		if (previous != nextPhase) {
			// 巨龙连续破鳞时只扩大预警区。其他技能仍按原阶段结算打断与冷却。
			if (pending != Skill.PHASE) interruptSkill();
			phase = nextPhase;
			changePhase(previous);
		}
	}

	// 恐惧、睡眠或强制清空目标会绕开追击状态，旧预警和蓄力易伤不能留到下次追击。
	protected void checkCastState() {
		if (pending != null && state != HUNTING) interruptSkill();
	}

	@Override
	public boolean add(Buff buff) {
		boolean applied = super.add(buff);
		checkCastState();
		return applied;
	}

	@Override
	public void clearEnemy() {
		super.clearEnemy();
		checkCastState();
	}

	@Override
	protected boolean act() {
		checkCastState();
		boolean done = super.act();
		checkCastState();
		return done;
	}

	protected boolean reachedPhase(int current) {
		return 4L * HP <= (3L - current) * HT;
	}

	protected abstract void changePhase(int previous);
	protected abstract boolean prepare(Char victim);

	protected boolean deferBasicAction() {
		return false;
	}

	protected boolean prepareTerrainSkill() {
		return false;
	}

	protected boolean firstChargeTurn() {
		return false;
	}

	protected abstract void release(Skill skill);

	protected void prime(Skill skill, int turns, int cell, int[] sources, int[] cells) {
		pending = skill;
		aim = cell;
		points = sources;
		area = cells;
		windup = turns;
		showWarning();
		if (Dungeon.level.heroFOV[pos] || inArea(Dungeon.hero.pos) || (skill == Skill.HOOK && cell == Dungeon.hero.pos)) {
			GLog.w(Messages.get(this, "warn_" + skill.name().toLowerCase(java.util.Locale.ROOT)));
			Dungeon.hero.interrupt();
		}
	}

	protected void repeat(Skill skill) {
		pending = skill;
		windup = 1;
		showWarning();
	}

	protected void interruptSkill() {
		clearPending();
	}

	private void clearPending() {
		pending = null;
		windup = 0;
		warningId++;
	}

	protected boolean inArea(int cell) {
		for (int marked : area) if (cell == marked) return true;
		return false;
	}

	@Override
	public void updateSpriteState() {
		super.updateSpriteState();
		showWarning();
	}

	protected int[] warningCells() {
		return area;
	}

	protected final void showWarning() {
		final int id = ++warningId;
		final Level level = Dungeon.level;
		if (pending == null || sprite == null || sprite.parent == null || level == null) return;
		BooleanSupplier valid = () -> warningId == id && isAlive() && Dungeon.level == level && level.mobs.contains(this);
		for (int cell : warningCells()) {
			if (!level.insideMap(cell)) continue;
			TargetedCell warning = warning(cell, valid);
			warning.visible = warningVisible(cell);
			sprite.parent.addToBack(warning);
		}
	}

	protected boolean warningVisible(int cell) {
		return Dungeon.level.heroFOV[cell];
	}

	protected TargetedCell warning(int cell, BooleanSupplier valid) {
		TargetedCell warning = new TargetedCell(cell, 0xFF542B) {
			@Override
			public void update() {
				if (!valid.getAsBoolean()) killAndErase();
				else visible = warningVisible(cell);
			}
		};
		warning.alpha(0.7f);
		return warning;
	}

	// 有可见动画时等回调再结算，离屏或无精灵时由调用方立即结算。
	protected boolean animateSkill(Skill skill, Callback done) {
		if (!(sprite instanceof BossSprite) || !sprite.visible || sprite.parent == null
				|| skill == Skill.AWAKEN || skill == Skill.PHASE) return false;
		sprite.zap(aim, () -> {
			if (sprite != null && isAlive()) sprite.idle();
			done.call();
		});
		return true;
	}

	private class Battle extends Hunting {
		@Override
		public boolean act(boolean seen, boolean justAlerted) {
			enemySeen = seen;
			if (pending != null) {
				if (firstChargeTurn()) {
					spendWarningTurn();
					return true;
				}
				if (--windup > 0) {
					spendConstant(TICK);
					return true;
				}
				Skill skill = pending;
				if (animateSkill(skill, () -> {
					resolve(skill);
					next();
				})) return false;
				resolve(skill);
				return true;
			}
			if (prepareTerrainSkill() || (seen && !isCharmedBy(enemy) && prepare(enemy))) {
				if (pending != null) spendWarningTurn();
				else spendConstant(TICK);
				return true;
			}
			if (deferBasicAction()) {
				alerted |= justAlerted;
				return true;
			}
			return super.act(seen, justAlerted);
		}
	}

	private void resolve(Skill skill) {
		if (pending == skill && isAlive()) {
			clearPending();
			release(skill);
		}
		// 扫射每轮重新选点。冲刺撞墙触发破鳞时，这一拍也已经是新蓄力的首回合。
		if (pending != null) spendWarningTurn();
		else spendConstant(TICK);
	}

	protected boolean connected(int from, int to) {
		return new Ballistica(from, to, Ballistica.STOP_TARGET | Ballistica.STOP_SOLID).collisionPos == to;
	}

	protected static ArrayList<Integer> square(int cell, int radius) {
		return square(cell, radius, false);
	}

	protected static ArrayList<Integer> square(int cell, int radius, boolean includeSolid) {
		Level level = Dungeon.level;
		ArrayList<Integer> result = new ArrayList<>();
		int x = cell % level.width(), y = cell / level.width();
		for (int row = Math.max(1, y - radius); row <= Math.min(level.height() - 2, y + radius); row++) {
			for (int col = Math.max(1, x - radius); col <= Math.min(level.width() - 2, x + radius); col++) {
				int c = row * level.width() + col;
				if (includeSolid || !level.solid[c]) result.add(c);
			}
		}
		return result;
	}

	protected static int[] cells(java.util.Collection<Integer> list) {
		int[] result = new int[list.size()];
		int i = 0;
		for (int value : list) result[i++] = value;
		return result;
	}

	protected int[] blasts(int[] centers, int radius) {
		LinkedHashSet<Integer> result = new LinkedHashSet<>();
		for (int center : centers) {
			for (int c : square(center, radius)) if (c == center || connected(center, c)) result.add(c);
		}
		return cells(result);
	}

	// 先固定本次命中的单位。击退、反射、连锁爆炸不能让同一单位在同一片范围再被算一次。
	protected ArrayList<Char> victims() {
		ArrayList<Char> result = new ArrayList<>();
		for (int cell : area) {
			Char ch = Actor.findChar(cell);
			if (ch != null && ch != this && ch.alignment != alignment && ch.isActive()) result.add(ch);
		}
		return result;
	}

	protected void hitTarget(Char victim, int damage, Skill skill) {
		if (!victim.isActive() || !isActive()) return;
		victim.damage(DamageInfo.of(damage, DamageType.PHYSICAL, this, skill));
		if (victim == Dungeon.hero && !victim.isAlive()) {
			Dungeon.fail(getClass());
			GLog.n(Messages.get(this, "skill_kill"));
		}
	}

	protected void pushAway(Char victim, int distance) {
		pushFrom(pos, victim, distance);
	}

	protected void pushFrom(int origin, Char victim, int distance) {
		if (!victim.isActive() || !isActive() || victim.pos == origin) return;
		Ballistica line = pushPath(origin, victim.pos);
		if (line != null) WandOfBlastWave.throwChar(victim, line, distance, false, false, this);
	}

	protected static Ballistica pushPath(int origin, int target) {
		Ballistica ray = new Ballistica(origin, target, Ballistica.STOP_TARGET);
		if (ray.path.size() <= ray.dist + 1) return null;
		return new Ballistica(target, ray.path.get(ray.path.size() - 1), Ballistica.PROJECTILE);
	}

	@Override
	public String description() {
		String desc = super.description();
		if (pending != null) desc += "\n\n" + Messages.get(this, "warn_" + pending.name().toLowerCase(java.util.Locale.ROOT))
				+ " " + Messages.get(ChargingBoss.class, "turns", windup);
		return desc;
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("boss_phase", phase);
		if (pending != null) {
			bundle.put("pending_skill", pending);
			bundle.put("skill_aim", aim);
			bundle.put("skill_points", points);
			bundle.put("skill_area", area);
			bundle.put("skill_windup", windup);
		}
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		phase = bundle.getInt("boss_phase");
		if (bundle.contains("pending_skill")) {
			pending = bundle.getEnum("pending_skill", Skill.class);
			aim = bundle.getInt("skill_aim");
			points = bundle.getIntArray("skill_points");
			area = bundle.getIntArray("skill_area");
			windup = bundle.getInt("skill_windup");
			checkCastState();
		}
	}
}
