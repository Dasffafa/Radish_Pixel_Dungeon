package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ConeAOE;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DragonOrb;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.MetalShard;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.watabou.utils.PathFinder;
import java.util.ArrayDeque;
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
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StormCloud;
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
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;

public class CaveDragon extends ChargingBoss {

	private static final Property[] ELEMENTS = {Property.FIERY, Property.ACIDIC, Property.ELECTRIC, Property.ICY};
	private boolean awake;
	private boolean wakeQueued;
	private int coreAlert = -1;
	private int coreTrail = -1;
	private boolean pursue;
	private boolean lastRain;
	private int rewardedPhase;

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
	public void hitSound(float pitch) {
		Sample.INSTANCE.play(Assets.Sounds.HIT_SLASH, 0.86f, pitch * 0.78f);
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
		lastStep = pos;
		state = HUNTING;
		enemy = Dungeon.hero;
		target = enemy.pos;
		engage();
		prime(Skill.AWAKEN, 2, pos, new int[0], cells(square(pos, 2, true)));
		clearWakeControl();
		Buff.affect(this, Heartbeat.class).start();
		if (sprite != null) sprite.idle();
	}

	// 沉睡时就可能身处麻痹气体中。苏醒时解除已有的外部控制。
	private void clearWakeControl() {
		for (Paralysis effect : buffs(Paralysis.class)) {
			if (pending == Skill.PHASE || !(effect instanceof Stunned)) effect.detach();
		}
		Buff.detach(this, Frost.class);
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
		// 远程攻击在玩家行动内就会触发预警。巨龙首次行动不能立即扣掉一回合。
		if (!wakeQueued || (pending != Skill.AWAKEN && pending != Skill.PHASE)) return false;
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
		// 旧档可能在预警与冰冻并存时保存。解冻要访问当前层，等进场后再处理。
		if ((pending == Skill.AWAKEN || pending == Skill.PHASE) && paralysed > 0) clearWakeControl();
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

	private boolean summoningRocks() {
		return pending == Skill.ROCKS || pending == Skill.METEORS;
	}

	@Override
	public float finalMultiply(int damage, DamageInfo info) {
		return summoningRocks() ? 1.33f : 1f;
	}

	private static final int FULL_DAMAGE = 75;

	@Override
	public int onAllCalculationFinished(int damage, DamageInfo info) {
		return AttackBundle.limitLikeSlime(this, info, damage, FULL_DAMAGE);
	}

	@Override
	protected boolean reachedPhase(int current) {
		return 4L * HP < (3L - current) * HT;
	}

	@Override
	protected void changePhase(int previous) {
		Level level = Dungeon.level;
		boolean extending = pending == Skill.PHASE;
		LinkedHashSet<Integer> rocks = new LinkedHashSet<>();
		if (extending) for (int cell : points) rocks.add(cell);
		boolean[] visible = new boolean[level.length()];
		level.updateFieldOfView(this, visible);
		ArrayList<Integer> possible = new ArrayList<>();
		for (int cell = 0; cell < visible.length; cell++) {
			if (!visible[cell] || level.distance(pos, cell) <= 2 || rocks.contains(cell)) continue;
			if (!level.passable[cell] && !rock(cell)) continue;
			if (level instanceof DragonBossLevel && ((DragonBossLevel) level).nearStairs(cell)) continue;
			if (level.findMob(cell) instanceof DragonCore) continue;
			possible.add(cell);
		}
		Random.shuffle(possible);
		// 贴着岩壁时也能震碎视野内的岩石。
		int escape = escapeCell(possible, Dungeon.hero.pos);
		for (int cell : possible) {
			if (rocks.size() >= 20 + 10 * phase) break;
			if (cell != escape && (!extending || cell != Dungeon.hero.pos)) rocks.add(cell);
		}
		ArrayList<Integer> marked = square(pos, 2, true);
		marked.addAll(rocks);
		if (extending) {
			// 不撤销旧落点，也不重置剩余回合。
			points = cells(rocks);
			area = cells(marked);
			showWarning();
			return;
		}
		state = HUNTING;
		pursue = false;
		coreAlert = -1;
		// 冲刺撞墙或普攻遭反伤时，这次动作已经计时，不再空等一次。
		wakeQueued = !isCurrentActor();
		prime(Skill.PHASE, 2, pos, cells(rocks), cells(marked));
		clearWakeControl();
	}

	private void shatterScales() {
		// 先锁定命中单位和原来的击退路线，避免新龙核或落石挡住本次击退。
		int[] rocks = points;
		ArrayList<Char> close = new ArrayList<>();
		ArrayList<Char> distant = new ArrayList<>();
		HashSet<Integer> reserved = new HashSet<>();
		for (Char ch : victims()) {
			if (distance(ch) <= 2) {
				close.add(ch);
				Ballistica path = pushPath(pos, ch.pos);
				if (path != null && path.dist > 0) reserved.addAll(path.subPath(1, Math.min(5, path.dist)));
			} else {
				distant.add(ch);
			}
		}
		boolean strong = cores() >= 8;
		DragonEffects.awaken(sprite, pos);
		int amount = 0;
		for (int p = rewardedPhase + 1; p <= phase; p++) {
			properties.add(ELEMENTS[p]);
			DragonEffects.breakScales(sprite, pos, p);
			GLog.w(Messages.get(this, "gain_" + p));
			amount += p == 1 ? 2 : 3;
		}
		rewardedPhase = phase;
		summonCores(amount, reserved);
		pursue = true;
		for (Char ch : close) strike(ch, combatRoll(15, 30), Skill.PHASE);
		if (!isActive()) return;
		rainHits(rocks, distant, false, strong, reserved);
		for (Char ch : close) pushAway(ch, 5);
	}

	private void summonCores(int count, HashSet<Integer> reserved) {
		Level level = Dungeon.level;
		boolean[] visible = new boolean[level.length()];
		level.updateFieldOfView(this, visible);
		ArrayList<Integer> possible = new ArrayList<>();
		for (int cell = 0; cell < visible.length; cell++) {
			if (visible[cell] && level.passable[cell] && !level.pit[cell] && !reserved.contains(cell)
					&& Actor.findChar(cell) == null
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

	// 宝珠造成的麻痹不能被后续伤害提前解除。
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
		// 宝珠仍能削弱正在破鳞的巨龙，但不会中断或拖延这次蓄力。
		if (pending != Skill.PHASE) {
			interruptSkill();
			pursue = false;
			Buff.prolong(this, Stunned.class, 1f);
		}
		Buff.prolong(this, Drained.class, 5f);
		return true;
	}

	static int healingPerTurn(int count) {
		return count * (Dungeon.isChallenged(Challenges.DAMAGE_NO) ? 1 : 3);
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
			if (dragon.HP > 0 && dragon.heal(healingPerTurn(count), false) > 0) {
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
			coreAlert = summoningRocks() || pending == Skill.PHASE ? -1 : cell;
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
				prime(Skill.THROW, 1, cell, rocks, stonePaths(rocks, cell));
				return true;
			}
			if (!lastRain) {
				rain(cell);
				return true;
			}
		}
		if (lastRain || Random.Int(2) == 0) {
			prime(Skill.BREATH, 2, cell, new int[0], breathArea(cell));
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
		lastRain = skill == Skill.ROCKS || skill == Skill.METEORS || skill == Skill.PHASE;
		super.prime(skill, turns, cell, sources, cells);
	}

	// 给目标留一条退路，优先选没有火焰水、龙息和陷阱的相邻格。
	private static int escapeCell(ArrayList<Integer> candidates, int target) {
		Level level = Dungeon.level;
		int escape = -1;
		for (int cell : candidates) {
			if (!level.adjacent(target, cell) || !level.passable[cell] || Actor.findChar(cell) != null) continue;
			escape = cell;
			if (level.traps.get(cell) == null && Blob.volumeAt(cell, DragonBreath.FireWater.class) == 0
					&& Blob.volumeAt(cell, DragonBreath.class) == 0) break;
		}
		return escape;
	}

	private void rain(int cell) {
		int count = 10 + 5 * rank();
		ArrayList<Integer> pool = square(cell, 4, true);
		pool.remove((Integer) cell);
		pool.remove((Integer) pos);
		Random.shuffle(pool);
		Level level = Dungeon.level;
		pool.remove((Integer) escapeCell(pool, cell));
		// 已打乱的候选按距离稳定分区，贴边不足时才用外围补齐。
		pool.sort(java.util.Comparator.comparingInt(p -> level.distance(cell, p) <= 2 ? 0 : 1));
		pool.add(0, cell);
		int[] centers = cells(pool.subList(0, Math.min(count, pool.size())));
		prime(Skill.ROCKS, 2, cell, centers, centers);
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

	private int[] stonePaths(int[] rocks, int target) {
		// 瞄准时已检查过拦截。预警画到原定落点，实际出手时再检查途中走入的角色。
		LinkedHashSet<Integer> marked = new LinkedHashSet<>();
		for (int rock : rocks) {
			Ballistica ray = new Ballistica(rock, target, Ballistica.STOP_TARGET);
			marked.addAll(ray.subPath(0, ray.dist));
		}
		return cells(marked);
	}

	@Override
	public void updateSpriteState() {
		// 旧档只保存了飞石落点，待关卡就绪后再按原来的石块和目标补齐路径。
		if (pending == Skill.THROW && area.length == 1 && points.length > 0 && Dungeon.level != null) {
			area = stonePaths(points, aim);
		}
		super.updateSpriteState();
	}

	@Override
	protected TargetedCell warning(int cell, BooleanSupplier valid) {
		DragonEffects.Sign sign;
		switch (pending) {
			case PHASE:
				sign = Dungeon.level.distance(pos, cell) <= 2 ? DragonEffects.Sign.WAKE : DragonEffects.Sign.CRACK;
				break;
			case AWAKEN: sign = DragonEffects.Sign.WAKE; break;
			case BURROW:
				return DragonEffects.warning(cell, valid, DragonEffects.Sign.TUNNEL, pos, aim,
						() -> tunnelWarning(cell) ? warningTurns() : -1);
			case THROW:
				TargetedCell stone = DragonEffects.warning(cell, valid, DragonEffects.Sign.STONE, pos, aim, this::warningTurns);
				if (cell != aim) stone.alpha(0.65f);
				return stone;
			case BREATH:
				sign = cell == aim ? DragonEffects.Sign.FLAME : DragonEffects.Sign.SMOKE;
				break;
			case ROCKS: sign = DragonEffects.Sign.CRACK; break;
			case METEORS:
				sign = DragonEffects.Sign.HEAT;
				for (int p : points) if (p == cell) sign = DragonEffects.Sign.METEOR;
				break;
			default: return super.warning(cell, valid);
		}
		return DragonEffects.warning(cell, valid, sign, pos, aim, this::warningTurns);
	}

	@Override
	protected void release(Skill skill) {
		// 只让普通招式的间隔浮动，苏醒和破鳞后的反击窗口不变。
		int turns = skill == Skill.AWAKEN || skill == Skill.PHASE ? 3 : Random.NormalIntRange(2, 4);
		Buff.prolong(this, Recovery.class, turns);
		switch (skill) {
			case PHASE:
				shatterScales();
				break;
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
				boolean visible = false;
				for (int source : points) {
					if (isActive() && Dungeon.level.map[source] == Terrain.MINE_BOULDER) visible |= throwStone(source);
				}
				if (visible) Sample.INSTANCE.playDelayed(Assets.Sounds.HIT_CRUSH, 0.16f, 0.78f, 0.76f);
				break;
			case BREATH:
				breathe();
				break;
			case METEORS: // 旧档中已经预警的陨石结算一次，不再生成新的陨石。
			case ROCKS:
				rainHits(points, victims(), skill == Skill.METEORS, cores() >= 8, new HashSet<>());
				break;
			default:
				break;
		}
	}

	private void rainHits(int[] rocks, ArrayList<Char> targets, boolean fire, boolean strong, HashSet<Integer> reserved) {
		BossSprite.rainEffects(sprite, rocks, fire);
		if (!fire && Dungeon.level instanceof DragonBossLevel) {
			int[] terrain = reserved.isEmpty() ? rocks : Arrays.stream(rocks).filter(c -> !reserved.contains(c)).toArray();
			((DragonBossLevel)Dungeon.level).rockfall(terrain);
		}
		for (Char ch : targets) {
			if (!isActive()) break;
			int damage = fire ? combatRoll(15, 25) : strong ? combatRoll(18, 36) : combatRoll(12, 24);
			strike(ch, damage, fire ? Skill.METEORS : Skill.ROCKS);
			if (!ch.isActive()) continue;
			if (fire) DragonBreath.ignite(ch, 8);
			else Buff.prolong(ch, Paralysis.class, 3f);
		}
	}

	private void breathe() {
		DragonEffects.breath(sprite, pos, aim, Blob.volumeAt(aim, StormCloud.class) > 0);
		// 按预告区域分摊总量。水面也会被覆盖，仍在下雨的格子除外。
		int total = cores() >= 6 ? 750 : 500;
		DragonBreath cloud = null;
		LinkedHashSet<Char> targets = new LinkedHashSet<>();
		for (int i = 0; i < area.length; i++) {
			int cell = area[i];
			if (Dungeon.level.solid[cell] || !connected(pos, cell) || Blob.volumeAt(cell, StormCloud.class) > 0) continue;
			int amount = total / area.length + (i < total % area.length ? 1 : 0);
			cloud = Blob.seed(cell, amount, DragonBreath.class);
			GameScene.add(cloud);
			Char target = Actor.findChar(cell);
			if (target != null) targets.add(target);
		}
		// 注册到行动队列后再对齐时钟。被雨水完全挡住的吐息不影响已有火云。
		if (cloud != null) {
			cloud.startSpreadTimer();
			for (Char target : targets) cloud.hit(target);
		}
	}

	private void strike(Char ch, int damage, Skill skill) {
		if (ch == Dungeon.hero) Statistics.qualifiedForBossChallengeBadge = false;
		hitTarget(ch, weakened() ? damage / 2 : damage, skill);
	}

	private void excavate(int cell, int radius) {
		if (Dungeon.level instanceof DragonBossLevel && ((DragonBossLevel) Dungeon.level).excavate(cell, radius)) {
			Sample.INSTANCE.play(Assets.Sounds.ROCKS, 0.56f, 1.1f);
		}
	}

	private boolean rock(int cell) {
		return Dungeon.level instanceof DragonBossLevel && ((DragonBossLevel) Dungeon.level).rock(cell);
	}

	@Override
	protected boolean getCloser(int target) {
		// 沿用普通追击的路径缓存。目标只移动一格时，保留原路线，调整末端。
		if (super.getCloser(target)) return true;
		if (!(Dungeon.level instanceof DragonBossLevel) || !awake || rooted || target == pos
				|| !Dungeon.level.insideMap(target) || buff(Vertigo.class) != null) return false;
		// 大型生物走不通的矿道仍能破岩通过。冲刺单独按预警的直线处理。
		int step = new Ballistica(pos, target, Ballistica.STOP_TARGET).path.get(1);
		if (Actor.findChar(step) != null || (!rock(step) && !Dungeon.level.passable[step])) return false;
		path = null;
		excavate(step, 1);
		if (!Dungeon.level.passable[step] || !Dungeon.level.openSpace[step]) return false;
		vertical = step / Dungeon.level.width() != pos / Dungeon.level.width();
		move(step);
		return pos == step;
	}

	@Override
	public void move(int step, boolean travelling) {
		if (!travelling) path = null;
		super.move(step, travelling);
	}

	private int lastStep;

	// 追击、突进与直接改变位置的击退都经过占格。重复占格和读档不再触发。
	public void onStep() {
		if (!awake || !isActive() || pos == lastStep || !(Dungeon.level instanceof DragonBossLevel)) return;
		lastStep = pos;
		excavate(pos, 1);
		DragonBossLevel level = (DragonBossLevel) Dungeon.level;
		boolean[] visible = new boolean[level.length()];
		level.updateFieldOfView(this, visible);
		ArrayList<Integer> candidates = new ArrayList<>();
		for (int cell = 0; cell < visible.length; cell++) {
			if (visible[cell] && cell != pos && !level.nearStairs(cell)
					&& (level.passable[cell] || level.rock(cell)) && !(level.findMob(cell) instanceof DragonCore)) {
				candidates.add(cell);
			}
		}
		for (StepRocks previous : buffs(StepRocks.class)) {
			for (int cell : previous.rocks) candidates.remove((Integer) cell);
		}
		Random.shuffle(candidates);
		if (candidates.size() > 3) candidates.remove((Integer) escapeCell(candidates, Dungeon.hero.pos));
		if (candidates.isEmpty()) return;
		StepRocks step = new StepRocks();
		step.rocks = cells(candidates.subList(0, Math.min(3, candidates.size())));
		if (step.attachTo(this)) {
			step.start();
			for (int cell : step.rocks) if (cell == Dungeon.hero.pos) Dungeon.hero.interrupt();
		}
	}

	// 移动落石与主动蓄力各自计时。突进撞墙后立刻转阶段也要保留原来的落点。
	public static class StepRocks extends Buff {
		private int[] rocks = new int[0];
		private volatile int generation;

		private void start() {
			// 与主动技能相同，长动作尚未结束时至少留出一次操作机会。
			spend(warningDelay(TICK));
			postpone(Dungeon.hero.cooldown());
		}

		@Override
		public void fx(boolean on) {
			int id = ++generation;
			if (!on || target.sprite == null || target.sprite.parent == null) return;
			Level level = Dungeon.level;
			BooleanSupplier valid = () -> generation == id && Dungeon.level == level && target.isActive()
					&& level.mobs.contains(target);
			for (int cell : rocks) {
				if (!level.insideMap(cell)) continue;
				TargetedCell mark = DragonEffects.warning(cell, valid, DragonEffects.Sign.CRACK, target.pos, cell, () -> 1);
				mark.visible = false;
				target.sprite.parent.addToBack(mark);
			}
		}

		@Override
		public boolean act() {
			CaveDragon dragon = (CaveDragon) target;
			detach();
			if (!dragon.isActive() || !Dungeon.level.mobs.contains(dragon)) return true;
			ArrayList<Char> victims = new ArrayList<>();
			for (int cell : rocks) {
				Char ch = Actor.findChar(cell);
				if (ch != null && ch.alignment != dragon.alignment && ch.isActive()) victims.add(ch);
			}
			dragon.rainHits(rocks, victims, false, dragon.cores() >= 8, new HashSet<>());
			return true;
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("rocks", rocks);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			rocks = bundle.getIntArray("rocks");
		}
	}

	// 路径不含起点，末格是瞄准点。出手前挖通岩壁或有人踏入路径时，预警也跟着缩放。
	private int firstObstacle(int[] route) {
		for (int i = 0; i < route.length - 1; i++) {
			int cell = route[i];
			if (!Dungeon.level.passable[cell] || Actor.findChar(cell) != null) return i;
		}
		return route.length - 1;
	}

	private boolean tunnelWarning(int cell) {
		int[] route = area;
		if (rooted || route.length == 0) return false;
		int stop = firstObstacle(route);
		int steps = stop + (stop < route.length - 1 && rock(route[stop]) ? 1 : 0);
		return Dungeon.level.distance(pos, cell) <= steps;
	}

	private boolean canBurrow(Ballistica path) {
		int[] route = cells(path.subPath(1, path.dist));
		return route.length > 0 && (firstObstacle(route) > 0 || rock(route[0]));
	}

	private void burrow() {
		if (rooted || pos == aim) return;
		// 预警后可能凿开岩壁，也可能有单位走进路径。龙撞上岩壁时才挖开它并停在原岩壁上。
		Ballistica path = new Ballistica(pos, aim, Ballistica.STOP_TARGET);
		int[] route = cells(path.subPath(1, path.dist));
		if (route.length == 0) return;
		int stop = firstObstacle(route);
		boolean crash = stop < route.length - 1 && rock(route[stop]);
		if (!crash && stop == 0) return;
		int from = pos, to = route[crash ? stop : stop - 1];
		// 潜地冲刺自带一声撞击，沿途破岩不再叠加移动音效。
		if (Dungeon.level instanceof DragonBossLevel) ((DragonBossLevel) Dungeon.level).excavate(to, crash ? 2 : 1);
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

	private boolean throwStone(int source) {
		Level.set(source, Terrain.EMPTY_DECO);
		GameScene.updateMap(source);
		int end = new Ballistica(source, aim, Ballistica.PROJECTILE).collisionPos;
		boolean visible = sprite != null && sprite.parent != null && Dungeon.level.heroFOV[end];
		if (visible) {
			((MissileSprite) sprite.parent.recycle(MissileSprite.class)).reset(source, end, new GnollGeomancer.Boulder(), null);
			DragonEffects.impact(sprite, end, false, 0.16f);
		}
		Char ch = Actor.findChar(end);
		if (ch == null || ch.alignment == alignment) return visible;
		boolean strong = cores() >= 4;
		strike(ch, strong ? combatRoll(9, 18) : combatRoll(6, 12), Skill.THROW);
		if (ch.isActive()) {
			Buff.prolong(ch, Blindness.class, 3f);
			if (strong) Buff.prolong(ch, Vertigo.class, 3f);
		}
		return visible;
	}

	@Override
	public String description() {
		String text = super.description();
		int count = cores();
		if (Dungeon.level != null && Dungeon.level.mobs.contains(this)) {
			text += "\n\n" + Messages.get(this, "scales", FULL_DAMAGE);
			if (summoningRocks()) text += "\n" + Messages.get(this, "exposed");
		}
		if (count > 0) {
			text += "\n" + Messages.get(this, "cores", count, healingPerTurn(count)) + DragonCore.powers(count);
		}
		return text;
	}

	@Override
	protected int region() {
		return 2;
	}

	@Override
	public void die(Object cause) {
		// 退场会从楼层移除巨龙并清空龙核，须在结算前统计仍提供增幅的数量。
		int activeCores = cores();
		super.die(cause);
		if (activeCores >= 8) Badges.validateDragonCores();
	}

	@Override
	protected void finishFight() {
		interruptSkill();
		for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) if (mob instanceof DragonCore) mob.banish();
		Blob breath = Dungeon.level.blobs.get(DragonBreath.class);
		if (breath != null) breath.fullyClear();
		Blob pools = Dungeon.level.blobs.get(DragonBreath.FireWater.class);
		if (pools != null) pools.fullyClear();
		dropChest();
	}

	private void dropChest() {
		Level level = Dungeon.level;
		// 龙脚下可能有玩家的背包或先前掉落的宝珠，只在连通空地放箱。
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		boolean[] seen = new boolean[level.length()];
		queue.add(pos);
		seen[pos] = true;
		int dest = -1;
		while (!queue.isEmpty()) {
			int cell = queue.remove();
			if (level.passable[cell] && !level.pit[cell] && level.heaps.get(cell) == null
					&& level.plants.get(cell) == null && level.traps.get(cell) == null && level.getTransition(cell) == null
					&& Actor.findChar(cell) == null) {
				dest = cell;
				break;
			}
			for (int offset : PathFinder.NEIGHBOURS8) {
				int next = cell + offset;
				if (level.insideMap(next) && !seen[next] && level.passable[next] && !level.pit[next]) {
					seen[next] = true;
					queue.add(next);
				}
			}
		}
		// 无空地时沿用普通掉落，不把已有物品封进箱里。
		int cell = dest < 0 ? pos : dest;
		Heap chest = level.drop(new MetalShard().quantity(Random.chances(new float[]{6, 3, 1}) + 2), cell);
		chest.drop(new DragonOrb().quantity(Random.IntRange(1, 3)));
		if (dest >= 0) chest.type = Heap.Type.CHEST;
		chest.sprite.link();
		chest.sprite.drop(pos);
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
		bundle.put("dragon_rewarded", rewardedPhase);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		awake = bundle.getBoolean("dragon_awake");
		super.restoreFromBundle(bundle);
		lastStep = pos;
		wakeQueued = bundle.getBoolean("wake_queued");
		pursue = bundle.getBoolean("dragon_pursue");
		// 旧版破鳞时立即获得属性和龙核，读档不能重复发放。
		rewardedPhase = bundle.contains("dragon_rewarded") ? bundle.getInt("dragon_rewarded") : phase;
		lastRain = bundle.getBoolean("last_rain") || summoningRocks() || pending == Skill.PHASE;
		if (bundle.contains("core_alert")) coreAlert = bundle.getInt("core_alert");
		if (bundle.contains("core_trail")) coreTrail = bundle.getInt("core_trail");
		for (int i = 0; i <= rewardedPhase && i < ELEMENTS.length; i++) properties.add(ELEMENTS[i]);
	}
}
