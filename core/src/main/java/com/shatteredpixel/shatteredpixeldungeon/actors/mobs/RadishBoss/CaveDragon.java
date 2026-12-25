package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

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
	private int blockedAim = -1;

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
			GLog.p(Messages.get(this, "lost_" + index));
		}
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

	void alertCore(int cell) {
		// 龙核传来受击时的位置。隔墙也能预警落石，但不会跟踪已经离开的攻击者。
		if (!awake) {
			awaken();
			wakeQueued = true;
		}
		if (state == WANDERING) state = HUNTING;
		coreAlert = cell;
	}

	@Override
	protected boolean prepareTerrainSkill() {
		if (coreAlert < 0) return false;
		int cell = coreAlert;
		coreAlert = -1;
		if (!Dungeon.level.insideMap(cell) || Dungeon.level.solid[cell]) return false;
		rain(cell, false);
		return true;
	}

	@Override
	protected boolean prepare(Char victim) {
		if (buff(Recovery.class) != null) return false;
		int cell = victim.pos;
		if (cell != blockedAim) blockedAim = -1;
		if (distance(victim) > 5 && !rooted && blockedAim < 0) {
			Ballistica path = new Ballistica(pos, cell, Ballistica.STOP_TARGET);
			prime(Skill.BURROW, 1, cell, new int[0], cells(path.subPath(1, path.dist)));
			return true;
		}
		int move = Random.Int(4);
		if (move == 0) {
			int[] rocks = boulders(cell);
			if (rocks.length > 0) {
				prime(Skill.THROW, 1, cell, rocks, new int[]{cell});
				return true;
			}
			move = Random.IntRange(1, 3);
		}
		if (move == 1) {
			prime(Skill.BREATH, 3, cell, new int[0], blasts(new int[]{cell}, 1));
		} else {
			rain(cell, move == 2);
		}
		return true;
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
	protected void release(Skill skill) {
		Buff.prolong(this, Recovery.class, 3f);
		switch (skill) {
			case AWAKEN:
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

	private void burrow() {
		if (rooted || pos == aim) return;
		Ballistica path = new Ballistica(pos, aim, Ballistica.STOP_TARGET);
		int from = pos, to = pos;
		boolean blocked = false;
		for (int i = 1; i < path.dist; i++) {
			int cell = path.path.get(i);
			if (!Dungeon.level.passable[cell] || Dungeon.level.solid[cell] || !Dungeon.level.openSpace[cell]) {
				blocked = true;
				break;
			}
			if (Actor.findChar(cell) != null) break;
			to = cell;
		}
		if (from != to) {
			move(to, false);
			if (sprite != null) Actor.add(new Pushing(this, from, pos));
		}
		if (blocked && isActive()) {
			// 巨型单位进不去的狭道不重复冲撞同一落点，改用远程技能。
			blockedAim = aim;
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
		bundle.put("blocked_aim", blockedAim);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		awake = bundle.getBoolean("dragon_awake");
		super.restoreFromBundle(bundle);
		wakeQueued = bundle.getBoolean("wake_queued");
		lost = bundle.getInt("lost_elements");
		if (bundle.contains("core_alert")) coreAlert = bundle.getInt("core_alert");
		if (bundle.contains("blocked_aim")) blockedAim = bundle.getInt("blocked_aim");
		for (int i = 0; i < ELEMENTS.length; i++) {
			if ((lost & (1 << i)) != 0) properties.remove(ELEMENTS[i]);
		}
	}
}
