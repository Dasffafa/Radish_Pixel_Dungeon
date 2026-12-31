package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Alchemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.WellWater;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TimeStasis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerRules;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.Chains;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.utils.PointF;
import com.shatteredpixel.shatteredpixeldungeon.events.HeroLevelUpEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.HitCheckEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.MetalPart;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Noisemaker;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SpaceFragment;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.BossSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.Scene;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.function.BooleanSupplier;

public class DwarfMech extends ChargingBoss implements BuffIndicator.PassiveStatus {

	private static final float SHIELD_COOLDOWN = 20f;

	private float lastSkillTime = -1f;
	private volatile ColorBlock lastTracer;
	private int bursts;
	private int gunTarget;
	private HookLine hookLine;
	private BombVolley volley;
	private int volleysWithoutGreen;
	// 按本场战斗保存炼金炸弹、普通炸弹、药剂、种子和零件的回收次数。
	private final int[] salvaged = new int[5];
	MechCannon cannon;
	private boolean firing;
	private boolean hooking;
	private boolean guaranteedCrit;

	{
		spriteClass = BossSprite.Mech.class;
		HP = HT = 1000;
		EXP = 40;
		defenseSkill = 26;
		properties.add(Property.LARGE);
		properties.add(Property.INORGANIC);
		properties.add(Property.HEADLESS);
	}

	@Override
	protected void onAdd() {
		boolean first = firstAdded;
		super.onAdd();
		if (first) {
			// 本体入场后才会把这些计时器加入行动队列。读档不重置冷却。
			Buff.affect(this, HookCooldown.class, 10f);
			Buff.affect(this, ShellCooldown.class, 5f);
			Buff.affect(this, GunCooldown.class, 8f);
		} else if (pending == Skill.GUN) {
			// 旧版在第一次瞄准时就开始计时。
			Buff.detach(this, GunCooldown.class);
		}
		// 旧档没有技能时间，入场后完整观察五回合。
		if (lastSkillTime < 0) recordSkill();
		if (volley != null) Actor.add(volley);
		if (cannon == null && pending == Skill.SHELL) {
			// 旧档由机甲本体计时，用其剩余等待时间补回独立炮弹。
			cannon = new MechCannon(this);
			cannon.time = Math.max(0, cooldown());
			if (points.length == 0) points = new int[]{pos};
		}
		if (cannon != null) Actor.add(cannon);
		syncControls();
	}

	@Override
	protected void onRemove() {
		if (cannon != null) cannon.finish();
		super.onRemove();
	}

	@Override
	public void onMotionComplete() {
		super.onMotionComplete();
		if (cannon != null) cannon.moved();
	}

	public boolean exposed() {
		return buff(Exposed.class) != null;
	}

