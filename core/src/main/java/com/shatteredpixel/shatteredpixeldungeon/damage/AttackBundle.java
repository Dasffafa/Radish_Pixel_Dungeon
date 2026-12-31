package com.shatteredpixel.shatteredpixeldungeon.damage;

import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModEffects;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.ForceField;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.moonlight.FatedDraw;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.skins.SphereSkin;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.Battlepreist;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.DeadKnight;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.LittleKnight;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Torturer;
import com.shatteredpixel.shatteredpixeldungeon.custom.buffs.AttributeModifier;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfTenacity;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Insight;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Midas;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scythe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

/**
 * 单次普通攻击的完整上下文、构建逻辑与伤害包集合：
 * 负责基础伤害/暴击掷点、主伤害包构建、proc 后处理，
 * 并持有主伤害包（primaryDamage）与附加伤害包（extraDamages），
 * 在 Char.attack() 中按「主包先结 → 附加包依次跟进」的顺序统一结算。
 */
public final class AttackBundle {

	public static final class PendingDamage {
		public final Char target;
		public final DamageInfo info;

		private PendingDamage(Char target, DamageInfo info) {
			this.target = target;
			this.info = info;
		}
	}

	private static final ThreadLocal<AttackBundle> ACTIVE = new ThreadLocal<>();

	public final Char attacker;
	public final Char defender;
	public final Item attackerWeapon;
	public final Item defenderWeapon;
	public final Item defenderArmor;
	public final Preparation preparation;
	public final boolean rangedMobAttack;

	private final DamageInfo primaryDamage;
	private final List<PendingDamage> extraDamages = new ArrayList<>();
	private int effectiveDamage;
	private int primaryDealt;
	private int strikePercent;
	private boolean resolvingProcs;
	private MeleeWeapon launcher;
	private float launcherPower;
	private boolean launcherSpent;
	private boolean usedLongHandle;
	private long incoming;
	private int fullDamage;
	private int ceiling;
	private float goldPerHP;
	private final int initialHP;
	private int hpLost;

	public AttackBundle(Char attacker, Char defender, DamageInfo primaryDamage,
						Item attackerWeapon, Item defenderWeapon, Item defenderArmor,
						Preparation preparation) {
		this.attacker = attacker;
		this.defender = defender;
		initialHP = defender.HP;
		this.primaryDamage = primaryDamage;
		this.attackerWeapon = attackerWeapon;
		this.defenderWeapon = defenderWeapon;
		this.defenderArmor = defenderArmor;
		this.preparation = preparation;
		// 防御触发可能先推开攻防双方，不能在命中事件里按结算后的位置推断远近。
		this.rangedMobAttack = attacker instanceof Mob && (attackerWeapon instanceof MissileWeapon
				|| attackerWeapon instanceof Wand || ((Mob) attacker).usesRangedAttack(defender));
	}

	/** 飞镖与复合弩箭都能借用发射器的附魔。以实际执行附魔的武器为准。 */
	public static void recordLauncher(Weapon weapon, Char attacker, Char defender) {
		AttackBundle hit = active();
		if (hit != null && hit.resolvingProcs && hit.attacker == attacker && hit.defender == defender
				&& attacker instanceof Hero && hit.attackerWeapon instanceof MissileWeapon
				&& weapon instanceof MeleeWeapon) {
			hit.launcher = (MeleeWeapon) weapon;
		}
	}

	// 发射器先在 finishHit 扣耐久，随后才发布命中事件。只对本击实际用过的发射器保留强度。
	public float weaponPowerOnHit(Weapon weapon) {
		return launcherSpent && launcher == weapon ? launcherPower : ModEffects.weaponPower(attacker, weapon, false);
	}

	public static AttackBundle active() {
		return ACTIVE.get();
	}

	public static AttackBundle begin(AttackBundle bundle) {
		AttackBundle previous = ACTIVE.get();
		ACTIVE.set(bundle);
		return previous;
	}

	public static void end(AttackBundle previous) {
		if (previous == null) {
			ACTIVE.remove();
		} else {
			ACTIVE.set(previous);
		}
	}

	/**
	 * 向当前活跃的攻击包追加一段附加伤害；若当前不在 Char.attack() 批次中，则立即结算。
	 */
	public static void enqueue(Char target, DamageInfo info) {
		if (target == null || info == null) return;
		AttackBundle current = ACTIVE.get();
		if (current != null) {
			current.addExtra(target, info);
		} else if (target.isAlive()) {
			target.damage(info);
		}
	}

