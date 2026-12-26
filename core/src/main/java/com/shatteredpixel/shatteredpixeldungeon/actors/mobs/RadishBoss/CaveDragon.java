package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

import com.shatteredpixel.shatteredpixeldungeon.mechanics.ConeAOE;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DragonOrb;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint;
import java.util.HashSet;
import java.util.function.BooleanSupplier;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.effects.DragonEffects;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.DragonBreath;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.BossSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Arrays;

public class CaveDragon extends ChargingBoss {

	private static final Property[] ELEMENTS = {Property.FIERY, Property.ACIDIC, Property.ELECTRIC, Property.ICY};
	private boolean awake;
	private boolean wakeQueued;
	private int coreAlert = -1;
	private int coreTrail = -1;
	private boolean pursue;
	private boolean lastRain;

	{
		spriteClass = BossSprite.Dragon.class;
		HP = HT = 400;
		defenseSkill = 15;
		baseSpeed = 0.9f;
		EXP = 30;
		properties.add(Property.LARGE);
		viewDistance = 12;
		properties.add(Property.FIERY);
		immunities.addAll(Arrays.asList(Sleep.class, MagicalSleep.class, Terror.class, Dread.class, Doom.class));
		SLEEPING = new Slumber();
		state = SLEEPING;
	}

	@Override
	public String[] baseStats() {
		return weakened() ? new String[]{"7-15", "2-4", "20"} : new String[]{"15-30", "4-8", "20"};
	}

	@Override
	public int attackSkill(Char victim) {
		return 20;
	}

	@Override
	public int damageRoll() {
		int roll = combatRoll(15, 30);
		return weakened() ? roll / 2 : roll;
	}

	@Override
	public int drRoll() {
		int roll = super.drRoll() + combatRoll(4, 8);
		return weakened() ? roll / 2 : roll;
	}

	@Override
	public int defenseSkill(Char attacker) {
		return weakened() ? 0 : super.defenseSkill(attacker);
	}

	@Override
	public int baseEvasion() {
		return weakened() ? 0 : super.baseEvasion();
	}

	public int cores() {
		if (Dungeon.level == null || !Dungeon.level.mobs.contains(this)) return 0;
		int count = 0;
		for (Mob m : Dungeon.level.mobs) if (m instanceof DragonCore && m.isActive()) count++;
		return count;
	}

	@Override
	protected boolean canAttack(Char victim) {
		return super.canAttack(victim) || (distance(victim) == 2 && cores() >= 2 && connected(pos, victim.pos));
	}

	@Override
	public int attackProc(Char victim, int damage) {
		if (cores() >= 6 && Random.Int(2) == 0) DragonBreath.ignite(victim, 5);
		return super.attackProc(victim, damage);
	}

	public boolean isDormant() {
		return !awake;
	}

	private void awaken() {
		if (awake || !isActive()) return;
		awake = true;
		state = HUNTING;
		enemy = Dungeon.hero;
		target = enemy.pos;
		engage();
		prime(Skill.AWAKEN, 2, pos, new int[0], cells(square(pos, 2, true)));
		Buff.affect(this, Heartbeat.class).start();
		if (sprite != null) sprite.idle();
	}

	private class Slumber extends Sleeping {
		@Override
		public boolean act(boolean seen, boolean justAlerted) {
			if (awake) return super.act(seen, justAlerted);
			spendConstant(TICK);
			return true;
		}
	}

	@Override
	public void beckon(int cell) {
		if (pending != null) checkCastState();
		else if (awake) super.beckon(cell);
	}

	@Override
	public void notice() {
		if (awake) super.notice();
	}

	@Override
	protected boolean firstChargeTurn() {
		// 远程攻击在玩家行动内就会触发预警。巨龙第一次行动只用于苏醒，不能立即扣掉一回合。
		if (!wakeQueued || pending != Skill.AWAKEN) return false;
		wakeQueued = false;
		return true;
	}

	@Override
	public HashSet<Property> properties() {
		HashSet<Property> props = super.properties();
		if (pending != null || !awake) props.add(Property.IMMOVABLE);
		return props;
	}