	public static boolean closedCockpit(Char target) {
		return target instanceof DwarfMech && !((DwarfMech) target).exposed();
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
	public boolean usesRangedAttack(Char target) {
		return firing;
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
		registerHit(victim);
		return super.attackProc(victim, damage);
	}

	private void registerHit(Char victim) {
		if (victim.isActive() && !(victim instanceof PrimedBomb)) {
			Buff.affect(victim, Shredded.class).loss += 1 + rank();
			// 保留每次命中的独立层数，所有层和唯一可见的校准图标一起刷新。
			Buff.append(this, Calibration.class);
			for (Calibration layer : buffs(Calibration.class)) layer.refresh();
			Buff.prolong(this, LockOn.class, Calibration.DURATION);
		}
	}


	// 在护甲、属性修正之后扣闪避，同时读取本击实际闪避。绝对闪避仍交给原命中流程处理。
	@SubscribeEvent(event = HitCheckEvent.class, priority = -100)
	public static void applyEvasionLoss(HitCheckEvent event) {
		event.setEvasion(Shredded.adjust(event.getDefender(), event.getEvasion()));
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

		public static float adjust(Char defender, float evasion) {
			Shredded debuff = defender.buff(Shredded.class);
			return debuff == null || evasion >= Char.INFINITE_EVASION ? evasion : Math.max(0, evasion - debuff.loss);
		}

		{
			type = buffType.NEGATIVE;
			announced = true;
		}

		@Override
		public String icon() {
			return BuffIndicator.MECH_SHRED;
		}

		@Override
		public String desc() {
			return Messages.get(this, "desc", loss);
		}

		@Override
		public String iconTextDisplay() {
			return "-" + loss;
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
				|| info.getType().isDoT() || info.getType() == DamageType.FALL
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

	@Override
	public int onAllCalculationFinished(int damage, DamageInfo info) {
		int lost = (int) (100L * Math.max(0, HT - HP) / Math.max(1, HT));
		int cap = 300 - lost;
		// 同一击的主伤与附伤共用血量上限，上限以内不再二次衰减。
		return AttackBundle.limitDamage(this, info, damage, cap, cap);
	}

	private static boolean disables(Buff effect) {
		return effect instanceof Frost || (effect instanceof Paralysis && !(effect instanceof Exposed))
				|| effect instanceof MagicalSleep || effect instanceof Sleep
				|| effect instanceof Feint.AfterImage.FeintConfusion;
	}

	private boolean disabled() {
		for (Buff effect : buffs()) if (disables(effect)) return true;
		return false;
	}

	@Override
	public boolean add(Buff effect) {
		if (disables(effect) && buff(PotionOfCleansing.Cleanse.class) != null) return false;
		boolean applied = super.add(effect);
		if (applied && !firstAdded && (disables(effect) || effect instanceof TimeStasis)) {
			if (effect instanceof MagicalSleep) interruptSkill();
			syncControls();
		}
		return applied;
	}

	@Override
	public boolean remove(Buff effect) {
		boolean removed = super.remove(effect);
		if (removed && !firstAdded && (disables(effect) || effect instanceof TimeStasis)) syncControls();
		return removed;
	}

	private void syncControls() {
		if (!isActive()) return;
		boolean stopped = disabled();
		Exposed cockpit = buff(Exposed.class);
		if (cockpit != null) cockpit.pause(stopped || buff(TimeStasis.class) != null);
		// 等施加者完成 attachTo（包括麻痹计数和睡眠状态）再给护盾一次行动。
		if (stopped && buff(ShieldCooldown.class) == null) Buff.affect(this, ShieldCooldown.class);
	}

	private void shield() {
		if (pending == Skill.GUN || pending == Skill.HOOK) interruptSkill();
		if (firing) bursts = 0;
		recordSkill();
		// 只推迟本体的下一次行动，检修、引信和护盾冷却仍按原刻度计时。
		spendConstant(TICK);
		Buff.prolong(this, ShieldCooldown.class, SHIELD_COOLDOWN);
		boolean asleep = buff(MagicalSleep.class) != null || buff(Sleep.class) != null;
		Buff.prolong(this, PotionOfCleansing.Cleanse.class, 5f);
		PotionOfCleansing.removeDebuffs(this);
		// 睡眠与佯攻的失神并非都标记为负面状态。
		Buff.detach(this, MagicalSleep.class);
		Buff.detach(this, Sleep.class);
		Buff.detach(this, Feint.AfterImage.FeintConfusion.class);
		if (asleep && state == SLEEPING) state = HUNTING;
		Buff.prolong(this, BlobImmunity.class, 5f);
		Buff.affect(this, Barrier.class).setShieldAndShow(50);
		Sample.INSTANCE.play(Assets.Sounds.CHARGEUP);
		GLog.w(Messages.get(this, "shield"));
	}

	@Override
	protected void changePhase(int previous) {
		Buff.detach(this, BombCooldown.class);
		// 检修中再次破甲会提前开盾。麻痹可能被这一击打破，不能只看当前控制状态。
		// 保留本次检修进度和已有净化，合舱后按最后到达的阶段狂暴。
		if (exposed()) {
			if (buff(PotionOfCleansing.Cleanse.class) == null) shield();
			return;
		}
		Buff.detach(this, Overdrive.class);
		Buff.detach(this, BlobImmunity.class);
		Buff.detach(this, PotionOfCleansing.Cleanse.class);
		properties.remove(Property.INORGANIC);
		properties.remove(Property.HEADLESS);
		Buff.affect(this, Exposed.class).open();
		syncControls();
		if (sprite != null) sprite.idle();
		Sample.INSTANCE.play(Assets.Sounds.UNLOCK);
		GLog.p(Messages.get(this, "expose"));
	}

	public static class Exposed extends Paralysis {
		private float pausedLeft = -1f;

		private void open() {
			pausedLeft = -1f;
			timeToNow();
			spendConstant(3f);
		}

		// 按实际行动时间冻结，包括不足一回合的部分。最后一种控制解除才恢复。
		private void pause(boolean stop) {
			if (stop && pausedLeft < 0) {
				pausedLeft = Math.max(0, cooldown());
				diactivate();
			} else if (!stop && pausedLeft >= 0) {
				timeToNow();
				spendConstant(pausedLeft);
				pausedLeft = -1f;
				resumeSprite();
			}
		}

		@Override
		public float visualcooldown() {
			return pausedLeft < 0 ? super.visualcooldown() : pausedLeft + 1f;
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			if (pausedLeft >= 0) bundle.put("exposed_left", pausedLeft);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			pausedLeft = bundle.contains("exposed_left") ? bundle.getFloat("exposed_left") : -1f;
		}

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
			if (!on && target.paralysed <= 1) resumeSprite();
		}

		// 暴露本身占用一层麻痹计数，不应让已解除的冻结或麻痹继续暂停驾驶舱动画。
		private void resumeSprite() {
			if (target.sprite != null && target.sprite.paused && target.buff(Challenge.SpectatorFreeze.class) == null
					&& Dungeon.hero.buff(TimekeepersHourglass.timeFreeze.class) == null
					&& Dungeon.hero.buff(Swiftthistle.TimeBubble.class) == null) {
				target.sprite.remove(CharSprite.State.PARALYSED);
			}
		}

		@Override
		public String icon() {
			return BuffIndicator.MECH_EXPOSED;
		}

		@Override
		public boolean act() {
			DwarfMech mech = (DwarfMech) target;
			detach();
			if (mech.isActive()) {
				mech.properties.add(Property.INORGANIC);
				mech.properties.add(Property.HEADLESS);
				int duration = 5 + 5 * mech.phase;
				Buff.prolong(mech, Overdrive.class, duration);
				GLog.w(Messages.get(mech, "enraged"));
				mech.shield();
				if (mech.sprite != null) mech.sprite.idle();
			}
			return true;
		}
	}

	public static class Overdrive extends Timer {
		@Override
		public String icon() {
			return BuffIndicator.FURY;
		}

		// 机甲的计时器在玩家之前行动，不能套用普通状态额外显示的一回合。
		@Override
		public String desc() {
			return Messages.get(this, "desc", dispTurns(Math.max(0, cooldown())));
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString((int) Math.ceil(Math.max(0, cooldown())));
		}
	}

	public static class Calibration extends Timer {
		private static final float DURATION = 3f;

		private void refresh() {
			postpone(DURATION);
		}
	}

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

		@Override
		public String iconTextDisplay() {
			return Integer.toString((int)Math.ceil(Math.max(0, cooldown())));
		}
	}

	public static class GunCooldown extends Timer {}
	public static class ShellCooldown extends Timer {}
	// 就绪时并没有冷却状态。只读已有计时器，不让提示本身参与驱散、调度或存档。
	private final ShieldStatus shieldStatus = new ShieldStatus();

	@Override
	public Buff passiveStatus() {
		return shieldStatus;
	}

	@Override
	public Buff priorityBuff() {
		return buff(Overdrive.class);
	}

	private class ShieldStatus extends Buff {
		@Override
		public String icon() {
			return BuffIndicator.ARMOR;
		}

		@Override
		public void tintIcon(Image icon) {
			if (buff(ShieldCooldown.class) == null) icon.hardlight(2f, 1.7f, 0.4f);
			else icon.hardlight(1.4f, 0.9f, 0.4f);
		}

		@Override
		public float iconFadePercent() {
			ShieldCooldown timer = buff(ShieldCooldown.class);
			return timer == null ? 0 : timer.cooldown() / SHIELD_COOLDOWN;
		}

		@Override
		public String name() {
			return Messages.get(this, buff(ShieldCooldown.class) == null ? "name" : "charging");
		}

		@Override
		public String desc() {
			ShieldCooldown timer = buff(ShieldCooldown.class);
			return timer == null ? Messages.get(this, "desc")
					: Messages.get(this, "charging_desc", dispTurns(Math.max(0, timer.cooldown())));
		}
	}

	public static class ShieldCooldown extends Timer {
		@Override
		public boolean act() {
			DwarfMech mech = (DwarfMech) target;
			detach();
			if (mech.isActive() && mech.disabled()) mech.shield();
			return true;
		}
	}
	public static class BombCooldown extends Timer {}
	public static class HookCooldown extends Timer {}

	private void recordSkill() {
		lastSkillTime = Statistics.duration + Actor.now();
	}

	// 勾爪受距离限制，开盾是被动反应。两者实际使用后重新计时，冷却状态不影响投弹。
	private void refreshBombs() {
		if (pending != null || cannon != null || volley != null
				|| Statistics.duration + Actor.now() - lastSkillTime < 5f) return;
		BombCooldown bombs = buff(BombCooldown.class);
		ShellCooldown shell = buff(ShellCooldown.class);
		GunCooldown gun = buff(GunCooldown.class);
		if (bombs == null || bombs.cooldown() <= 0 || shell == null || shell.cooldown() <= 0
				|| gun == null || gun.cooldown() <= 0) return;
		if (!hasHazards()) bombs.detach();
	}

	// 不分来源，只看战场内实际留存的效果，忽略前厅和静态设施。
	private static boolean hasHazards() {
		Level level = Dungeon.level;
		for (Char ch : Actor.chars()) {
			if (ch.isActive() && (ch instanceof PrimedBomb || ch.buff(Noisemaker.Attached.class) != null)
					&& inArena(ch.pos)) return true;
		}
		for (Blob blob : level.blobs.values()) {
			if (blob.volume <= 0 || blob instanceof Alchemy || blob instanceof WellWater) continue;
			for (int cell = 0; cell < blob.cur.length; cell++) {
				if (blob.cur[cell] > 0 && inArena(cell)) return true;
			}
		}
		for (Heap heap : level.heaps.valueList()) {
			if (!inArena(heap.pos)) continue;
			for (Item item : heap.items) {
				if (item instanceof Bomb && ((Bomb) item).fuse != null) return true;
			}
		}
		return false;
	}

	private static boolean inArena(int cell) {
		return !(Dungeon.level instanceof CityBossLevel.Mech) || ((CityBossLevel.Mech) Dungeon.level).insideArena(cell);
	}

	private static final int BASIC_PRIORITY = PrimedBomb.Fuse.PRIORITY - 1;

	void afterFuses() {
		if (cooldown() == 0) actPriority = MechCannon.MECH_ACTION;
	}

	void endCannon(MechCannon finished) {
		if (cannon != finished) return;
		cannon = null;
		// 爆炸触发开盾消耗一回合时，本体可能已经不在当前刻度。
		if (actPriority == MechCannon.MECH_ACTION) actPriority = MOB_PRIO;
	}

	@Override
	protected boolean deferBasicAction() {
		if (actPriority == BASIC_PRIORITY) return false;
		for (Mob mob : Dungeon.level.mobs) {
			if (!(mob instanceof PrimedBomb) || !mob.isActive()) continue;
			PrimedBomb.Fuse fuse = mob.buff(PrimedBomb.Fuse.class);
			if (fuse != null && fuse.cooldown() == 0) {
				// 不花时间，把同一刻的普攻或移动留到所有引信和爆炸之后。
				actPriority = BASIC_PRIORITY;
				return true;
			}
		}
		return false;
	}

	@Override
	protected boolean actAfterTerrain() {
		if (state != HUNTING && deferBasicAction()) return true;
		return super.actAfterTerrain();
	}

	@Override
	protected boolean act() {
		if (actPriority == MechCannon.MECH_ACTION) actPriority = MOB_PRIO;
		if (actPriority != BASIC_PRIORITY) {
			// 等同刻绿弹长草再选新目标或追射。已锁定的勾爪和炮弹仍按原顺序结算。
			if (pending == null || pending == Skill.GUN) {
				for (Mob mob : Dungeon.level.mobs) {
					if (mob instanceof PrimedBomb && ((PrimedBomb) mob).payload() == PrimedBomb.Payload.REGROWTH
							&& ((PrimedBomb) mob).dueAt(time)) {
						afterFuses();
						return true;
					}
				}
			}
			if (pending == Skill.SHELL && cannon != null && cannon.cooldown() > 0) {
				postpone(cannon.cooldown());
				return true;
			}
			refreshBombs();
			boolean done = super.act();
			if (done && pending == Skill.SHELL && sprite != null && sprite.visible && sprite.parent != null) {
				sprite.attack(aim, () -> {
					if (sprite != null && isActive()) sprite.idle();
					next();
				});
				return false;
			}
			return done;
		}
		try {
			// 爆炸可能击杀目标、致盲或打断机甲。重新检查视野和控制，不再选技能或触发地形。
			Dungeon.level.updateFieldOfView(this, fieldOfView);
			return super.actAfterTerrain();
		} finally {
			actPriority = MOB_PRIO;
		}
	}

	@Override
	protected boolean prepare(Char victim) {
		if (actPriority == BASIC_PRIORITY || !prepareWeapon(victim)) return false;
		recordSkill();
		// 攻击起手就结束机甲自己的速行蓟气泡，让英雄有机会避开预警。
		Invisibility.dispel(this);
		return true;
	}

	private boolean prepareWeapon(Char victim) {
		if ((cannon == null || !cannon.airborne()) && buff(BombCooldown.class) == null && placeBombs(victim.pos)) return true;
		if (cannon == null && buff(ShellCooldown.class) == null) {
			int cell = shellCenter(victim.pos);
			if (cell >= 0) {
				Buff.prolong(this, ShellCooldown.class, Random.IntRange(14, 16));
				Sample.INSTANCE.play(Assets.Sounds.MECH_POP);
				aimShell(cell);
				return true;
			}
		}
		if (buff(GunCooldown.class) == null && clearShot(victim.pos)) {
			bursts = 3;
			gunTarget = victim.id();
			aimGun(victim.pos);
			return true;
		}
		if (victim == Dungeon.hero && distance(victim) > 3 && buff(HookCooldown.class) == null
				&& traceHook(victim.pos).caught == victim) {
			Buff.prolong(this, HookCooldown.class, 10f);
			Sample.INSTANCE.play(Assets.Sounds.HIT_PARRY);
			Sample.INSTANCE.playDelayed(Assets.Sounds.HIT_PARRY, 0.3f, 1f, 1f);
			prime(Skill.HOOK, 1, victim.pos, new int[0], new int[0]);
			faceAim();
			return true;
		}
		return false;
	}

	private boolean clearShot(int cell) {
		return cell != pos && !Dungeon.level.solid[cell] && connected(pos, cell);
	}

	private void aimShell(int center) {
		ArrayList<Integer> footprint = square(center, 1, true);
		footprint.removeIf(c -> Dungeon.level.solid[c] && !(Dungeon.level instanceof CityBossLevel.Mech
				&& ((CityBossLevel.Mech) Dungeon.level).statues.contains(c)));
		prime(Skill.SHELL, 1, center, new int[]{pos}, cells(footprint));
		faceAim();
		if (cannon == null) {
			cannon = new MechCannon(this);
			cannon.launch(warningDelay(TICK));
		}
	}

	int shellOrigin() {
		return points.length == 0 ? pos : points[0];
	}

	void endShellWarning() {
		if (pending == Skill.SHELL) super.interruptSkill();
	}

	void onShellImpact() {
		if (raging()) spray();
		Invisibility.dispel(this);
	}

	private void faceAim() {
		if (sprite != null && pending != null && aim >= 0) sprite.turnTo(pos, aim);
	}

	@Override
	public void updateSpriteState() {
		super.updateSpriteState();
		faceAim();
	}

	private int shellCenter(int target) {
		ArrayList<Integer> possible = square(target, 1);
		possible.removeIf(cell -> cell == pos);
		return possible.isEmpty() ? -1 : Random.element(possible);
	}

	// 抽取弹着点时保留墙和雕像的格子，靠墙时也不增加正中脚下的概率。
	private int[] gunCenters(int target) {
		int[] centers = new int[2 + Math.max(0, phase - 1)];
		ArrayList<Integer> neighbors = new ArrayList<>();
		for (int offset : PathFinder.NEIGHBOURS8) neighbors.add(target + offset);
		int i = 0;
		if (Random.Float() < 0.7f) centers[i++] = target;
		while (i < centers.length) centers[i++] = neighbors.remove(Random.Int(neighbors.size()));
		return centers;
	}

	// 预警补全墙和雕像上的十字，伤害仍使用起手时记录的非实心格。
	@Override
	protected int[] warningCells() {
		return pending == Skill.GUN && points.length > 0 ? gunArea(true) : super.warningCells();
	}

	private int[] gunArea(boolean includeSolid) {
		LinkedHashSet<Integer> cells = new LinkedHashSet<>();
		for (int center : points) {
			if (includeSolid || !Dungeon.level.solid[center]) cells.add(center);
			for (int offset : PathFinder.NEIGHBOURS4) {
				int cell = center + offset;
				if (Dungeon.level.insideMap(cell) && (includeSolid || !Dungeon.level.solid[cell])) cells.add(cell);
			}
		}
		return cells(cells);
	}

	private void aimGun(int target) {
		aim = target;
		points = gunCenters(target);
		area = gunArea(false);
		if (bursts == 3) prime(Skill.GUN, 1, aim, points, area);
		else {
			repeat(Skill.GUN);
			if (inArea(Dungeon.hero.pos)) Dungeon.hero.interrupt();
		}
		faceAim();
	}

	private boolean covers(int center, int cell) {
		return center == cell || Math.abs(cell - center) == 1 || Math.abs(cell - center) == Dungeon.level.width();
	}

	private static class Signs {
		static final TextureFilm film = new TextureFilm(Assets.Effects.MECH_SIGNS, 16, 16);
	}

	private void mark(TargetedCell marker, int frame, int cell, BooleanSupplier valid) {
		marker.texture(Assets.Effects.MECH_SIGNS);
		marker.frame(Signs.film.get(frame));
		// 地面预警在角色下面，正踩在箭头上时把符号补画在脚边，不盖住头部。
		Char occupant = Actor.findChar(cell);
		Image sign = new Image(Assets.Effects.MECH_SIGNS, 16 * (frame % 3) + 3, 16 * (frame / 3) + 3, 10, 10) {
			@Override
			public void update() {
				if (!valid.getAsBoolean()) {
					killAndErase();
					return;
				}
				visible = marker.visible && (Dungeon.hero.pos == cell || (occupant != null && occupant.isActive()
						&& occupant.pos == cell && occupant.sprite != null && occupant.sprite.visible));
			}
		};
		sign.x = marker.x + 3;
		sign.y = marker.y + 5;
		sign.hardlight(0xFF9744);
		sign.alpha(0.9f);
		sign.visible = false;
		GameScene.effect(sign);
	}

	@Override
	protected boolean warningVisible(int cell) {
		// 同一轮弹道依次播完。只隐藏下一轮标记，不延后选点或等待动画回调。
		ColorBlock tracer = lastTracer;
		CharSprite shooter = sprite;
		if (pending == Skill.GUN && tracer != null && tracer.alive
				&& shooter != null && shooter.parent != null && tracer.parent == shooter.parent) return false;
		return super.warningVisible(cell);
	}

	@Override
	protected TargetedCell warning(int cell, BooleanSupplier valid) {
		TargetedCell marker = super.warning(cell, valid);
		if (pending == Skill.GUN) {
			int hits = 0;
			for (int center : points) {
				if (covers(center, cell)) hits++;
				if (center == cell) mark(marker, 4, cell, valid);
			}
			if (hits > 1) {
				marker.hardlight(0xFF2020);
				marker.alpha(1f);
			}
		} else if (pending == Skill.SHELL) {
			int w = Dungeon.level.width();
			int step = cell - aim;
			if (cell == aim) {
				Ballistica line = new Ballistica(shellOrigin(), aim, Ballistica.STOP_TARGET);
				if (line.dist > 0) step = line.path.get(1) - shellOrigin();
			}
			int dy = Math.round((float) step / w);
			int dx = step - dy * w;
			int frame = 4 + dy * 3 + dx;
			mark(marker, frame, cell, valid);
			// 视野内保留脚下的预警，迷雾上只补画箭头，不显示格内角色。
			TargetedCell overlay = new TargetedCell(cell, 0xFF542B) {
				@Override
				public void update() {
					if (!valid.getAsBoolean()) killAndErase();
					else visible = !Dungeon.level.heroFOV[cell];
				}
			};
			overlay.texture(Assets.Effects.MECH_SIGNS);
			overlay.frame(Signs.film.get(frame));
			overlay.alpha(0.7f);
			overlay.visible = !Dungeon.level.heroFOV[cell];
			GameScene.effectOverFog(overlay);
		}
		return marker;
	}

	// 勾爪会越过原瞄准点。动画与结算共用这一次射线，命中后才启动位移。
	private static class HookLine {
		int impact;
		int landing;
		Char caught;
		boolean statue;
	}

	private HookLine traceHook() {
		return traceHook(canSeeEnemy(Dungeon.hero) ? Dungeon.hero.pos : aim);
	}

	// 起手要能直达英雄。预警后重新追踪，途中出现的角色或障碍仍能截住勾爪。
	private HookLine traceHook(int target) {
		HookLine line = new HookLine();
		line.impact = line.landing = pos;
		if (target == pos) return line;
		Ballistica ray = new Ballistica(pos, target, Ballistica.WONT_STOP);
		for (int i = 1; i < ray.path.size(); i++) {
			int cell = ray.path.get(i);
			line.impact = cell;
			// 封路后雕像同时有地形和可攻击的实体，勾爪始终沿用地形的移动规则。
			if (Dungeon.level instanceof CityBossLevel.Mech && ((CityBossLevel.Mech) Dungeon.level).statues.contains(cell)) {
				line.statue = true;
				line.landing = ray.path.get(1);
				break;
			}
			Char ch = Actor.findChar(cell);
			if (ch != null && ch.isActive()) {
				line.caught = ch;
				line.landing = ray.path.get(1);
				break;
			}
			if (blocked(cell)) break;
			line.landing = cell;
		}
		return line;
	}

	private boolean blocked(int cell) {
		return Dungeon.level.solid[cell] || (!Dungeon.level.passable[cell] && !Dungeon.level.avoid[cell]);
	}

	@Override
	protected boolean animateSkill(Skill skill, Callback done) {
		if (skill != Skill.HOOK) return super.animateSkill(skill, done);
		hookLine = traceHook();
		if (hookLine.impact == pos || sprite == null || sprite.parent == null) return false;
		Sample.INSTANCE.play(Assets.Sounds.CHAINS);
		sprite.turnTo(pos, hookLine.impact);
		PointF hand = sprite.center();
		hand.x += (sprite.flipHorizontal ? -6 : 6) * sprite.scale.x;
		GameScene.effectOverFog(new Chains(hand, DungeonTilemap.tileCenterToWorld(hookLine.impact), Effects.Type.CHAIN, done));
		return true;
	}

	private void hook() {
		HookLine line = hookLine == null ? traceHook() : hookLine;
		hookLine = null;
		if (line.statue) {
			if (Dungeon.level instanceof CityBossLevel.Mech) {
				((CityBossLevel.Mech) Dungeon.level).statues.pull(line.impact, line.landing);
			}
			return;
		}
		if (line.caught == null) {
			pull(this, line.landing);
			return;
		}
		Char victim = line.caught;
		if (!victim.isActive() || victim.pos != line.impact) return;
		hooking = true;
		try {
			if (Char.hit(this, victim, false)) {
				registerHit(victim);
				if (victim.isActive() && victim.pos == line.impact && isActive()) pull(victim, line.landing);
			} else {
				String verb = victim.defenseVerb();
				if (victim.sprite != null) victim.sprite.showStatus(CharSprite.NEUTRAL, verb);
			}
		} finally {
			hooking = guaranteedCrit = false;
		}
	}

	private void pull(Char ch, int landing) {
		int start = ch.pos;
		if (landing == start || Actor.findChar(landing) != null || blocked(landing)
				|| ch.rooted || Char.hasProp(ch, Property.IMMOVABLE) || SpaceFragment.blocksPassiveDisplacement(ch)
				|| (Char.hasProp(ch, Property.LARGE) && !Dungeon.level.openSpace[landing])) return;
		Actor.add(new Pushing(ch, start, landing, () -> {
			if (!ch.isActive() || ch.pos != start || Actor.findChar(landing) != null) {
				if (ch.sprite != null) ch.sprite.place(ch.pos);
				return;
			}
			ch.pos = landing;
			Dungeon.level.occupyCell(ch);
			if (ch == Dungeon.hero) {
				Dungeon.hero.interrupt();
				Dungeon.observe();
				GameScene.updateFog();
			}
		}));
	}

	void salvage(PrimedBomb bomb) {
		Item item = salvage(bomb.payload(), EngineerRules.isEngineer(Dungeon.hero), Random.Int(10));
		if (item != null) Dungeon.level.drop(item, bomb.pos).sprite.drop();
	}

	// 一枚炸弹只抽一次。某类满额后本次空手，不把概率转给其他物品。
	private Item salvage(PrimedBomb.Payload type, boolean engineer, int roll) {
		if (roll >= (engineer ? 9 : 4)) return null;
		int kind = Math.min(roll, 4);
		if (salvaged[kind] >= (kind == 4 ? 5 : 3)) return null;
		salvaged[kind]++;
		switch (kind) {
			case 0: return Reflection.newInstance(type.bomb);
			case 1: return new Bomb();
			case 2: return Reflection.newInstance(Potion.SeedToPotion.types.get(type.seed));
			case 3: return Reflection.newInstance(type.seed);
			default: return new MetalPart();
		}
	}

	private boolean placeBombs(int center) {
		ArrayList<Integer> targets = bombTargets(center);
		if (targets.isEmpty()) return false;
		PrimedBomb.Payload[] payloads = new PrimedBomb.Payload[targets.size()];
		for (int i = 0; i < payloads.length; i++) payloads[i] = PrimedBomb.rollPayload();
		ensureRegrowth(payloads);
		volley = new BombVolley();
		for (int i = 0; i < payloads.length; i++) volley.airborne.add(new PrimedBomb(targets.get(i), payloads[i]));
		Actor.add(volley);
		Buff.prolong(this, BombCooldown.class, 20f);
		Sample.INSTANCE.play(Assets.Sounds.TRAP);
		return true;
	}

	// 按成功起投的批次计数。第五批仍未抽到绿弹时只换一枚，不改落点。
	private void ensureRegrowth(PrimedBomb.Payload[] payloads) {
		for (PrimedBomb.Payload payload : payloads) {
			if (payload == PrimedBomb.Payload.REGROWTH) {
				volleysWithoutGreen = 0;
				return;
			}
		}
		if (++volleysWithoutGreen >= 5) {
			payloads[Random.Int(payloads.length)] = PrimedBomb.Payload.REGROWTH;
			volleysWithoutGreen = 0;
		}
	}

	private ArrayList<Integer> bombTargets(int target) {
		int center = rank() == 0 ? Dungeon.hero.pos : target;
		ArrayList<Integer> targets = new ArrayList<>();
		ArrayList<Integer> places = square(center, rank() == 0 ? 2 : 3);
		places.removeIf(c -> !inArena(c)
				|| !Dungeon.level.passable[c] || Dungeon.level.pit[c] || Actor.findChar(c) != null
				|| Dungeon.level.getTransition(c) != null);
		if (places.isEmpty()) return targets;
		Random.shuffle(places);
		ArrayList<Integer> blasts = new ArrayList<>();
		for (Mob mob : Dungeon.level.mobs) {
			if (mob instanceof PrimedBomb && mob.isActive()) blasts.add(mob.pos);
		}
		for (int cell : places) {
			blasts.add(cell);
			if (!canEscape(center, blasts)) {
				blasts.remove(blasts.size() - 1);
				continue;
			}
			targets.add(cell);
			if (targets.size() == 1 + rank()) break;
		}
		return targets;
	}

	// 投弹已由机甲花费一回合。独立的动画行动只等这一批落地，不推进游戏时间。
	private class BombVolley extends Actor {
		private final ArrayList<PrimedBomb> airborne = new ArrayList<>();

		{
			actPriority = VFX_PRIO;
		}

		@Override
		protected boolean act() {
			Scene scene = Game.scene();
			Level level = Dungeon.level;
			if (!(scene instanceof GameScene) || !present(level)) {
				finish();
				return true;
			}
			// 飞行使用独立精灵，不受起点和落点的视野限制。落地后由场景判断可见性。
			if (sprite == null || sprite.parent == null) {
				for (PrimedBomb bomb : new ArrayList<>(airborne)) land(level, bomb);
			}
			if (airborne.isEmpty()) {
				finish();
				return true;
			}
			Game.runOnRenderThread(() -> {
				// 重建场景时关卡和行动可能复用，旧回调不能替新场景落弹或交回行动。
				if (Game.scene() != scene || volley != this) return;
				if (Dungeon.level != level || Game.switchingScene()) {
					next();
					return;
				}
				for (PrimedBomb bomb : new ArrayList<>(airborne)) {
					BossSprite.Bomb.launch(bomb, pos, () -> {
						if (Game.scene() != scene || volley != this || !airborne.contains(bomb)) return;
						land(level, bomb);
						if (airborne.isEmpty()) {
							finish();
							next();
						}
					});
				}
			});
			return false;
		}

		private boolean present(Level level) {
			return Dungeon.level == level && DwarfMech.this.isActive() && level.mobs.contains(DwarfMech.this);
		}

		private void land(Level level, PrimedBomb bomb) {
			airborne.remove(bomb);
			if (present(level) && Actor.findChar(bomb.pos) == null && level.passable[bomb.pos] && !level.pit[bomb.pos]) {
				GameScene.add(bomb, TICK);
			}
		}

		private void finish() {
			Actor.remove(this);
			volley = null;
		}

		// 保存时部分炸弹可能已经落地。只重放剩余落点和炉色，已落地的由关卡保存。
		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			int[] cells = new int[airborne.size()];
			for (int i = 0; i < cells.length; i++) {
				PrimedBomb bomb = airborne.get(i);
				cells[i] = bomb.pos;
				bundle.put("type_" + i, bomb.payload());
			}
			bundle.put("cells", cells);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			int[] cells = bundle.getIntArray("cells");
			for (int i = 0; i < cells.length; i++) {
				airborne.add(new PrimedBomb(cells[i], bundle.getEnum("type_" + i, PrimedBomb.Payload.class)));
			}
		}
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
		recordSkill();
		if (skill == Skill.GUN) shoot();
		else if (skill == Skill.HOOK) hook();
		// 预警后仍可能踩到速行蓟，读档时也可能已有一轮待发的扫射。
		if (isActive()) Invisibility.dispel(this);
	}