	public DamageInfo getPrimaryDamage() {
		return primaryDamage;
	}

	// 武器可能先造成附伤，再调用点金。逐段记主目标的扣血量，不能把嵌套攻击计入两次。
	public static void recordLoss(Char target, DamageInfo info, int lost) {
		AttackBundle hit = info.resolvingHit;
		if (hit == null) {
			hit = active();
			if (hit == null || !hit.resolvingProcs || info.getAttacker() != hit.attacker) return;
		}
		if (hit.defender == target) hit.hpLost += lost;
	}

	public void recordLongHandle() {
		usedLongHandle = true;
	}

	private void finishHit() {
		if (goldPerHP > 0f) {
			// 国王、天狗等会在扣血后锁回阶段血线，金币不能超过这一击最终扣掉的生命。
			int net = Math.max(0, initialHP - Math.max(0, defender.HP));
			Midas.award(Math.min(hpLost, net), goldPerHP);
			goldPerHP = 0;
		}
		// 等最后一次附魔及点金结算完再扣耐久。耗尽时的动能破片不能抢在本击之前。
		if (launcher != null && !launcherSpent) {
			// 先结算本击新获得的骤雨攻势，再扣回路。空改装栏与未改装的弩在第五击取值相同。
			launcherPower = ModEffects.weaponPower(attacker, launcher, false);
			launcherSpent = true;
			ModEffects.finishLauncherHit(launcher, defender);
		}
		// 连击附魔可能在主伤前击杀目标，跳过后续的命中事件。
		if (usedLongHandle) {
			usedLongHandle = false;
			ModEffects.finishLongHandleHit(attackerWeapon, defender);
		}
	}

	public void enableMidas(float rate) {
		goldPerHP = rate;
	}

	// 只计主伤害造成的生命损失，不含随后结算的附加伤害。
	public int getPrimaryDealt() {
		return primaryDealt;
	}

	public List<PendingDamage> getExtraDamages() {
		return Collections.unmodifiableList(extraDamages);
	}

	public int getEffectiveDamage() {
		return effectiveDamage;
	}

	public void addExtra(Char target, DamageInfo info) {
		if (target == null || info == null) return;
		extraDamages.add(new PendingDamage(target, info));
	}

	public int foldPostProcessing() {
		Hero meleeHero = attacker instanceof Hero && (attackerWeapon == null || attackerWeapon instanceof MeleeWeapon)
				? (Hero) attacker : null;
		int ironSun = meleeHero == null ? 0 : Battlepreist.ironSunBonus(meleeHero);
		// 只在命中且通过取消判定后扣次数，伤害预览与同一击的附加伤害包不消耗。
		PhysicalEmpower empower = attacker.buff(PhysicalEmpower.class);
		if (empower != null) empower.applyToHit(primaryDamage);
		ForceField.Momentum momentum = attacker.buff(ForceField.Momentum.class);
		resolvingProcs = true;
		try {
			effectiveDamage = foldPostProcessing(attacker, defender, primaryDamage);
		} finally {
			resolvingProcs = false;
		}
		if (momentum != null) momentum.finishHit(attackerWeapon);
		ModEffects.addSpellDamage(this);
		// 钢铁烈阳只加在主伤害上，不参加暴击、武器处理或术战追加伤害的计算。
		int sentence = meleeHero == null ? 0 : DeadKnight.spendSentence(meleeHero, defender);
		if (ironSun > 0) primaryDamage.addFinalAddModifier(ironSun, "iron sun", Talent.IRON_SUN);
		if (sentence > 0) primaryDamage.addFinalAddModifier(sentence, "lingering sentence", Talent.LINGERING_SENTENCE);
		if (ironSun > 0 || sentence > 0) effectiveDamage = primaryDamage.getDamage();
		// 附伤先击杀时，调用方会跳过主伤害。
		if (!defender.isAlive()) finishHit();
		return effectiveDamage;
	}

	/**
	 * 先结算主伤害包，再按顺序结算所有附加伤害包；返回防御者在本轮中实际损失的生命值。
	 */
	public void doubleStrike(int percentPerStrike) {
		strikePercent = percentPerStrike;
	}

