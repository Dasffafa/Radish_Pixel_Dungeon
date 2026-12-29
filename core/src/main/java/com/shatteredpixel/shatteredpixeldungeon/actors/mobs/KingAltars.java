package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing.KingDamager;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Artillerist;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.ClusteredSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.RoyalGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.ShieldMage;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SacrificialParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.WeakHashMap;

// 只复用献祭之火的粒子。普通祭坛的标记、额外刷怪、地标和奖励都不属于王座战。
public class KingAltars extends Blob {

	private static final int DURATION = 50;
	private static final int RADIUS = 2;
	private static final int NONE = 0, STRIP = 1, FLESH = 2;

	private int owner;
	private int turns, cooldown, sacrifices;
	private int pendingBones, pendingClusters;
	private volatile int warning;
	boolean clearing;
	private final HashSet<Integer> crystalClaims = new HashSet<>();
	private final Set<Mob> counted = Collections.newSetFromMap(new WeakHashMap<>());

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("king", owner);
		bundle.put("turns", turns);
		bundle.put("cooldown", cooldown);
		bundle.put("warning", warning);
		bundle.put("sacrifices", sacrifices);
		bundle.put("bones", pendingBones);
		bundle.put("clusters", pendingClusters);
		int[] claims = new int[crystalClaims.size()];
		int i = 0;
		for (int id : crystalClaims) claims[i++] = id;
		bundle.put("claims", claims);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		owner = bundle.getInt("king");
		turns = volume > 0 ? bundle.getInt("turns") : 0;
		cooldown = bundle.getInt("cooldown");
		warning = turns > 0 ? bundle.getInt("warning") : NONE;
		sacrifices = bundle.getInt("sacrifices");
		pendingBones = bundle.getInt("bones");
		pendingClusters = bundle.getInt("clusters");
		if (bundle.contains("claims")) {
			for (int id : bundle.getIntArray("claims")) crystalClaims.add(id);
		}
	}

	@Override
	public void use(BlobEmitter emitter) {
		super.use(emitter);
		emitter.pour(SacrificialParticle.FACTORY, 0.16f);
	}

	@Override
	public String tileDesc() {
		String text = Messages.get(this, "desc", turns, sacrifices);
		if (warning != NONE) text += "\n\n" + Messages.get(this, warning == STRIP ? "strip" : "flesh");
		return text;
	}

	static KingAltars of(DwarfKing king) {
		if (!(Dungeon.level instanceof CityBossLevel) || Dungeon.level.blobs == null
				|| !Dungeon.level.mobs.contains(king)) return null;
		KingAltars fire = (KingAltars) Dungeon.level.blobs.get(KingAltars.class);
		return fire != null && fire.owner == king.id() ? fire : null;
	}

	static boolean cast(DwarfKing king) {
		if (!(Dungeon.level instanceof CityBossLevel) || Dungeon.level instanceof CityBossLevel.Mech
				|| !Dungeon.level.mobs.contains(king)) return false;
		KingAltars fire = of(king);
		if (king.paralysed > 0 || king.state == king.SLEEPING || king.state == king.PASSIVE
				|| king.buff(Amok.class) != null || king.buff(Terror.class) != null || king.buff(Dread.class) != null) {
			if (fire != null) fire.warning = NONE;
			return false;
		}
		if (fire == null) {
			fire = new KingAltars();
			fire.owner = king.id();
			Dungeon.level.blobs.put(KingAltars.class, fire);
			GameScene.add(fire);
		}
		if (fire.turns == 0) {
			if (!fire.place(king)) return false;
			king.aiWait(TICK);
			return true;
		}
		if (fire.cooldown > 0) return false;

		if (fire.warning != NONE) {
			int spell = fire.warning;
			fire.warning = NONE;
			if (!fire.resolve(spell)) return false;
			fire.cooldown = king.ritualCooldown();
			king.aiWait(TICK);
			return true;
		}

		// 开始蓄力和出手时都重新检查，玩家可以带走同伴或在受肉前削减骷髅。
		if (fire.turns <= Math.max(1, Math.ceil(Dungeon.hero.cooldown()))) return false;
		if (!fire.targets(STRIP).isEmpty()) fire.warning = STRIP;
		else {
			ArrayList<Mob> skeletons = fire.targets(FLESH);
			if (skeletons.size() <= 3) return false;
			fire.warning = FLESH;
			for (Mob skeleton : skeletons) {
				if (Dungeon.level.heroFOV[skeleton.pos]) CellEmitter.get(skeleton.pos).burst(SacrificialParticle.FACTORY, 8);
			}
		}
		GLog.w(Messages.get(fire, fire.warning == STRIP ? "strip" : "flesh"));
		fire.showWarning(king);
		Dungeon.hero.interrupt();
		king.spendWarningTurn();
		return true;
	}

	void showWarning(DwarfKing king) {
		if (warning == STRIP) {
			ArrayList<Integer> cells = new ArrayList<>();
			for (int i = 0; i < cur.length; i++) if (cur[i] > 0) cells.add(i);
			king.showWarningCells(cells, () -> warning == STRIP);
		} else if (warning == FLESH && king.sprite != null) {
			king.sprite.showStatus(CharSprite.WARNING, Messages.get(this, "flesh_title"));
		}
	}

	// 只枚举王座厅内可达的中心，成对比较而非先贪心选第一片。平手时尽量多覆盖地面。
	private boolean place(DwarfKing king) {
		Level level = Dungeon.level;
		boolean[] floor = new boolean[level.length()];
		ArrayList<Integer> cells = new ArrayList<>();
		cells.add(king.pos);
		floor[king.pos] = true;
		for (int i = 0; i < cells.size(); i++) {
			for (int d : PathFinder.NEIGHBOURS8) {
				int next = cells.get(i) + d;
				if (level.insideMap(next) && !floor[next] && level.passable[next]
						&& !level.pit[next] && !level.solid[next] && !level.secret[next]) {
					floor[next] = true;
					cells.add(next);
				}
			}
		}

		int[] score = new int[floor.length];
		int best = -1, first = -1, second = -1;
		for (int i = 0; i < cells.size(); i++) {
			int a = cells.get(i);
			for (int cell : cells) {
				if (level.distance(a, cell) > RADIUS) continue;
				Char ch = Actor.findChar(cell);
				score[a] += ch != null && ch.alignment != Char.Alignment.NEUTRAL ? 100 : 1;
			}
			for (int j = 0; j < i; j++) {
				int b = cells.get(j);
				if (level.distance(a, b) > 2 * RADIUS && score[a] + score[b] > best) {
					first = a;
					second = b;
					best = score[a] + score[b];
				}
			}
		}
		if (second < 0) return false;
		fullyClear();
		for (int cell : cells) {
			if (level.distance(first, cell) <= RADIUS || level.distance(second, cell) <= RADIUS) {
				seed(level, cell, 1);
			}
		}
		turns = DURATION;
		timeToNow();
		spendConstant(TICK);
		GLog.w(Messages.get(this, "ignite"));
		Sample.INSTANCE.play(Assets.Sounds.BURNING);
		return true;
	}

	@Override
	public boolean act() {
		if (!(Actor.findById(owner) instanceof DwarfKing)) {
			clearCourt();
			return true;
		}
		spendConstant(TICK);
		if (cooldown > 0) cooldown--;
		if (turns > 0) {
			// 事件只排队，等当前死亡链和遍历结束再占格，避免链式爆炸命中新生骷髅。
			raiseDead();
			if (--turns == 0) {
				warning = NONE;
				fullyClear();
			}
		}
		return true;
	}

	private static boolean skeleton(Mob mob) {
		return mob instanceof Skeleton || mob instanceof ClusteredSkeleton;
	}

	private static boolean combatant(Mob mob) {
		return mob.alignment != Char.Alignment.NEUTRAL && !(mob instanceof DriedRose.GhostHero)
				&& !mob.properties.contains(Char.Property.BOSS) && !mob.properties.contains(Char.Property.MINIBOSS);
	}

	public static void onDeath(Mob mob) {
		if (!(Dungeon.level instanceof CityBossLevel)) return;
		KingAltars fire = (KingAltars) Dungeon.level.blobs.get(KingAltars.class);
		if (fire == null || fire.clearing || !combatant(mob) || mob.isAlive() || !fire.counted.add(mob)) return;
		if (fire.crystalClaims.remove(mob.id())) DwarfKing.rollFlashCrystal(mob.pos);
		if (fire.turns <= 0 || skeleton(mob)) return;
		fire.pendingBones++;
		if (fire.contains(mob.pos)) fire.sacrifice();
	}

	private boolean contains(int cell) {
		return turns > 0 && cell >= 0 && cell < cur.length && cur[cell] > 0;
	}

	private void sacrifice() {
		if (++sacrifices == 4) {
			sacrifices = 0;
			pendingClusters++;
		}
	}

	private void raiseDead() {
		if (pendingClusters + pendingBones == 0) return;
		ArrayList<Integer> free = new ArrayList<>();
		for (int cell = 0; cell < cur.length; cell++) {
			if (contains(cell) && cell != CityBossLevel.throne && Dungeon.level.passable[cell]
					&& !Dungeon.level.solid[cell] && !Dungeon.level.pit[cell] && !Dungeon.level.secret[cell]
					&& Actor.findChar(cell) == null) free.add(cell);
		}
		// 被占满时把余下的名额留给下一回合，绝不挤掉已有角色。
		while (!free.isEmpty() && pendingClusters + pendingBones > 0) {
			int cell = free.remove(Random.Int(free.size()));
			if (Actor.findChar(cell) != null) continue;
			boolean cluster = pendingClusters > 0;
			if (cluster) pendingClusters--;
			else pendingBones--;
			spawn(cluster ? new BoneHeap() : new Bones(), cell, null);
		}
	}

	private ArrayList<Mob> targets(int spell) {
		ArrayList<Mob> result = new ArrayList<>();
		for (Mob mob : Dungeon.level.mobs) {
			if (!combatant(mob) || !mob.isActive() || mob.isInvulnerable(KingAltars.class)
					|| !Dungeon.level.insideMap(mob.pos) || Actor.findChar(mob.pos) != mob
					|| mob.HP <= 0 && !(mob instanceof ClusteredSkeleton)) continue;
			if (spell == STRIP ? !skeleton(mob) && contains(mob.pos) : skeleton(mob)) {
				result.add(mob);
			}
		}
		return result;
	}

	private boolean resolve(int spell) {
		ArrayList<Mob> targets = targets(spell);
		if (spell == FLESH && targets.size() <= 3) return false;
		boolean changed = false;
		for (Mob old : targets) {
			if (!Dungeon.level.mobs.contains(old) || !old.isActive()) continue;
			int cell = old.pos;
			// 变身不走死亡链。先取下破盾标记，避免放逐旧身体时提前扣盾。
			KingDamager mark = old.buff(KingDamager.class);
			if (mark != null) old.remove(mark);
			old.banish();
			if (Dungeon.level.mobs.contains(old)) {
				if (mark != null) Buff.affect(old, KingDamager.class);
				continue;
			}
			Mob next = spell == STRIP ? new Bones() : incarnate();
			if (crystalClaims.remove(old.id()) || old instanceof DwarfKing.DKGhoul || old instanceof DwarfKing.DKWarlock
					|| old instanceof DwarfKing.DKMonk || old instanceof DwarfKing.DKGolem) {
				crystalClaims.add(next.id());
			}
			if (spell == STRIP) sacrifice();
			spawn(next, cell, mark);
			changed = true;
		}
		if (changed) Sample.INSTANCE.play(Assets.Sounds.BONES);
		return changed;
	}

	private void spawn(Mob mob, int cell, KingDamager mark) {
		mob.pos = cell;
		mob.state = mob.HUNTING;
		GameScene.add(mob, TICK);
		if (mark != null) Buff.affect(mob, KingDamager.class);
		if (Dungeon.level.heroFOV[cell]) CellEmitter.get(cell).burst(SacrificialParticle.FACTORY, 6);
		Dungeon.level.occupyCell(mob);
	}

	private Mob incarnate() {
		switch (Random.Int(5)) {
			case 0: return new Caster();
			case 1: return new Fighter();
			case 2: return new Guard();
			case 3: return new Warden();
			default: return new Gunner();
		}
	}

	static void finish(DwarfKing king) {
		KingAltars fire = of(king);
		if (fire != null) fire.clearCourt();
	}

	private void clearCourt() {
		warning = NONE;
		turns = 0;
		fullyClear();
		Actor.remove(this);
		if (emitter != null) emitter.on = false;
		if (Dungeon.level.blobs.get(KingAltars.class) != this) return;
		Dungeon.level.blobs.remove(KingAltars.class);
		for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (mob instanceof Vessel && mob.alignment == Char.Alignment.ENEMY) mob.banish();
		}
	}

	// 身份随具体类型存档。只转移原爪牙尚未判定的闪晶资格，不生成新的装备或掉落。
	public interface Vessel {}

	private static void bind(Mob mob) {
		mob.properties.add(Char.Property.BOSS_MINION);
		mob.maxLvl = -2;
		mob.EXP = 0;
	}

	public static class Bones extends Skeleton implements Vessel {
		{ bind(this); }
		@Override protected float bonePileChance() { return 0; }
		@Override public void die(Object cause) { if (!banished) super.die(cause); }
	}

	public static class Fragment extends Necromancer.NecroSkeleton implements Vessel {
		{ bind(this); }
		@Override protected float bonePileChance() { return 0; }
		@Override public void die(Object cause) { if (!banished) super.die(cause); }
	}

	public static class BoneHeap extends ClusteredSkeleton implements Vessel {
		{ bind(this); }
		@Override protected void dropBones() {}
		@Override protected Necromancer.NecroSkeleton fragment() { return new Fragment(); }
	}

	public static class Caster extends Warlock implements Vessel { { bind(this); } }
	public static class Fighter extends Monk implements Vessel { { bind(this); } }
	public static class Guard extends RoyalGuard implements Vessel {
		{ bind(this); }
		private boolean conjured = true;

		// 受肉时的武器只用于战斗。玩家后来交给卫兵的武器照常取回。
		@Override
		public Weapon takeWeapon() {
			Weapon weapon = super.takeWeapon();
			if (!conjured) return weapon;
			conjured = false;
			return null;
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("conjured", conjured);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			conjured = bundle.getBoolean("conjured");
		}
	}
	public static class Warden extends ShieldMage implements Vessel { { bind(this); } }
	public static class Gunner extends Artillerist implements Vessel {
		{ bind(this); }
		@Override protected void dropCannon() {}
	}
}
