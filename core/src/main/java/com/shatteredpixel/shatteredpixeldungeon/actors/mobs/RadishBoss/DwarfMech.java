package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

import java.util.function.BooleanSupplier;
import java.util.LinkedHashSet;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.watabou.utils.PathFinder;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.watabou.noosa.audio.Sample;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.Chains;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.events.HeroLevelUpEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.HitCheckEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.BossSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class DwarfMech extends ChargingBoss {

	private int bursts;
	private boolean firing;
	private boolean hooking;
	private boolean guaranteedCrit;

	{
		spriteClass = BossSprite.Mech.class;
		HP = HT = 1000;
		EXP = 40;
		defenseSkill = 26;
		properties.add(Property.INORGANIC);
	}

	public boolean exposed() {
		return buff(Exposed.class) != null;
	}

	public boolean raging() {
		return buff(Overdrive.class) != null;
	}

	@Override
	public String[] baseStats() {
		return new String[]{"20-35", "0-15", raging() ? "10" : "30"};
	}

	@Override
	public int attackSkill(Char victim) {
		if (hooking) return Math.max(0, distance(victim) - 1) * 5;
		return raging() ? 10 : 30;
	}

	@Override
	public int damageRoll() {
		return firing ? combatRoll(6, 12) : combatRoll(20, 35);
	}

	@Override
	public int drRoll() {
		return super.drRoll() + combatRoll(0, 15);
	}

	@Override
	public float speed() {
		return super.speed() * (raging() ? 1.5f : 1f);
	}

	@Override
	public float attackDelay() {
		return super.attackDelay() * (raging() ? 0.5f : 1f);
	}

	@Override
	protected boolean canAttack(Char victim) {
		return super.canAttack(victim) || (raging() && distance(victim) == 2 && connected(pos, victim.pos));
	}

	@Override
	protected float critSkill() {
		return guaranteedCrit ? 100f : super.critSkill();
	}

	@Override
	protected float critDamage() {
		return Math.min(critDamageCap(), super.critDamage() + 0.2f * buffs(Calibration.class).size());
	}

	@Override
	public boolean attack(Char victim, float dmgMulti, float dmgBonus, float accMulti) {
		guaranteedCrit = false;
		boolean vent = raging();
		try {
			boolean hit = super.attack(victim, dmgMulti, dmgBonus, accMulti);
			if (vent && !firing && isActive()) spray();
			return hit;
		} finally {
			guaranteedCrit = false;
		}
	}

	@Override
	public int attackProc(Char victim, int damage) {
		if (victim.isActive()) {
			Buff.affect(victim, Shredded.class).loss += 1 + rank();
			// 每发命中各自计时，只保留一个可见的校准图标。
			Buff.append(this, Calibration.class, 3f);
			Buff.prolong(this, LockOn.class, 3f);
		}
		return super.attackProc(victim, damage);
	}

	// 在护甲、属性修正之后扣闪避，同时读取本击实际闪避。绝对闪避仍交给原命中流程处理。
	@SubscribeEvent(event = HitCheckEvent.class, priority = -100)
	public static void applyEvasionLoss(HitCheckEvent event) {
		Shredded debuff = event.getDefender().buff(Shredded.class);
		if (debuff != null && event.getEvasion() < Char.INFINITE_EVASION) {
			event.setEvasion(Math.max(0, event.getEvasion() - debuff.loss));
		}
		if (event.getAttacker() instanceof DwarfMech) {
			((DwarfMech) event.getAttacker()).guaranteedCrit = event.getEvasion() <= 0;
		}
	}

	@SubscribeEvent(event = HeroLevelUpEvent.class, priority = 0)
	public static void removeEvasionLoss(HeroLevelUpEvent event) {
		Buff.detach(event.getHero(), Shredded.class);
	}

	public static class Shredded extends Buff {
		private int loss;

		{
			type = buffType.NEGATIVE;
			announced = true;
		}

		@Override
		public String icon() {
			return BuffIndicator.MECH_SHRED;
		}

		@Override
		public String iconTextDisplay() {
			return "-" + loss;
		}

		@Override
		public String desc() {
			return Messages.get(this, "desc", loss);
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("evasion_loss", loss);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			loss = bundle.getInt("evasion_loss");
		}
	}

	private void spray() {
		int cell = pos;
		if (Dungeon.level.solid[pos]) {
			// 王座不能容纳气体。向英雄一侧的空格排气，避免下一回合整团消失。
			int best = Integer.MAX_VALUE;
			for (int c : square(pos, 1)) {
				int d = Dungeon.level.distance(c, Dungeon.hero.pos);
				if (d < best) {
					cell = c;
					best = d;
				}
			}
		}
		GameScene.add(Blob.seed(cell, 100, ToxicGas.class));
	}

	private boolean hazard(DamageInfo info) {
		Object source = info.getSource();
		Class<?> type = source instanceof Class ? (Class<?>) source : source.getClass();
		return Blob.class.isAssignableFrom(type) || Trap.class.isAssignableFrom(type)
				|| Bomb.class.isAssignableFrom(type) || info.getType().isDoT() || info.getType() == DamageType.FALL
				|| (source instanceof Buff && ((Buff) source).type == Buff.buffType.NEGATIVE);
	}

	@Override
	public void damage(DamageInfo info) {
		DwarfKing.checkThroneChallenge(info);
		boolean environmental = hazard(info);
		boolean vulnerable = exposed();
		int health = HP + shielding();
		super.damage(info);
		if (isActive() && environmental && !vulnerable && !exposed()
				&& HP + shielding() < health && buff(ShieldCooldown.class) == null) shield();
	}

	@Override
	public float finalMultiply(int damage, DamageInfo info) {
		return exposed() && hazard(info) ? 2f : 1f;
	}

	private void shield() {
		Buff.prolong(this, ShieldCooldown.class, 20f);
		PotionOfCleansing.cleanse(this, 5f);
		Buff.prolong(this, BlobImmunity.class, 5f);
		Buff.affect(this, Barrier.class).incShieldAndShow(50);
		GLog.w(Messages.get(this, "shield"));
	}

	@Override
	protected void changePhase(int previous) {
		Buff.detach(this, BombCooldown.class);
		Buff.detach(this, Overdrive.class);
		Buff.detach(this, BlobImmunity.class);
		Buff.detach(this, PotionOfCleansing.Cleanse.class);
		properties.remove(Property.INORGANIC);
		Buff.prolong(this, Exposed.class, 3f);
		if (sprite != null) sprite.idle();
		Sample.INSTANCE.play(Assets.Sounds.UNLOCK);
		GLog.p(Messages.get(this, "expose"));
	}

	public static class Exposed extends Paralysis {
		{
			type = buffType.NEUTRAL;
			announced = false;
			// 破甲的那一击已经花掉了玩家的行动。第三回合同刻先允许玩家出手，再合上驾驶舱。
			actPriority = HERO_PRIO - 1;
		}

		@Override
		public void onPreShieldDamage(int dmg, int hpBefore, DamageInfo info) {
		}

		@Override
		public void fx(boolean on) {
			// 驾驶舱有独立动画，停机期间仍需显示操作员。
		}

		@Override
		public String icon() {
			return BuffIndicator.PARALYSIS;
		}

		@Override
		public boolean act() {
			DwarfMech mech = (DwarfMech) target;
			detach();
			if (mech.isActive()) {
				mech.properties.add(Property.INORGANIC);
				mech.shield();
				int duration = 5 + 5 * mech.phase;
				Buff.prolong(mech, Overdrive.class, duration);
				if (mech.sprite != null) mech.sprite.idle();
				GLog.w(Messages.get(mech, "enraged", duration));
			}
			return true;
		}
	}

	public static class Overdrive extends Timer {
		@Override
		public String icon() {
			return BuffIndicator.FURY;
		}
	}

	public static class Calibration extends Timer {}

	public static class LockOn extends Timer {
		@Override
		public String desc() {
			if (target == null) return Messages.get(this, "journal_desc");
			int bonus = Math.round(100 * (target.baseCritDamage() - target.rawCritDamage()));
			return Messages.get(this, "desc", bonus, dispTurns(cooldown()));
		}

		@Override
		public String icon() {
			return BuffIndicator.UPGRADE;
		}
	}

	public static class GunCooldown extends Timer {}
	public static class ShellCooldown extends Timer {}
	public static class ShieldCooldown extends Timer {}
	public static class BombCooldown extends Timer {}
	public static class HookCooldown extends Timer {}

	@Override
	protected boolean prepare(Char victim) {
		if (distance(victim) > 3 && buff(HookCooldown.class) == null && clearHook(victim)) {
			hook(victim);
			return true;
		}
		if (buff(BombCooldown.class) == null && placeBombs(victim.pos)) return true;
		if (buff(GunCooldown.class) == null) {
			bursts = 3;
			Buff.prolong(this, GunCooldown.class, 9f);
			aimGun(victim.pos);
			return true;
		}
		if (buff(ShellCooldown.class) == null) {
			Buff.prolong(this, ShellCooldown.class, 15f);
			Sample.INSTANCE.play(Assets.Sounds.CHARGEUP);
			aimShell(shellCenter(victim.pos));
			return true;
		}
		return false;
	}

	private void aimShell(int center) {
		// 落点可以是最外圈墙格，震波只覆盖紧邻的非实心格，无需从墙外构建弹道。
		prime(Skill.SHELL, 1, center, new int[0], cells(square(center, 1)));
	}

	private int shellCenter(int target) {
		return target + PathFinder.NEIGHBOURS9[Random.Int(9)];
	}

	// 抽取弹着点时保留墙和雕像的格子，靠墙时也不增加正中脚下的概率。
	private int[] gunCenters(int target) {
		int[] centers = new int[rank() + 2];
		ArrayList<Integer> neighbors = new ArrayList<>();
		for (int offset : PathFinder.NEIGHBOURS8) neighbors.add(target + offset);
		int i = 0;
		if (Random.Float() < 0.7f) centers[i++] = target;
		while (i < centers.length) centers[i++] = neighbors.remove(Random.Int(neighbors.size()));
		return centers;
	}

	private void aimGun(int target) {
		aim = target;
		points = gunCenters(target);
		LinkedHashSet<Integer> cells = new LinkedHashSet<>();
		for (int center : points) {
			if (!Dungeon.level.solid[center]) cells.add(center);
			for (int offset : PathFinder.NEIGHBOURS4) {
				int cell = center + offset;
				if (Dungeon.level.insideMap(cell) && !Dungeon.level.solid[cell]) cells.add(cell);
			}
		}
		area = cells(cells);
		if (bursts == 3) prime(Skill.GUN, 1, aim, points, area);
		else {
			repeat(Skill.GUN);
			if (inArea(Dungeon.hero.pos)) Dungeon.hero.interrupt();
		}
	}

	private boolean covers(int center, int cell) {
		return center == cell || Math.abs(cell - center) == 1 || Math.abs(cell - center) == Dungeon.level.width();
	}

	@Override
	protected TargetedCell warning(int cell, BooleanSupplier valid) {
		TargetedCell marker = super.warning(cell, valid);
		if (pending == Skill.GUN) {
			int hits = 0;
			for (int center : points) if (covers(center, cell)) hits++;
			if (hits > 1) {
				marker.hardlight(0xFF2020);
				marker.alpha(1f);
			}
		}
		return marker;
	}

	// 钩爪把目标拉到机甲身前。闪光弹最远可波及三格，落点不安全时改用其他招式。
	private boolean clearHook(Char victim) {
		if (new Ballistica(pos, victim.pos, Ballistica.PROJECTILE).collisionPos != victim.pos) return false;
		Ballistica pull = new Ballistica(victim.pos, pos, Ballistica.PROJECTILE);
		if (pull.collisionPos != pos || pull.dist < 2) return false;
		int landing = pull.path.get(pull.dist-1);
		for (Mob mob : Dungeon.level.mobs) {
			if (mob instanceof PrimedBomb && mob.isActive() && Dungeon.level.distance(mob.pos, landing) <= 3) return false;
		}
		return true;
	}

	private void hook(Char victim) {
		Buff.prolong(this, HookCooldown.class, 10f);
		if (sprite != null && sprite.parent != null && (sprite.visible || Dungeon.level.heroFOV[victim.pos])) {
			Sample.INSTANCE.play(Assets.Sounds.CHAINS);
			sprite.parent.add(new Chains(pos, victim.pos, Effects.Type.CHAIN, null));
		}
		hooking = true;
		try {
			if (Char.hit(this, victim, false)) {
				Ballistica ray = new Ballistica(victim.pos, pos, Ballistica.PROJECTILE);
				WandOfBlastWave.throwChar(victim, ray, ray.dist, false, false, this);
				if (victim == Dungeon.hero) GLog.w(Messages.get(this, "hook"));
			}
		} finally {
			hooking = guaranteedCrit = false;
		}
	}

	private boolean placeBombs(int center) {
		ArrayList<Integer> places = square(center, 3);
		places.removeIf(c -> (Dungeon.level instanceof CityBossLevel.Mech && !((CityBossLevel.Mech) Dungeon.level).insideArena(c))
				|| !Dungeon.level.passable[c] || Dungeon.level.pit[c] || Actor.findChar(c) != null
				|| Dungeon.level.getTransition(c) != null);
		if (places.isEmpty()) return false;
		Random.shuffle(places);
		ArrayList<Integer> blasts = new ArrayList<>();
		for (Mob mob : Dungeon.level.mobs) {
			if (mob instanceof PrimedBomb && mob.isActive()) blasts.add(mob.pos);
		}
		int count = 0;
		for (int cell : places) {
			blasts.add(cell);
			if (!canEscape(center, blasts)) {
				blasts.remove(blasts.size() - 1);
				continue;
			}
			PrimedBomb bomb = new PrimedBomb();
			bomb.pos = cell;
			GameScene.add(bomb, TICK);
			if (sprite != null && sprite.parent != null && Dungeon.level.heroFOV[bomb.pos]) {
				((MagicMissile) sprite.parent.recycle(MagicMissile.class)).reset(MagicMissile.EARTH, pos, bomb.pos, null);
			}
			if (++count == 1 + rank()) break;
		}
		if (count == 0) return false;
		Buff.prolong(this, BombCooldown.class, 20f);
		Sample.INSTANCE.play(Assets.Sounds.TRAP);
		GLog.w(Messages.get(this, "bombs", count));
		return true;
	}

	// 引信四回合。选落点时留一条三步内能走出的路，不能把炸弹本身当作通路。
	private boolean canEscape(int center, ArrayList<Integer> bombs) {
		boolean[] visited = new boolean[Dungeon.level.length()];
		visited[center] = true;
		ArrayList<Integer> queue = new ArrayList<>();
		queue.add(center);
		int index = 0;
		for (int step = 0; step < 3; step++) {
			int end = queue.size();
			while (index < end) {
				int from = queue.get(index++);
				for (int offset : PathFinder.NEIGHBOURS8) {
					int cell = from + offset;
					if (!Dungeon.level.insideMap(cell) || visited[cell]) continue;
					visited[cell] = true;
					if (!Dungeon.level.passable[cell] || Dungeon.level.pit[cell]
							|| Actor.findChar(cell) != null || bombs.contains(cell)) continue;
					boolean safe = true;
					for (int bomb : bombs) {
						if (Dungeon.level.distance(bomb, cell) <= 2) {
							safe = false;
							break;
						}
					}
					if (safe) return true;
					queue.add(cell);
				}
			}
		}
		return false;
	}

	@Override
	protected void release(Skill skill) {
		if (skill == Skill.GUN) {
			shoot();
		} else if (skill == Skill.SHELL) {
			Sample.INSTANCE.play(Assets.Sounds.BLAST);
			if (Dungeon.level.heroFOV[aim]) {
				CellEmitter.center(aim).burst(BlastParticle.FACTORY, 16);
			}
			for (int cell : area) {
				Char ch = Actor.findChar(cell);
				if (ch instanceof PrimedBomb) ((PrimedBomb) ch).detonate();
			}
			if (!isActive()) return;
			if (raging()) spray();
			for (Char ch : victims()) {
				hitTarget(ch, combatRoll(12, 36), skill);
				if (!ch.isActive() || !isActive()) continue;
				if (ch.pos == aim) pushAway(ch, 3);
				else {
					// 从受击者所在格沿冲击方向延长，外墙落点本身不能当作弹道起点。
					Ballistica ray = new Ballistica(ch.pos, ch.pos + (ch.pos - aim), Ballistica.MAGIC_BOLT);
					WandOfBlastWave.throwChar(ch, ray, 3, false, false, this);
				}
			}
		}
	}

	private void shoot() {
		int stage = phase;
		// 旧存档只有一处预警，照原先的十字和发数结算这轮。
		boolean legacy = points.length == 0;
		int shots = legacy ? rank() + 2 : points.length;
		firing = true;
		try {
			for (int i = 0; i < shots && isActive() && phase == stage; i++) {
				int center = legacy ? aim : points[i];
				ArrayList<Char> targets = new ArrayList<>();
				for (int cell : area) {
					if (!legacy && !covers(center, cell)) continue;
					Char ch = Actor.findChar(cell);
					if (ch != null && ch.isActive() && (ch.alignment != alignment || ch instanceof PrimedBomb)) targets.add(ch);
				}
				if (sprite != null && sprite.parent != null && Dungeon.level.heroFOV[center] && pos != center) {
					BossSprite.tracer(sprite, center, i);
				}
				if (legacy && !targets.isEmpty()) attack(targets.get(i % targets.size()));
				else for (Char ch : targets) {
					if (!isActive() || phase != stage) break;
					if (ch.isActive()) attack(ch);
				}
				// 狂暴按弹数排气，不能因一个十字内站了多个目标重复排气。
				if (isActive() && phase == stage && raging()) spray();
			}
		} finally {
			firing = false;
		}
		// 反伤或控制中断本轮时不追射。目标隐身时只能围绕上次看见的位置重新瞄准。
		if (isActive() && phase == stage && state == HUNTING && --bursts > 0) {
			aimGun(enemySeen && enemy != null && enemy.isActive() && enemy.invisible == 0 ? enemy.pos : aim);
		}
	}

	@Override
	protected int region() {
		return 3;
	}

	@Override
	protected void finishFight() {
		interruptSkill();
		for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) if (m instanceof PrimedBomb) m.banish();
		int cell = Dungeon.level.solid[pos] ? pos + Dungeon.level.width() : pos;
		Dungeon.level.drop(new KingsCrown(), cell).sprite.drop(pos);
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("bursts", bursts);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		bursts = bundle.getInt("bursts");
		if (exposed()) properties.remove(Property.INORGANIC);
	}
}