	@Override
	public boolean isImmune(Class effect) {
		if (!awake && Amok.class.isAssignableFrom(effect)) return true;
		if (pending != null && (Paralysis.class.isAssignableFrom(effect)
				|| Frost.class.isAssignableFrom(effect) || Roots.class.isAssignableFrom(effect)
				|| Vertigo.class.isAssignableFrom(effect) || Amok.class.isAssignableFrom(effect)
				|| Charm.class.isAssignableFrom(effect) || Blindness.class.isAssignableFrom(effect)
				|| Slow.class.isAssignableFrom(effect) || Chill.class.isAssignableFrom(effect)
				|| Feint.AfterImage.FeintConfusion.class.isAssignableFrom(effect))) return true;
		return super.isImmune(effect);
	}

	@Override
	protected void checkCastState() {
		// 飞镖等效果会直接改写追击状态。蓄力期间仍按原落点施放，宝珠和转阶段另行打断。
		if (pending != null && isActive()) state = HUNTING;
		super.checkCastState();
	}

	@Override
	public void clearEnemy() {
		// 失去视野不改变已经预告的落点。
		if (pending == null) super.clearEnemy();
		else {
			enemy = null;
			enemySeen = false;
			checkCastState();
		}
	}

	@Override
	protected void interruptSkill() {
		// 苏醒时被宝珠或转阶段打断也要能走出岩巢，但不再伤害附近单位。
		if (pending == Skill.AWAKEN) {
			excavate(pos, 2);
			wakeQueued = false;
		}
		super.interruptSkill();
	}

	@Override
	protected boolean act() {
		if (!awake) state = SLEEPING;
		if (pending == null && state != HUNTING) {
			coreAlert = -1;
			coreTrail = -1;
		}
		return super.act();
	}

	@Override
	public void damage(DamageInfo info) {
		if (!awake) {
			awaken();
			wakeQueued = true;
		}
		super.damage(info);
	}

	@Override
	public float finalMultiply(int damage, DamageInfo info) {
		return pending == Skill.ROCKS || pending == Skill.METEORS ? 2f : 1f;
	}

	@Override
	protected boolean reachedPhase(int current) {
		return 4L * HP < (3L - current) * HT;
	}

	@Override
	protected void changePhase(int previous) {
		int amount = 0;
		for (int p = previous + 1; p <= phase; p++) {
			properties.add(ELEMENTS[p]);
			DragonEffects.breakScales(sprite, pos, p);
			GLog.w(Messages.get(this, "gain_" + p));
			amount += p;
		}
		summonCores(amount);
		pursue = true;
		Buff.prolong(this, Stunned.class, 2f);
	}

	private void summonCores(int count) {
		Level level = Dungeon.level;
		boolean[] visible = new boolean[level.length()];
		level.updateFieldOfView(this, visible);
		ArrayList<Integer> possible = new ArrayList<>();
		for (int cell = 0; cell < visible.length; cell++) {
			if (visible[cell] && level.passable[cell] && !level.pit[cell] && Actor.findChar(cell) == null
					&& level.heaps.get(cell) == null && level.traps.get(cell) == null
					&& !(level instanceof DragonBossLevel && ((DragonBossLevel)level).nearStairs(cell))) {
				possible.add(cell);
			}
		}
		Random.shuffle(possible);
		// 视野狭窄时才占用贴身位置。
		possible.sort((a, b) -> Boolean.compare(level.adjacent(a, pos), level.adjacent(b, pos)));
		int spawned = Math.min(count, possible.size());
		for (int i = 0; i < spawned; i++) {
			DragonCore core = new DragonCore();
			core.pos = possible.get(i);
			GameScene.add(core, TICK);
			DragonEffects.impact(core.sprite, core.pos, false, 0);
		}
		if (spawned > 0 && buff(Heartbeat.class) == null) Buff.affect(this, Heartbeat.class).start();
	}

	// 转阶段和宝珠造成的麻痹都不能被后续伤害提前解除。
	public static class Stunned extends Paralysis {
		{
			actPriority = HERO_PRIO + 1;
		}

