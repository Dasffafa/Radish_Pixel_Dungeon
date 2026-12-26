package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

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
			if (vent && isActive()) spray();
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
		if (distance(victim) > 3 && buff(HookCooldown.class) == null
				&& new Ballistica(pos, victim.pos, Ballistica.PROJECTILE).collisionPos == victim.pos) {
			hook(victim);
			return true;
		}
		if (buff(BombCooldown.class) == null && placeBombs(victim.pos)) return true;
		if (buff(GunCooldown.class) == null) {
			ArrayList<Integer> cross = new ArrayList<>();
			cross.add(victim.pos);
			int w = Dungeon.level.width();
			for (int offset : new int[]{-w, -1, 1, w}) {
				int c = victim.pos + offset;
				if (Dungeon.level.insideMap(c) && !Dungeon.level.solid[c]) cross.add(c);
			}
			bursts = 3;
			Buff.prolong(this, GunCooldown.class, 9f);
			prime(Skill.GUN, 1, victim.pos, new int[0], cells(cross));
			return true;
		}
		if (buff(ShellCooldown.class) == null) {
			Buff.prolong(this, ShellCooldown.class, 15f);
			// 一回合蓄力，一回合飞行，普通速度能从中心走出两格。
			Sample.INSTANCE.play(Assets.Sounds.CHARGEUP);
			prime(Skill.SHELL, 2, victim.pos, new int[0], blasts(new int[]{victim.pos}, 1));
			return true;
		}
		return false;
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
		int count = Math.min(places.size(), 1 + rank());
		for (int i = 0; i < count; i++) {
			PrimedBomb bomb = new PrimedBomb();
			bomb.pos = places.get(i);
			GameScene.add(bomb, TICK);
			if (sprite != null && sprite.parent != null && Dungeon.level.heroFOV[bomb.pos]) {
				((MagicMissile) sprite.parent.recycle(MagicMissile.class)).reset(MagicMissile.EARTH, pos, bomb.pos, null);
			}
		}
		Buff.prolong(this, BombCooldown.class, 20f);
		Sample.INSTANCE.play(Assets.Sounds.TRAP);
		GLog.w(Messages.get(this, "bombs", count));
		return true;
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
				pushFrom(ch.pos == aim ? pos : aim, ch, 3);
			}
		}
	}

	private void shoot() {
		int stage = phase;
		int shots = rank() + 2;
		firing = true;
		try {
			for (int i = 0; i < shots && isActive() && phase == stage; i++) {
				ArrayList<Char> targets = victims();
				for (int cell : area) {
					Char ch = Actor.findChar(cell);
					if (ch instanceof PrimedBomb && ch.isActive() && !targets.contains(ch)) targets.add(ch);
				}
				Char victim = targets.isEmpty() ? null : targets.get(i % targets.size());
				int cell = victim == null ? area[i % area.length] : victim.pos;
				if (sprite != null && sprite.parent != null && Dungeon.level.heroFOV[cell] && pos != cell) {
					BossSprite.tracer(sprite, cell, i);
				}
				if (victim != null) attack(victim);
				else if (raging()) spray();
			}
		} finally {
			firing = false;
		}
		// 三轮都只向首次锁定的十字开火。反伤可能已打进下一阶段，不能把刚中断的扫射重新排回去。
		if (isActive() && phase == stage && --bursts > 0) repeat(Skill.GUN);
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