	// 双重打击只掷一次护甲。合计后取整，避免每段单独取整让低伤武器凭空翻倍。
	private void applyDoubleStrike() {
		int damage = primaryDamage.getDamage();
		int remaining = damage;
		if (primaryDamage.getType() == DamageType.PHYSICAL && !ignoresDefenseRoll(attacker)) {
			int reduction = rollDefenseReduction(attacker, defender, true);
			remaining = Math.max(0, damage - Math.max(0, reduction));
			primaryDamage.armorTarget = defender;
		}
		long total = (remaining * 2L * strikePercent + 50) / 100;
		int second = (int) (total / 2);
		int first = (int) (total - second);
		// 首段保留原对象以供反击识别。两段都先结清攻击修正，受击方才会基于各段单独计算。
		DamageInfo followUp = primaryDamage.withResolvedDamage(second);
		boolean critical = primaryDamage.isCritical();
		primaryDamage.clearModifiers().setCritical(critical, 1f);
		primaryDamage.setBaseDamage(first);
		apply(primaryDamage);
		if (second > 0 && attacker.isAlive() && defender.isAlive()) apply(followUp);
	}

	public int applyToTarget() {
		int hpBefore = defender.HP;
		if (strikePercent > 0) applyDoubleStrike();
		else apply(primaryDamage);
		primaryDealt = Math.max(0, hpBefore - defender.HP);
		for (int i = 0; i < extraDamages.size(); i++) {
			PendingDamage pending = extraDamages.get(i);
			if (pending.target != null && pending.target.isAlive() && pending.info != null) {
				if (pending.target == defender) apply(pending.info);
				else pending.target.damage(pending.info);
			}
		}
		incoming = 0;
		int lost = Math.max(0, hpBefore - defender.HP);
		finishHit();
		return lost;
	}

	private void apply(DamageInfo info) {
		AttackBundle previous = info.resolvingHit;
		info.resolvingHit = this;
		try {
			defender.damage(info);
		} finally {
			info.resolvingHit = previous;
		}
	}

	// 承伤超过阈值后，每多承受 1 点伤害，需要的额外伤害依次为 1、2、3……
	// 使用浮点数做乘法，避免大额伤害在开方之前发生整数溢出。
	public static int slimeDamage(long damage, int full) {
		if (damage <= full) return (int) damage;
		return full + (int) ((Math.sqrt(8d * (damage - full) + 1) - 1) / 2);
	}

	public static int limitLikeSlime(Char target, DamageInfo info, int damage, int full) {
		return limitDamage(target, info, damage, full, Integer.MAX_VALUE, true);
	}

	// 全额区间与上限相同时只截断超出上限的伤害，机甲和古神均使用这一规则。
	public static int limitDamage(Char target, DamageInfo info, int damage, int full, int max) {
		return limitDamage(target, info, damage, full, max, false);
	}

	// 在护盾前按累计值取整，拆出多段附伤不能反复使用全额区间。
	// 第一段有效伤害确定本次命中的两个阈值，后续阶段变化仍各自影响抗性和易伤。
	private static int limitDamage(Char target, DamageInfo info, int damage, int full, int max, boolean likeSlime) {
		if (damage <= 0 || info.ignoresDamageLimits()) return damage;
		AttackBundle hit = info.resolvingHit;
		if (hit == null) {
			// 沉默的代价、电击飞镖等在 proc 中立即造成附伤，早于主伤害入账。
			// 仅接纳同一命中的主目标，反伤和独立追击不占用这次额度。
			AttackBundle current = active();
			if (current != null && current.resolvingProcs
					&& (info.getAttacker() == null || info.getAttacker() == current.attacker)) hit = current;
		}
		if (hit == null || hit.defender != target) return limited(damage, full, max, likeSlime);
		if (hit.incoming == 0) {
			// 慢速近战按常态攻击间隔放宽全额区间。与排山倒海共用前摇，不掷时速诅咒。
			if (hit.attacker instanceof Hero && hit.attackerWeapon instanceof MeleeWeapon) {
				float interval = ((Hero) hit.attacker).attackDelayWithWindup((MeleeWeapon) hit.attackerWeapon, true);
				full = Math.round(full * Math.max(1f, interval));
			}
			hit.fullDamage = full;
			hit.ceiling = max;
		}
		int before = limited(hit.incoming, hit.fullDamage, hit.ceiling, likeSlime);
		hit.incoming += damage;
		return limited(hit.incoming, hit.fullDamage, hit.ceiling, likeSlime) - before;
	}