		@Override
		public void onPreShieldDamage(int dmg, int hpBefore, DamageInfo info) {
		}
	}

	public static class Drained extends Timer {
		{
			type = buffType.NEGATIVE;
		}

		@Override
		public String icon() {
			return BuffIndicator.WEAKNESS;
		}
	}

	private boolean weakened() {
		return buff(Drained.class) != null;
	}

	public boolean disrupt() {
		if (!isActive()) return false;
		interruptSkill();
		pursue = false;
		Buff.prolong(this, Stunned.class, 1f);
		Buff.prolong(this, Drained.class, 5f);
		return true;
	}

	// 所有龙核共用一个回合计时器。移动速度、麻痹和额外行动都不改变回复频率。
	public static class Heartbeat extends Buff {
		private int ticks;

		{
			actPriority = HERO_PRIO + 1;
		}

		private void start() {
			spend(TICK);
		}

		@Override
		public boolean act() {
			CaveDragon dragon = (CaveDragon) target;
			int count = dragon.cores();
			if (count == 0 || !dragon.isActive()) {
				detach();
				return true;
			}
			int gain = Math.min(3 * count, dragon.HT - dragon.HP);
			if (dragon.HP > 0 && gain > 0) {
				dragon.HP += gain;
				if (dragon.sprite != null && dragon.sprite.visible) dragon.sprite.emitter().burst(Speck.factory(Speck.HEALING), count);
			}
			if (count < 8) ticks = 0;
			else if (++ticks >= 5) {
				Buff.affect(dragon, Barrier.class).incShieldAndShow(30);
				ticks = 0;
			}
			spend(TICK);
			return true;
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("ticks", ticks);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			ticks = bundle.getInt("ticks") % 5;
		}
	}

	public static class Recovery extends Timer {}

	void coreDied(Char attacker, int core) {
		if (Dungeon.LimitedDrops.DRAGON_ORB.count < 4) {
			Dungeon.LimitedDrops.DRAGON_ORB.count++;
			Dungeon.level.drop(new DragonOrb(), core).sprite.drop();
		}
		// 只记住龙核碎裂时传来的位置，不跟踪已经离开的攻击者。
		if (!awake) {
			awaken();
			wakeQueued = true;
			enemy = null;
		}
		int cell = attacker == null || !Dungeon.level.insideMap(attacker.pos) ? core : attacker.pos;
		// 后续龙核被毁时可以更新声源，但不能移动已经标出的落石。
		if (state == WANDERING || state == HUNTING) {
			state = HUNTING;
			target = cell;
			// 同一阵落石期间只刷新声源。
			coreTrail = cell;
			coreAlert = pending == Skill.ROCKS || pending == Skill.METEORS ? -1 : cell;
			if (attacker != null && attacker.isActive() && attacker.alignment == Alignment.ALLY
					&& !isCharmedBy(attacker)) enemy = attacker;
		}
	}

	@Override
	protected boolean prepareTerrainSkill() {
		if (coreAlert < 0) return followTrail();
		int cell = coreAlert;
		coreAlert = -1;
		if (!Dungeon.level.insideMap(cell) || Dungeon.level.solid[cell]) return false;
		if (enemySeen) {
			coreTrail = -1;
			return false;
		}
		coreTrail = cell;
		if (enemy != null && followTrail()) return true;
		rain(cell);
		return true;
	}

	private boolean followTrail() {
		if (coreTrail < 0) return false;
		// 只调查上次听到的位置。见到敌人后交回常规战斗。
		if (enemySeen || target != coreTrail || !Dungeon.level.insideMap(coreTrail) || Dungeon.level.solid[coreTrail]) {
			coreTrail = -1;
			return false;
		}
		if (nearestLure() != -1) return false;
		if (enemy == null) {
			// 召唤物离场或环境伤害没有攻击者时，按已知声源走，避免丢失目标后随机转向。
			state = WANDERING;
			coreTrail = -1;
			return true;
		}
		if (rooted || buff(Recovery.class) != null || isCharmedBy(enemy)
				|| Dungeon.level.distance(pos, coreTrail) <= 5) return false;
		Ballistica path = new Ballistica(pos, coreTrail, Ballistica.STOP_TARGET);
		if (!canBurrow(path)) return false;
		coreTrail = -1;
		prime(Skill.BURROW, 1, target, new int[0], cells(path.subPath(1, path.dist)));
		return true;
	}