	// 英雄只按弹着点和十字范围受击，站在弹道上不会替后面的目标挡枪。
	private Char gunBlocker(int cell) {
		Char ch = Actor.findChar(cell);
		return ch != null && ch != Dungeon.hero && ch.isActive() ? ch : null;
	}

	// 预警不考虑挡枪。每发重新读地图与存活角色，上一发击倒的镜像不能继续挡枪。
	private int impact(int center) {
		if (pos == center) return center;
		Ballistica ray = new Ballistica(pos, center, Ballistica.WONT_STOP);
		for (int i = 1; i < ray.path.size(); i++) {
			int cell = ray.path.get(i);
			if (cell == center) break;
			if (blocked(cell) || gunBlocker(cell) != null) return cell;
		}
		return center;
	}

	private void shoot() {
		int stage = phase;
		// 更早的旧档只保存了一处十字。保留其发数，新预警按从上至下、从左至右结算。
		boolean legacy = points.length == 0;
		int[] centers = legacy ? new int[rank() + 2] : points.clone();
		if (legacy) Arrays.fill(centers, aim);
		else Arrays.sort(centers);
		lastTracer = null;
		firing = true;
		try {
			for (int i = 0; i < centers.length && isActive() && phase == stage; i++) {
				int center = centers[i];
				int hit = impact(center);
				if (sprite != null && sprite.parent != null && Dungeon.level.heroFOV[hit] && pos != hit) {
					lastTracer = BossSprite.tracer(sprite, hit, i);
				}
				if (hit != center) {
					Char blocker = gunBlocker(hit);
					if (blocker != null) attack(blocker);
				} else {
					ArrayList<Char> targets = new ArrayList<>();
					for (int cell : area) {
						if (!legacy && !covers(center, cell)) continue;
						Char ch = Actor.findChar(cell);
						if (ch != null && ch.isActive() && (ch.alignment != alignment || ch instanceof PrimedBomb)) targets.add(ch);
					}
					if (legacy && !targets.isEmpty()) attack(targets.get(i % targets.size()));
					else for (Char ch : targets) {
						if (!isActive() || phase != stage) break;
						if (ch.isActive()) attack(ch);
					}
				}
				// 狂暴按弹数排气，不能因一个十字内站了多个目标重复排气。
				if (isActive() && phase == stage && raging()) spray();
			}
		} finally {
			firing = false;
		}
		// 已瞄准的一轮照常发射。追射只跟踪原目标，隐身、离开视野或被地形隔断都会停火。
		Actor original = gunTarget == 0 ? enemy : Actor.findById(gunTarget);
		Char target = original instanceof Char ? (Char) original : null;
		if (isActive() && bursts > 1) Dungeon.level.updateFieldOfView(this, fieldOfView);
		if (isActive() && phase == stage && state == HUNTING && --bursts > 0 && target != null
				&& target.isActive() && canSeeEnemy(target) && clearShot(target.pos)) {
			aimGun(target.pos);
		} else finishGun(stage);
	}