	private static int limited(long damage, int full, int max, boolean likeSlime) {
		if (likeSlime) return slimeDamage(damage, full);
		long amount = damage <= full ? damage : full + (damage - full + 1) / 3;
		return (int) Math.min(amount, max);
	}

	// ========== 主伤害包构建与后处理 ==========

	public static DamageInfo build(Char attacker, Char defender, int baseDamage, boolean critical,
								   float criticalMultiplier, float damageMultiplier, float damageBonus) {
		DamageInfo info = new DamageInfo(baseDamage,
				ignoresArmor(attacker, defender) ? DamageType.PHYSICAL_NO_ARMOR : DamageType.PHYSICAL,
				attacker, sourceItem(attacker), attacker);
		if (defender instanceof Hero && attacker instanceof Mob && attacker.alignment == Char.Alignment.ENEMY) {
			info.mobAttackForm = WeaponMatchup.attackForm((Mob)attacker);
		}
		info.setCritical(critical, criticalMultiplier);
		info.addDirectMultModifier(damageMultiplier, "attack multiplier");

		applyOutgoingModifiers(attacker, defender, info);
		applyPreFinalModifiers(attacker, defender, info);
		info.addPreFinalAddModifier(damageBonus, "attack bonus");
		if (defender instanceof Mob && ((Mob) defender).surprisedBy(attacker)) {
			info.addPreFinalAddModifier(LittleKnight.ambushBonus(attacker), "shield poke ambush");
		}
		applyFinalModifiers(attacker, defender, info);

		// 圆球皮肤：仅普通近战武器或空手攻击最终伤害乘以 1.2。
		if (attacker instanceof Hero && ((Hero) attacker).isSphereSkin()
				&& SphereSkin.isMeleeAttack(sourceItem(attacker))) {
			info.addFinalMultModifier(1.2f, "sphere melee");
		}

		// 武器侧改写（来源/类型归一化），放在最后：让构建期各种修正看到原始来源
		if (sourceItem(attacker) instanceof Weapon) {
			((Weapon) sourceItem(attacker)).modifyDamageInfo(attacker, defender, info);
		}

		return info;
	}

	public static int rollDefenseReduction(Char attacker, Char defender) {
		return rollDefenseReduction(attacker, defender, false);
	}

	public static int rollDefenseReduction(Char attacker, Char defender, boolean includeBarkskin) {
		int dr = Math.round(defender.drRoll() * AscensionChallenge.statModifier(defender));
		AttributeModifier adjusted = AttributeModifier.active(defender);
		if (adjusted != null && (adjusted.def_m != 1f || adjusted.def_l != 0f)) {
			dr = Math.max(0, adjusted.affectDef(dr));
		}
		if (LittleKnight.isSpiritVictim(defender)) {
			dr = Math.round(dr * (1f - LittleKnight.SPIRIT_SHARE));
		}

		if (defender instanceof Hero) {
			FatedDraw.FatedDrawTracker trackerD = defender.buff(FatedDraw.FatedDrawTracker.class);
			if (trackerD != null && trackerD.ready()) {
				trackerD.consume("defense_block");
			}
		}

		if (attacker instanceof Hero) {
			Hero h = (Hero) attacker;
			if (h.belongings.weapon() instanceof MissileWeapon
					&& h.hasSubClass(HeroSubClasses.SNIPER)
					&& !Dungeon.level.adjacent(h.pos, defender.pos)) {
				dr = 0;
			}

			if (h.pointsInTalent(Talent.LAND_HEART) >= 3 && nearbyGrass(attacker.pos)) {
				dr = 0;
			}
		}

		return dr;
	}

	/** 怪物拿到武器后，仍可把自身的掷点保底或成长计入基础伤害。 */
	public interface WeaponRoller {
		int rollEquippedDamage(KindOfWeapon weapon);
	}