	@Override
	protected boolean prepare(Char victim) {
		if (pursue) {
			pursue = false;
			if (canAttack(victim)) return false;
		}
		if (buff(Recovery.class) != null) return false;
		int cell = victim.pos;
		if (distance(victim) > 5 && !rooted) {
			Ballistica path = new Ballistica(pos, cell, Ballistica.STOP_TARGET);
			if (canBurrow(path)) {
				prime(Skill.BURROW, 1, cell, new int[0], cells(path.subPath(1, path.dist)));
				return true;
			}
		}
		if (Random.Int(2) == 0) {
			int[] rocks = boulders(cell);
			if (rocks.length > 0) {
				prime(Skill.THROW, 1, cell, rocks, new int[]{cell});
				return true;
			}
		}
		if (lastRain || Random.Int(2) == 0) {
			prime(Skill.BREATH, 3, cell, new int[0], breathArea(cell));
		} else {
			rain(cell);
		}
		return true;
	}

	private int[] breathArea(int cell) {
		Ballistica axis = new Ballistica(pos, cell, Ballistica.WONT_STOP);
		ConeAOE cone = new ConeAOE(axis, Math.max(6f, Dungeon.level.trueDistance(pos, cell)), 60f,
				Ballistica.STOP_TARGET | Ballistica.STOP_SOLID);
		cone.cells.add(cell);
		cone.cells.removeIf(c -> c == pos || !Dungeon.level.insideMap(c)
				|| Dungeon.level.solid[c] || !connected(pos, c));
		return cells(cone.cells);
	}

	@Override
	protected void prime(Skill skill, int turns, int cell, int[] sources, int[] cells) {
		// 石雨被打断也记为用过，不能连续用易伤蓄力跳过每个阶段。
		lastRain = skill == Skill.ROCKS || skill == Skill.METEORS;
		super.prime(skill, turns, cell, sources, cells);
	}

	private void rain(int cell) {
		int count = 10 + 5 * rank();
		ArrayList<Integer> pool = square(cell, 4, true);
		pool.remove((Integer) cell);
		pool.remove((Integer) pos);
		Random.shuffle(pool);
		// 至少保留一格相邻、可走的空地，不把预警排成无解的死角。
		for (int i = 0; i < pool.size(); i++) {
			int next = pool.get(i);
			if (Dungeon.level.adjacent(cell, next) && Dungeon.level.passable[next] && Actor.findChar(next) == null) {
				pool.remove(i);
				break;
			}
		}
		pool.add(0, cell);
		int[] centers = cells(pool.subList(0, Math.min(count, pool.size())));
		prime(Skill.ROCKS, 3, cell, centers, centers);
	}

	private int[] boulders(int to) {
		ArrayList<Integer> rocks = new ArrayList<>();
		for (int i = 0; i < Dungeon.level.length(); i++) {
			if (fieldOfView[i] && Dungeon.level.map[i] == Terrain.MINE_BOULDER
					&& new Ballistica(i, to, Ballistica.PROJECTILE).collisionPos == to) rocks.add(i);
		}
		rocks.sort((a, b) -> Float.compare(Dungeon.level.trueDistance(a, to), Dungeon.level.trueDistance(b, to)));
		return cells(rocks.subList(0, Math.min(rank() + 1, rocks.size())));
	}