	private void finishGun(int stage) {
		lastTracer = null;
		bursts = gunTarget = 0;
		if (isActive()) Buff.prolong(this, GunCooldown.class, stage == 0 ? 12f : 9f);
	}

	@Override
	protected void interruptSkill() {
		if (pending == Skill.GUN) finishGun(phase);
		if (pending == Skill.SHELL && cannon != null) cannon.finish();
		hookLine = null;
		super.interruptSkill();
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
		if (EngineerRules.isEngineer(Dungeon.hero)) {
			Dungeon.level.drop(new MetalPart().quantity(5), cell).sprite.drop(pos);
		}
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("last_skill_time", lastSkillTime);
		bundle.put("bursts", bursts);
		bundle.put("volleys_without_green", volleysWithoutGreen);
		bundle.put("bomb_salvaged", salvaged);
		if (cannon != null) {
			Bundle shell = new Bundle();
			cannon.storeInBundle(shell);
			bundle.put("mech_shell", shell);
		}
		if (volley != null) {
			Bundle flight = new Bundle();
			volley.storeInBundle(flight);
			bundle.put("bomb_volley", flight);
		}
		if (pending == Skill.GUN) bundle.put("gun_target", gunTarget);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains("last_skill_time")) lastSkillTime = bundle.getFloat("last_skill_time");
		bursts = bundle.getInt("bursts");
		volleysWithoutGreen = bundle.getInt("volleys_without_green");
		if (bundle.contains("bomb_salvaged")) {
			int[] counts = bundle.getIntArray("bomb_salvaged");
			System.arraycopy(counts, 0, salvaged, 0, Math.min(counts.length, salvaged.length));
		}
		if (bundle.contains("mech_shell")) {
			cannon = new MechCannon(this);
			cannon.restoreFromBundle(bundle.getBundle("mech_shell"));
		}
		if (bundle.contains("bomb_volley")) {
			volley = new BombVolley();
			volley.restoreFromBundle(bundle.getBundle("bomb_volley"));
		}
		gunTarget = bundle.getInt("gun_target");
		if (exposed()) {
			properties.remove(Property.INORGANIC);
			properties.remove(Property.HEADLESS);
		}
	}
}
