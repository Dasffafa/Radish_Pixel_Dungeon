package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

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
	private int lost;
	private boolean awake;
	private boolean wakeQueued;
	private int coreAlert = -1;
	private int coreTrail = -1;
	private int blockedCell = -1;
	private boolean pursue;
	private boolean lastRain;

	{
		spriteClass = BossSprite.Dragon.class;
		HP = HT = 400;
		defenseSkill = 15;
		baseSpeed = 0.9f;
		EXP = 30;
		properties.add(Property.LARGE);
		properties.addAll(Arrays.asList(ELEMENTS));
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
		return super.canAttack(victim) || (distance(victim) == 2 && cores() > 0 && connected(pos, victim.pos));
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
		prime(Skill.AWAKEN, 2, pos, new int[0], blasts(new int[]{pos}, 2));
		Buff.affect(this, Heartbeat.class).start();
		if (sprite != null) sprite.idle();
	}

	private class Slumber extends Sleeping {
		@Override
		public boolean act(boolean seen, boolean justAlerted) {
			if (awake) return super.act(seen, justAlerted);
			if (distance(Dungeon.hero) <= 2) {
				CaveDragon.this.awaken();
				spendChargeTurn();
			} else {
				spendConstant(TICK);
			}
			return true;
		}
	}

	@Override
	public void beckon(int cell) {
		if (awake) super.beckon(cell);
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
	public boolean isImmune(Class effect) {
		// 未开战时，狂乱和恐惧都不能让巨龙跳过巢穴的苏醒预警。
		if (!awake && (Amok.class.isAssignableFrom(effect) || Terror.class.isAssignableFrom(effect))) return true;
		return super.isImmune(effect);
	}

	@Override
	protected boolean act() {
		if (!awake) state = SLEEPING;
		if (state != HUNTING) {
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
	protected void changePhase(int previous) {
		for (int p = previous; p < phase; p++) {
			ArrayList<Integer> left = new ArrayList<>();
			for (int i = 0; i < ELEMENTS.length; i++) if ((lost & (1 << i)) == 0) left.add(i);
			if (left.isEmpty()) break;
			int index = Random.element(left);
			lost |= 1 << index;
			properties.remove(ELEMENTS[index]);
			DragonEffects.breakScales(sprite, pos, index);
			GLog.p(Messages.get(this, "lost_" + index));
		}
		pursue = true;
		Buff.prolong(this, Stunned.class, 3f);
	}

	// 破防后的三个回合是攻击窗口，普通麻痹遇到伤害有概率提前解除。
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
		if (!isActive() || !awake) return false;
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
			if (count == 8 && ++ticks >= 10) {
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
			ticks = bundle.getInt("ticks");
		}
	}

	public static class Recovery extends Timer {}

	void alertCore(Char attacker, int core) {
		// 龙核传来受击时的位置。隔墙也能预警落石，但不会跟踪已经离开的攻击者。
		if (!awake) {
			awaken();
			wakeQueued = true;
			enemy = null;
		}
		int cell = attacker == null || !Dungeon.level.insideMap(attacker.pos) ? core : attacker.pos;
		// 离开视野后只追到声音传来的位置。后续受击可更新追击目标，但不改变已经标出的落石。
		if (state == WANDERING || state == HUNTING) {
			state = HUNTING;
			target = cell;
			// 同一阵落石期间继续敲击只刷新声源，不能让下一轮石雨挤占追击和普攻。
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
		rain(cell, false);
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
		if (firstObstacle(path) != path.dist) return false;
		coreTrail = -1;
		prime(Skill.BURROW, 1, target, new int[0], cells(path.subPath(1, path.dist)));
		return true;
	}

	@Override
	protected boolean prepare(Char victim) {
		// 刚苏醒或刚挣脱麻痹，优先近身。追击只移动，下次行动才按普通近战判定。
		if (pursue) {
			pursue = false;
			if (canAttack(victim)) return false;
			if (!rooted && !weakened() && distance(victim) <= 5 && swoop(victim.pos)) return true;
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
		int move = Random.Int(lastRain ? 2 : 4);
		if (move == 0) {
			int[] rocks = boulders(cell);
			if (rocks.length > 0) {
				prime(Skill.THROW, 1, cell, rocks, new int[]{cell});
				return true;
			}
			move = lastRain ? 1 : Random.IntRange(1, 3);
		}
		if (move == 1) {
			prime(Skill.BREATH, 3, cell, new int[0], blasts(new int[]{cell}, 1));
		} else {
			rain(cell, move == 2);
		}
		return true;
	}

	private boolean swoop(int cell) {
		Ballistica path = new Ballistica(pos, cell, Ballistica.STOP_TARGET);
		if (path.dist < 2 || firstObstacle(path) != path.dist) return false;
		int from = pos;
		int to = path.path.get(path.dist - 1);
		move(to, false);
		if (pos == from) return false;
		if (sprite != null && isActive()) {
			sprite.turnTo(from, cell);
			DragonEffects.rush(sprite, from, pos, false);
			Actor.add(new Pushing(this, from, pos));
		}
		if (isActive()) Buff.prolong(this, Recovery.class, 2f);
		return true;
	}

	@Override
	protected void prime(Skill skill, int turns, int cell, int[] sources, int[] cells) {
		// 石雨被打断也记为用过，不能连续用易伤蓄力跳过每个阶段。
		lastRain = skill == Skill.ROCKS || skill == Skill.METEORS;
		super.prime(skill, turns, cell, sources, cells);
	}

	private void rain(int cell, boolean fire) {
		int count = fire ? new int[]{3, 5, 8}[rank()] : 5 * (1 + rank());
		ArrayList<Integer> pool = square(cell, fire ? 4 : 3);
		pool.remove((Integer) cell);
		Random.shuffle(pool);
		pool.add(0, cell);
		int[] centers = cells(pool.subList(0, Math.min(count, pool.size())));
		prime(fire ? Skill.METEORS : Skill.ROCKS, 3, cell, centers,
				fire ? blasts(centers, cores() >= 5 ? 2 : 1) : centers);
	}

	private int[] boulders(int to) {
		ArrayList<Integer> rocks = new ArrayList<>();
		for (int i = 0; i < Dungeon.level.length(); i++) {
			if (Dungeon.level.map[i] == Terrain.MINE_BOULDER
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
			case BREATH: sign = cell == aim ? DragonEffects.Sign.FLAME : DragonEffects.Sign.SMOKE; break;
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
				DragonEffects.awaken(sprite, pos);
				pursue = true;
				for (Char ch : victims()) {
					strike(ch, combatRoll(15, 25), skill);
					pushAway(ch, 3);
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
				DragonEffects.breath(sprite, pos, aim, Dungeon.level.water[aim]);
				if (!Dungeon.level.solid[aim] && !Dungeon.level.water[aim]) {
					GameScene.add(Blob.seed(aim, 500, DragonBreath.class));
					DragonBreath.ignite(Actor.findChar(aim), 5);
				}
				break;
			case METEORS:
			case ROCKS:
				boolean fire = skill == Skill.METEORS;
				BossSprite.rainEffects(sprite, points, fire);
				for (Char ch : victims()) {
					strike(ch, fire ? combatRoll(15, 25) : combatRoll(6, 12), skill);
					if (!ch.isActive()) continue;
					if (fire) DragonBreath.ignite(ch, 8);
					else Buff.prolong(ch, Paralysis.class, 2f);
				}
				break;
			default:
				break;
		}
	}

	private void strike(Char ch, int damage, Skill skill) {
		if (ch == Dungeon.hero) Statistics.qualifiedForBossChallengeBadge = false;
		hitTarget(ch, weakened() ? damage / 2 : damage, skill);
	}

	private boolean blocksBurrow(int cell) {
		return !Dungeon.level.passable[cell] || Dungeon.level.solid[cell] || !Dungeon.level.openSpace[cell];
	}

	private int firstObstacle(Ballistica path) {
		for (int i = 1; i < path.dist; i++) {
			int cell = path.path.get(i);
			if (blocksBurrow(cell) || Actor.findChar(cell) != null) return i;
		}
		return path.dist;
	}

	private boolean canBurrow(Ballistica path) {
		int stop = firstObstacle(path);
		if (stop == path.dist) return true;
		int cell = path.path.get(stop);
		if (!blocksBurrow(cell)) return stop > 1;
		// 记住碰撞处而非英雄的位置。横挪一步仍有同一段岩壁挡路时就改用远攻。
		return blockedCell < 0 || Dungeon.level.distance(blockedCell, cell) > 1;
	}

	private void burrow() {
		if (rooted || pos == aim) return;
		// 蓄力期间可能凿开岩壁或有单位走进路径，结算时必须重查。
		Ballistica path = new Ballistica(pos, aim, Ballistica.STOP_TARGET);
		int stop = firstObstacle(path);
		if (stop < 1) return;
		int from = pos, to = path.path.get(stop - 1);
		if (from != to) {
			move(to, false);
			if (sprite != null && isActive()) {
				DragonEffects.rush(sprite, from, pos, true);
				Actor.add(new Pushing(this, from, pos));
			}
		}
		blockedCell = -1;
		if (stop < path.dist && blocksBurrow(path.path.get(stop)) && isActive()) {
			blockedCell = path.path.get(stop);
			GLog.i(Messages.get(this, "crash"));
			damage(DamageInfo.of(combatRoll(10, 20), DamageType.PHYSICAL_NO_ARMOR, this, Skill.BURROW));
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
		boolean strong = cores() >= 3;
		strike(ch, strong ? combatRoll(9, 18) : combatRoll(6, 12), Skill.THROW);
		if (ch.isActive()) {
			Buff.prolong(ch, Blindness.class, 3f);
			if (strong) Buff.prolong(ch, Vertigo.class, 3f);
		}
	}

	@Override
	public String description() {
		String text = super.description();
		if (Dungeon.level != null && Dungeon.level.mobs.contains(this) && cores() > 0) {
			text += "\n\n" + Messages.get(this, "cores");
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
		bundle.put("lost_elements", lost);
		bundle.put("core_alert", coreAlert);
		bundle.put("core_trail", coreTrail);
		bundle.put("blocked_cell", blockedCell);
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
		lost = bundle.getInt("lost_elements");
		if (bundle.contains("core_alert")) coreAlert = bundle.getInt("core_alert");
		if (bundle.contains("core_trail")) coreTrail = bundle.getInt("core_trail");
		if (bundle.contains("blocked_cell")) {
			blockedCell = bundle.getInt("blocked_cell");
		} else if (bundle.contains("blocked_aim") && bundle.getInt("blocked_aim") >= 0) {
			// 旧档只记瞄准点。巨龙撞停时紧挨障碍物，用停下的位置兼容旧记录。
			blockedCell = pos;
		}
		for (int i = 0; i < ELEMENTS.length; i++) {
			if ((lost & (1 << i)) != 0) properties.remove(ELEMENTS[i]);
		}
	}
}