	@Override
	protected TargetedCell warning(int cell, BooleanSupplier valid) {
		DragonEffects.Sign sign;
		switch (pending) {
			case AWAKEN: sign = DragonEffects.Sign.WAKE; break;
			case BURROW: sign = DragonEffects.Sign.TUNNEL; break;
			case THROW: sign = DragonEffects.Sign.STONE; break;
			case BREATH:
				Level level = Dungeon.level;
				return DragonEffects.warning(cell, () -> valid.getAsBoolean() && !level.water[cell],
						cell == aim ? DragonEffects.Sign.FLAME : DragonEffects.Sign.SMOKE, pos, aim);
			case ROCKS: sign = DragonEffects.Sign.CRACK; break;
			case METEORS:
				sign = DragonEffects.Sign.HEAT;
				for (int p : points) if (p == cell) sign = DragonEffects.Sign.METEOR;
				break;
			default: return super.warning(cell, valid);
		}
		return DragonEffects.warning(cell, valid, sign, pos, aim);
	}

	@Override
	protected void release(Skill skill) {
		Buff.prolong(this, Recovery.class, 3f);
		switch (skill) {
			case AWAKEN:
				excavate(pos, 2);
				DragonEffects.awaken(sprite, pos);
				pursue = true;
				for (Char ch : victims()) {
					strike(ch, combatRoll(15, 30), skill);
					pushAway(ch, 2);
				}
				break;
			case BURROW:
				burrow();
				break;
			case THROW:
				for (int source : points) {
					if (isActive() && Dungeon.level.map[source] == Terrain.MINE_BOULDER) throwStone(source);
				}
				break;
			case BREATH:
				breathe();
				break;
			case METEORS: // 旧档中已经预警的陨石结算一次，不再生成新的陨石。
			case ROCKS:
				boolean fire = skill == Skill.METEORS;
				boolean strong = cores() >= 8;
				BossSprite.rainEffects(sprite, points, fire);
				if (!fire && Dungeon.level instanceof DragonBossLevel) ((DragonBossLevel) Dungeon.level).rockfall(points);
				for (Char ch : victims()) {
					int damage = fire ? combatRoll(15, 25) : strong ? combatRoll(9, 18) : combatRoll(6, 12);
					strike(ch, damage, skill);
					if (!ch.isActive()) continue;
					if (fire) DragonBreath.ignite(ch, 8);
					else Buff.prolong(ch, Paralysis.class, 3f);
				}
				break;
			default:
				break;
		}
	}

	private void breathe() {
		DragonEffects.breath(sprite, pos, aim, Dungeon.level.water[aim]);
		// 先按预告区域分摊总量。蓄力时泼下的水只扑灭对应格，不把火量挤到旁边。
		int total = cores() >= 6 ? 750 : 500;
		for (int i = 0; i < area.length; i++) {
			int cell = area[i];
			if (Dungeon.level.water[cell] || Dungeon.level.solid[cell] || !connected(pos, cell)) continue;
			int amount = total / area.length + (i < total % area.length ? 1 : 0);
			GameScene.add(Blob.seed(cell, amount, DragonBreath.class));
			DragonBreath.ignite(Actor.findChar(cell), 5);
		}
	}

	private void strike(Char ch, int damage, Skill skill) {
		if (ch == Dungeon.hero) Statistics.qualifiedForBossChallengeBadge = false;
		hitTarget(ch, weakened() ? damage / 2 : damage, skill);
	}

	private void excavate(int cell, int radius) {
		if (Dungeon.level instanceof DragonBossLevel) ((DragonBossLevel) Dungeon.level).excavate(cell, radius);
	}

	private boolean rock(int cell) {
		return Dungeon.level instanceof DragonBossLevel && ((DragonBossLevel) Dungeon.level).rock(cell);
	}

	@Override
	protected boolean getCloser(int target) {
		if (!(Dungeon.level instanceof DragonBossLevel) || !awake || rooted || target == pos
				|| !Dungeon.level.insideMap(target) || buff(Vertigo.class) != null) return super.getCloser(target);
		Ballistica path = new Ballistica(pos, target, Ballistica.STOP_TARGET);
		int step = path.path.get(1);
		if (Actor.findChar(step) != null || (!rock(step) && !Dungeon.level.passable[step])) {
			return super.getCloser(target);
		}
		excavate(step, 1);
		if (!Dungeon.level.passable[step] || !Dungeon.level.openSpace[step]) return false;
		vertical = step / Dungeon.level.width() != pos / Dungeon.level.width();
		move(step);
		return pos == step;
	}