	public static DamageRoll rollBaseDamage(Char attacker) {
		Preparation prep = attacker.buff(Preparation.class);
		float damage;
		if (prep != null) {
			damage = prep.damageRoll(attacker);
			if (attacker == hero) {
				if (hero.hasTalent(Talent.BOUNTY_HUNTER)) {
					Buff.affect(hero, Talent.BountyHunterTracker.class, 0.0f);
				}
				if (hero.hasTalent(Talent.POWER_RECYCLE)) {
					Buff.affect(attacker, Talent.PowerRecycleTracker.class, 0.0f);
				}
			}
		} else {
			Item weapon = attacker.attackingWeapon();
			if (attacker instanceof Mob && weapon instanceof KindOfWeapon) {
				damage = attacker instanceof WeaponRoller
						? ((WeaponRoller) attacker).rollEquippedDamage((KindOfWeapon) weapon)
						: ((KindOfWeapon) weapon).damageRoll(attacker);
			} else {
				damage = attacker.damageRoll();
			}
			if (LittleKnight.isSpiritVictim(attacker)) {
				damage *= 1f - LittleKnight.SPIRIT_SHARE;
			}
			if (attacker instanceof Hero) {
				FatedDraw.FatedDrawTracker trackerA = attacker.buff(FatedDraw.FatedDrawTracker.class);
				if (trackerA != null && trackerA.ready()) {
					trackerA.consume("attack_damage");
				}
			}
			if (attacker == hero && hero.hasTalent(Talent.POWER_RECYCLE)
					&& hero.pointsInTalent(Talent.POWER_RECYCLE) == 4
					&& Random.Int(2) == 0) {
				Buff.affect(attacker, Talent.PowerRecycleTracker.class, 0.0f);
			}
		}
		if (attacker instanceof Mob) damage *= ((Mob) attacker).spawnPower();
		AttributeModifier adjusted = AttributeModifier.active(attacker);
		if (adjusted != null && (adjusted.atk_m != 1f || adjusted.atk_l != 0f)) {
			damage = Math.max(0, adjusted.affectAtk(damage));
		}
		return new DamageRoll(damage, prep);
	}

	public static CriticalRoll rollCritical(Char attacker, Char defender, float baseDamage) {
		return rollCritical(attacker, defender, baseDamage, false);
	}

	public static CriticalRoll rollCardCritical(Hero attacker, Char defender, float baseDamage) {
		return rollCritical(attacker, defender, baseDamage, true);
	}

	private static CriticalRoll rollCritical(Char attacker, Char defender, float baseDamage, boolean thrownCard) {
		boolean critical = false;
		boolean surprise = defender instanceof Mob && ((Mob) defender).surprisedBy(attacker);
		float chance = attacker.baseCritSkill();
		float multiplier = attacker.baseCritDamage();
		float damage = baseDamage;

		// 投出的牌能获得屏息加成，但不能借用手中武器的必暴、附魔或心眼层数。
		Item weapon = thrownCard ? null : attacker instanceof Hero
				? ((Hero) attacker).belongings.weapon()
				: attacker.attackingWeapon();
		if (weapon instanceof KindOfWeapon) {
			KindOfWeapon kow = (KindOfWeapon) weapon;
			chance += kow.critChanceBonus(attacker, defender, surprise);
			multiplier += kow.critDamageBonus(attacker, defender, surprise);
			if (kow.forceCritical(attacker, defender, surprise)) {
				critical = true;
			}
		}
		if (thrownCard || weapon instanceof MissileWeapon) {
			Talent.HoldBreathTracker hb = attacker.buff(Talent.HoldBreathTracker.class);
			if (hb != null) {
				chance += hb.crit_b;
				multiplier += hb.cd_b;
			}
		}

		// 全局暴击率已计入 Hero.critSkill()。
		if (attacker == hero && surprise && hero.hasTalent(Talent.DEATHBLOW)) {
			chance += 15f;
		}

		// 心眼附魔：未暴击积累暴击率/暴击伤害，暴击后清空
		Weapon insightWeapon = weapon instanceof Weapon
				? ((Weapon) weapon).activeEnchantmentSource(attacker, Insight.class) : null;
		Insight.MindEyeTracker insight = Insight.trackerFor(attacker, insightWeapon);
		if (insight != null) {
			chance += insight.chance(insightWeapon, false);
			multiplier += insight.critDamage;
		}

		if (thrownCard || (attacker.buff(Calm.class) == null && attacker.buff(CriticalAttack.class) == null)) {
			multiplier = Math.min(multiplier, attacker.critDamageCap());
		}
		if (attacker.buff(Scythe.scytheSac.class) != null) {
			chance += 10f;
			multiplier += 0.1f;
		}
		if (attacker == hero && hero.hasTalent(Talent.DEATHBLOW) && surprise
				&& hero.pointsInTalent(Talent.DEATHBLOW) >= 2) {
			multiplier += 0.25f;
			if (hero.pointsInTalent(Talent.DEATHBLOW) == 3) {
				damage *= 1.15f;
			}
		}

		if (RingOfTenacity.blocksRandomCrits(attacker)) {
			chance = 0;
		}

		if (Random.Float() * 100 < chance || critical
				|| (!thrownCard && attacker instanceof Hero && attacker.rawCritDamage() >= 3
						&& attacker.buff(CriticalAttack.class) != null)) {
			critical = true;
		}

		if (insight != null) {
			if (critical) {
				insight.detach();
			} else {
				insight.stacks++;
				insight.critChance = Math.min(Insight.MAX_CRIT_CHANCE,
						insight.critChance + Insight.CRIT_CHANCE_PER_STACK);
				insight.critDamage += Insight.CRIT_DAMAGE_PER_STACK;
			}
		}

		return new CriticalRoll(damage, critical, multiplier);
	}