	@Override
	public void move(int step, boolean travelling) {
		int from = pos;
		super.move(step, travelling);
		if (awake && isActive() && pos != from) excavate(pos, 1);
	}

	private int firstObstacle(Ballistica path) {
		for (int i = 1; i < path.dist; i++) {
			int cell = path.path.get(i);
			if (!Dungeon.level.passable[cell] || Actor.findChar(cell) != null) return i;
		}
		return path.dist;
	}

	private boolean canBurrow(Ballistica path) {
		int stop = firstObstacle(path);
		return stop > 1 || stop == path.dist || rock(path.path.get(stop));
	}

	private void burrow() {
		if (rooted || pos == aim) return;
		// 预警后可能凿开岩壁，也可能有单位走进路径。龙撞上岩壁时才挖开它并停在原岩壁上。
		Ballistica path = new Ballistica(pos, aim, Ballistica.STOP_TARGET);
		int stop = firstObstacle(path);
		if (stop < 1) return;
		boolean crash = stop < path.dist && rock(path.path.get(stop));
		int from = pos, to = path.path.get(crash ? stop : stop - 1);
		if (from == to) return;
		excavate(to, crash ? 2 : 1);
		if (!Dungeon.level.passable[to] || Actor.findChar(to) != null) return;
		move(to, false);
		if (sprite != null && isActive()) {
			DragonEffects.rush(sprite, from, pos, true);
			Actor.add(new Pushing(this, from, pos));
		}
		if (crash && isActive()) {
			GLog.i(Messages.get(this, "crash"));
			damage(DamageInfo.of(combatRoll(10, 20), DamageType.TRUE, this, Skill.BURROW));
		}
	}

	private void throwStone(int source) {
		Level.set(source, Terrain.EMPTY_DECO);
		GameScene.updateMap(source);
		int end = new Ballistica(source, aim, Ballistica.PROJECTILE).collisionPos;
		if (sprite != null && sprite.parent != null && Dungeon.level.heroFOV[end]) {
			((MissileSprite) sprite.parent.recycle(MissileSprite.class)).reset(source, end, new GnollGeomancer.Boulder(), null);
			DragonEffects.impact(sprite, end, false, 0.16f);
		}
		Char ch = Actor.findChar(end);
		if (ch == null || ch.alignment == alignment) return;
		boolean strong = cores() >= 4;
		strike(ch, strong ? combatRoll(9, 18) : combatRoll(6, 12), Skill.THROW);
		if (ch.isActive()) {
			Buff.prolong(ch, Blindness.class, 3f);
			if (strong) Buff.prolong(ch, Vertigo.class, 3f);
		}
	}

	@Override
	public String description() {
		String text = super.description();
		int count = cores();
		if (count > 0) {
			text += "\n\n" + Messages.get(this, "cores", count, count * 3);
		}
		return text;
	}

	@Override
	protected int region() {
		return 2;
	}

	@Override
	protected void finishFight() {
		interruptSkill();
		for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) if (mob instanceof DragonCore) mob.banish();
		Blob breath = Dungeon.level.blobs.get(DragonBreath.class);
		if (breath != null) breath.fullyClear();
		scatterParts();
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("dragon_awake", awake);
		bundle.put("wake_queued", wakeQueued);
		bundle.put("core_alert", coreAlert);
		bundle.put("core_trail", coreTrail);
		bundle.put("dragon_pursue", pursue);
		bundle.put("last_rain", lastRain);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		awake = bundle.getBoolean("dragon_awake");
		super.restoreFromBundle(bundle);
		wakeQueued = bundle.getBoolean("wake_queued");
		pursue = bundle.getBoolean("dragon_pursue");
		lastRain = bundle.getBoolean("last_rain") || pending == Skill.ROCKS || pending == Skill.METEORS;
		if (bundle.contains("core_alert")) coreAlert = bundle.getInt("core_alert");
		if (bundle.contains("core_trail")) coreTrail = bundle.getInt("core_trail");
		for (int i = 0; i <= phase && i < ELEMENTS.length; i++) properties.add(ELEMENTS[i]);
	}
}