	public static void applyOutgoingModifiers(Char attacker, Char defender, DamageInfo info) {
		AscensionChallenge.modifyOutgoingAttackDamage(attacker, info);
		for (Buff buff : attacker.buffs()) {
			buff.modifyOutgoingAttackDamage(attacker, defender, info);
		}
	}

	public static void applyPreFinalModifiers(Char attacker, Char defender, DamageInfo info) {
		for (Buff buff : attacker.buffs()) {
			buff.modifyPreFinalOutgoingAttackDamage(attacker, defender, info);
		}
	}

	public static void applyFinalModifiers(Char attacker, Char defender, DamageInfo info) {
		for (Buff buff : attacker.buffs()) {
			buff.modifyFinalOutgoingAttackDamage(attacker, defender, info);
		}
	}

	/**
	 * 攻击后处理：defenseProc → attackProc → 诗。
	 * Vulnerable 等承伤倍率已统一迁入 IncomingDamageModifier（Char.applyDamage）。
	 */
	public static int foldPostProcessing(Char attacker, Char defender, DamageInfo info) {
		int effectiveDamage = defender.defenseProc(attacker, info.getDamage());
		info.defenseTarget = defender;

		effectiveDamage = attacker.attackProc(defender, effectiveDamage);

		if (attacker == hero) {
			PoemBuff poem = hero.buff(PoemBuff.class);
			if (poem != null) {
				effectiveDamage = poem.applyFinalDamage(hero, defender, effectiveDamage);
			}
		}

		info.addFinalAddModifier(effectiveDamage - info.getDamage(), "attack post-processing");
		return effectiveDamage;
	}

	private static boolean ignoresArmor(Char attacker, Char defender) {
		return attacker == Dungeon.hero
				&& Dungeon.hero.hasSubClass(HeroSubClasses.SNIPER)
				&& !Dungeon.level.adjacent(Dungeon.hero.pos, defender.pos)
				&& Dungeon.hero.belongings.attackingWeapon() instanceof MissileWeapon;
	}

	public static boolean ignoresDefenseRoll(Char attacker) {
		Item weapon = attacker.attackingWeapon();
		boolean weaponIgnores = weapon instanceof Weapon && ((Weapon) weapon).ignoresDefenseRoll();
		return attacker instanceof Torturer || weaponIgnores;
	}

	private static Item sourceItem(Char attacker) {
		return attacker.attackingWeapon();
	}

	private static boolean nearbyGrass(int pos) {
		Point c = Dungeon.level.cellToPoint(pos);
		for (int y = Math.max(0, c.y - 1); y <= Math.min(Dungeon.level.height() - 1, c.y + 1); y++) {
			int left = Math.max(0, c.x - 1);
			int right = Math.min(Dungeon.level.width() - 1, c.x + 1);
			for (int curr = left + y * Dungeon.level.width(); curr <= right + y * Dungeon.level.width(); curr++) {
				if (Dungeon.level.map[curr] == Terrain.FURROWED_GRASS || Dungeon.level.map[curr] == Terrain.HIGH_GRASS) {
					return true;
				}
			}
		}
		return false;
	}

	public static class DamageRoll {
		public final float damage;
		public final Preparation preparation;

		private DamageRoll(float damage, Preparation preparation) {
			this.damage = damage;
			this.preparation = preparation;
		}
	}

	public static class CriticalRoll {
		public final float damage;
		public final boolean critical;
		public final float multiplier;

		private CriticalRoll(float damage, boolean critical, float multiplier) {
			this.damage = damage;
			this.critical = critical;
			this.multiplier = multiplier;
		}
	}
}
