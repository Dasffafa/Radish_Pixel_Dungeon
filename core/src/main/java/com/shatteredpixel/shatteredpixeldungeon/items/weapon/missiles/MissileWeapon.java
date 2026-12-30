/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2024 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles;

import com.watabou.utils.Callback;
import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Momentum;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PinCushion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RevealedArea;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.TacticalThrowTalen4Battlemage;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.moonlight.AshKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidOakSage.OakAura;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfSharpshooting;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.RiverCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.toys.TieredToy;
import com.shatteredpixel.shatteredpixeldungeon.items.toys.TieredToyEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfDisintegration;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.WeaponFamily;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Projecting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashMap;

abstract public class MissileWeapon extends Weapon {

	{
		stackable = true;
		levelKnown = true;

		bones = true;

		defaultAction = AC_THROW;
		usesTargeting = true;
	}

	protected boolean sticky = true;
	private SplitShot splitShot;

	public static final float MAX_DURABILITY = 100;
	protected float durability = MAX_DURABILITY;
	protected float baseUses = 10;

	public boolean holster;

	//used to reduce durability from the source weapon stack, rather than the one being thrown.
	protected MissileWeapon parent;
	protected transient Char damageOwner;

	public int tier;

	@Override
	public int min() {
		if(damageOwner != null){
			return Math.max(0, min( buffedLvl() + RingOfSharpshooting.levelDamageBonus(damageOwner) ));
		} else if(hero != null){
			return Math.max(0, min( buffedLvl() + RingOfSharpshooting.levelDamageBonus(Dungeon.hero) ));
		} else {
			return Math.max(0, min( buffedLvl()  ));
		}

	}

	@Override
	public int min(int lvl) {
		return  2 * tier +                      //base
				(tier == 1 ? lvl : 2*lvl);      //level scaling
	}



	@Override
	public int max() {
		if(damageOwner != null){
			return Math.max(0, max( buffedLvl() + RingOfSharpshooting.levelDamageBonus(damageOwner) ));
		} else if(hero != null){
			return Math.max(0, max( buffedLvl() + RingOfSharpshooting.levelDamageBonus(Dungeon.hero) ));
		}
		return Math.max(0, max( buffedLvl() ));
	}

	@Override
	public int max(int lvl) {
		return  5 * tier +                      //base
				(tier == 1 ? 2*lvl : tier*lvl); //level scaling
	}

	public int STRReq(int lvl){
		return STRReq(tier, lvl) - 1; //1 less str than normal for their tier
	}

	//use the parent item if this has been thrown from a parent
	@Override
	protected int gearLevel(LevelUse use) {

		//一叠里的最后一枚（或单独的一枚）投出去时已经不在背包里、也没有 parent，
		//但结算这一击时它是英雄的投出武器，同样要算，否则伤害按比背包里显示的低一档的等级结算
		if (Dungeon.hero != null && (hero.belongings.contains(this) || parent != null
				|| hero.belongings.thrownWeapon == this)) {
			RiverCrystal riverGlass = hero.belongings.getItem(RiverCrystal.class);
			if(riverGlass != null){
				return super.gearLevel(use) + riverGlass.virtualLevel();
			}
		}

		if (parent != null) {
			return parent.gearLevel(use);
		} else {
			return super.gearLevel(use);
		}
	}

	public MissileWeapon splitForLevelChange() {
		// 独立变更等级的投武不能再沿用原叠的等级和耐久。
		MissileWeapon single = (MissileWeapon) split(1);
		if (single != null) single.parent = null;
		return single;
	}

	@Override
	//FIXME some logic here assumes the items are in the player's inventory. Might need to adjust
	public Item upgrade() {
		if (!bundleRestoring) {
			durability = MAX_DURABILITY;
			if (quantity > 1) {
				MissileWeapon upgraded = splitForLevelChange();

				upgraded = (MissileWeapon) upgraded.upgrade();

				//try to put the upgraded into inventory, if it didn't already merge
				if (upgraded.quantity() == 1 && !upgraded.collect()) {
					Dungeon.level.drop(upgraded, Dungeon.hero.pos);
				}
				updateQuickslot();
				return upgraded;
			} else {
				super.upgrade();

				Item similar = Dungeon.hero.belongings.getSimilar(this);
				if (similar != null){
					detach(Dungeon.hero.belongings.backpack);
					Item result = similar.merge(this);
					updateQuickslot();
					return result;
				}
				updateQuickslot();
				return this;
			}

		} else {
			return super.upgrade();
		}
	}

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.remove( AC_EQUIP );
		return actions;
	}

	@Override
	public boolean collect(Bag container) {
		if (container instanceof MagicalHolster) holster = true;
		return super.collect(container);
	}

	@Override
	public boolean isSimilar(Item item) {
		if (item == null || getClass() != item.getClass()) return false;
		MissileWeapon other = (MissileWeapon) item;
		return trueLevel() == other.trueLevel() && curseInfusionBonus == other.curseInfusionBonus
				&& enchantHardened == other.enchantHardened && augment == other.augment
				&& masteryPotionBonus == other.masteryPotionBonus && cursed == other.cursed
				&& (enchantment == null ? other.enchantment == null
				: enchantment.canStackWith(other.enchantment));
	}

	@Override
	public Item virtual() {
		// 最后一把扔出后，快捷栏的占位物也要保留分堆依据，避免被另一组同级投武替换。
		Item placeholder = duplicate();
		return placeholder == null ? null : placeholder.quantity(0);
	}

	@Override
	public int throwPos(Hero user, int dst) {

		int range = 0;
		if (hasEnchant(Projecting.class, user) || rollSharedBow(user, true) != null) {
			range = 4;
		} else {
			MagesStaff staff = TacticalThrowTalen4Battlemage.equippedStaff(user);
			if (staff != null && staff.wand instanceof WandOfDisintegration) {
				// 穿过相邻目标至少需要两格。自带或共享的索敌附魔不受天赋降级。
				range = 1 + user.pointsInTalent(Talent.WAR_THROW);
			}
		}

		if (range > 0
				&& (Dungeon.level.passable[dst] || Dungeon.level.avoid[dst] || Actor.findChar(dst) != null)
				&& Dungeon.level.distance(user.pos, dst) <= Math.round(range * Enchantment.genericProcChanceMultiplier(user))){
			return dst;
		} else {
			return super.throwPos(user, dst);
		}
	}

	@Override
	public float accuracyFactor(Char owner, Char target) {
		float accFactor = super.accuracyFactor(owner, target);
		if (owner instanceof Hero && owner.buff(Momentum.class) != null && owner.buff(Momentum.class).freerunning()){
			accFactor *= 1f + 0.2f*((Hero) owner).pointsInTalent(Talent.PROJECTILE_MOMENTUM);
		}

		accFactor *= adjacentAccFactor(owner, target);

		return accFactor;
	}

	protected float adjacentAccFactor(Char owner, Char target){
		if (Dungeon.level.adjacent( owner.pos, target.pos )) {
			return 0.5f;
		} else {
			return 1.5f;
		}
	}

	@Override
	public void doThrow(Hero hero) {
		parent = null; //reset parent before throwing, just incase
		super.doThrow(hero);
	}

	// 链上的投武在落地时才从背包取出。其他投武先命中时，串联不能提前耗尽这最后一件。
	private transient boolean inChain;

	public boolean canSpendCircuitDurability(Hero owner, float cost) {
		if (quantity() <= 0 || durability <= 0) return false;
		if (durability > cost) return true;
		// 这一击还要用原堆的耐久决定飞出去的那件是否损坏，不能抢先移除整堆。
		KindOfWeapon shot = owner.belongings.thrownWeapon;
		if (shot instanceof MissileWeapon && ((MissileWeapon) shot).parent == this) return false;
		return !inChain || quantity() > 1;
	}

	public void spendCircuitDurability(Hero owner, float cost) {
		if (!canSpendCircuitDurability(owner, cost) || !owner.belongings.contains(this)) return;
		durability -= cost;
		if (durability <= 0) {
			if (quantity() > 1) {
				quantity(quantity() - 1);
				durability = MAX_DURABILITY;
			} else {
				detach(owner.belongings.backpack);
			}
			GLog.n(Messages.get(this, "has_broken"));
		}
		updateQuickslot();
	}

	public final void launchFromChain(Hero user, int dst, Callback landed) {
		parent = null;
		int cell = throwPos(user, dst);
		inChain = true;
		launchThrow(user, cell, Actor.findChar(cell), () -> {
			inChain = false;
			landed.call();
		});
	}

	@Override
	protected void onThrow( int cell ) {
		Char enemy = Actor.findChar( cell );
		if (enemy == null || enemy == curUser) {
			resolveSplitProjectiles(null);
			parent = null;

			//metamorphed seer shot logic
			if (curUser.hasTalent(Talent.SEER_SHOT)
					&& curUser.heroClass != HeroClasses.HUNTRESS
					&& curUser.buff(Talent.SeerShotCooldown.class) == null){
				if (Actor.findChar(cell) == null) {
					RevealedArea a = Buff.affect(curUser, RevealedArea.class, 5 * curUser.pointsInTalent(Talent.SEER_SHOT));
					a.depth = Dungeon.depth;
					a.pos = cell;
					Buff.affect(curUser, Talent.SeerShotCooldown.class, 20f);
				}
			}

			super.onThrow( cell );
		} else {
			boolean hit = curUser.shoot(enemy, this);
			resolveSplitProjectiles(hit ? enemy : null);
			if (!hit) {
				rangedMiss( cell );
			} else {
				rangedHit( enemy, cell );
			}
		}
	}

	public static class SplitShot {
		private final Hero thrower;
		private final HashMap<Integer, Integer> hitCounts = new HashMap<>();
		private final ArrayList<Integer> pendingCells = new ArrayList<>();
		private MissileWeapon weapon;
		private boolean primaryResolved;

		private SplitShot(Hero thrower) {
			this.thrower = thrower;
		}
	}

	public SplitShot launchSplitProjectiles(Hero thrower, int aimedCell) {
		if (!TieredToyEffects.has(TieredToy.SplittingArrows.class)) return null;
		final SplitShot shot = new SplitShot(thrower);
		final int width = Dungeon.level.width();
		final int height = Dungeon.level.height();
		final int fromX = thrower.pos % width;
		final int fromY = thrower.pos / width;
		final int aimX = aimedCell % width;
		final int aimY = aimedCell / width;
		final double baseAngle = Math.atan2(aimY - fromY, aimX - fromX);

		for (int direction : new int[]{-1, 1}) {
			double angle = baseAngle + direction * Math.PI / 6d;
			double dx = Math.cos(angle);
			double dy = Math.sin(angle);
			double xReach = dx > 0 ? (width - 1 - fromX) / dx : dx < 0 ? -fromX / dx : Double.MAX_VALUE;
			double yReach = dy > 0 ? (height - 1 - fromY) / dy : dy < 0 ? -fromY / dy : Double.MAX_VALUE;
			double reach = Math.min(xReach, yReach);
			int endX = Math.max(0, Math.min(width - 1, fromX + (int) Math.round(dx * reach)));
			int endY = Math.max(0, Math.min(height - 1, fromY + (int) Math.round(dy * reach)));
			final int collision = new Ballistica(thrower.pos, endX + endY * width, Ballistica.MAGIC_BOLT).collisionPos;

			//侧箭的命中统一在主投掷物结算时处理（resolveSplitProjectiles），这里的飞行只是表现。
			//不能等侧箭自己落地再结算：它比主投掷物飞得远时，落地已经是英雄回合结束之后，
			//那一下会在渲染线程上、回合之外打死正在出手的怪，那只怪的回合就再也结束不了（卡回合）
			shot.pendingCells.add(collision);
			((MissileSprite) thrower.sprite.parent.recycle(MissileSprite.class)).reset(
					thrower.sprite, collision, this, null);
		}
		return shot;
	}

	public void bindSplitShot(SplitShot shot) {
		splitShot = shot;
		if (shot != null) shot.weapon = this;
	}

	public void finishPendingSplitShot() {
		resolveSplitProjectiles(null);
	}

	private void resolveSplitProjectiles(Char primaryTarget) {
		if (splitShot == null) return;
		if (primaryTarget != null) splitShot.hitCounts.put(primaryTarget.id(), 1);
		splitShot.primaryResolved = true;
		for (int cell : new ArrayList<>(splitShot.pendingCells)) resolveSplitProjectile(splitShot, cell);
		splitShot.pendingCells.clear();
		splitShot = null;
	}

	private void resolveSplitProjectile(SplitShot shot, int cell) {
		Char target = Actor.findChar(cell);
		if (target == null || target == shot.thrower) return;

		int previousHits = shot.hitCounts.containsKey(target.id()) ? shot.hitCounts.get(target.id()) : 0;
		if (previousHits >= 2) return;
		shot.hitCounts.put(target.id(), previousHits + 1);

		resolveShot(shot.thrower, target, 0.75f);
	}

	private transient SpiritBow sharedBow;

	// 联动附魔必须先于命中和暴击判定，同一次投掷的落空、伤害和命中回调共用这次结果。
	public boolean resolveShot(Hero user, Char target, float multiplier) {
		KindOfWeapon previous = user.belongings.thrownWeapon;
		SpiritBow previousBow = sharedBow;
		try {
			sharedBow = rollSharedBow(user, false);
			user.belongings.thrownWeapon = this;
			return user.attack(target, multiplier, 0, 1);
		} finally {
			user.belongings.thrownWeapon = previous;
			sharedBow = previousBow;
		}
	}

	private SpiritBow rollSharedBow(Hero user, boolean aiming) {
		int points = user.pointsInTalent(Talent.SHARED_ENCHANTMENT);
		if (points == 0 || user != Dungeon.hero || user.buff(MagicImmune.class) != null) return null;
		if (this instanceof Dart) {
			if (((Dart)this).crossbowHasEnchant(user)) return null;
		} else if (!aiming && enchantmentSource(user) != this) {
			return null;
		}
		SpiritBow bow = user.belongings.getItem(SpiritBow.class);
		// 只有索敌附魔能在瞄准时改变落点，其余效果留到真正投掷时再判定。
		if (bow == null || bow.enchantment == null || (bow.enchantment instanceof Projecting) != aiming) return null;
		if (enchantment != null && bow.enchantment.getClass() == enchantment.getClass()) return null;
		return Random.Int(3) < points ? bow : null;
	}

	@Override
	protected SpiritBow sharedEnchantmentSource(Char user) {
		return user != null && user == Dungeon.hero && Dungeon.hero.belongings.thrownWeapon == this ? sharedBow : null;
	}

	@Override
	public int proc(Char attacker, Char defender, int damage) {
		// 小骑士：投掷武器命中附加2+区域层中毒
        if (attacker == Dungeon.hero && Dungeon.hero.hasSubClass(HeroSubClasses.LITTLE_KNIGHT)) {
			int poisonDuration = 2 + Dungeon.floorScalingDepth();
			Buff.affect(defender, Poison.class).set(poisonDuration, attacker);
		}

		//索命弯刀：投武产生毒雾
		AshKing.FatalBladeForm fatalBlade = attacker == Dungeon.hero ? Dungeon.hero.buff(AshKing.FatalBladeForm.class) : null;
		if (fatalBlade != null) {
			// 在目标位置生成毒雾 (250气体量)
			com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(
					com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.seed(
							defender.pos, 250, com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas.class));
		}

		if (attacker == Dungeon.hero && attacker.buff(MagicImmune.class) == null) {
			// 蓄力飞镖的溅射也可能单独调用 proc，没有经过 resolveShot。
			SpiritBow bow = Dungeon.hero.belongings.thrownWeapon == this ? sharedBow : rollSharedBow(Dungeon.hero, false);
			if (bow != null && bow.enchantment != null) {
				damage = bow.enchantment.proc(this, attacker, defender, damage);
			}
		}

		if (attacker == Dungeon.hero) {
			MagesStaff staff = TacticalThrowTalen4Battlemage.equippedStaff(Dungeon.hero);
			if (staff != null) TacticalThrowTalen4Battlemage.onThrow(staff, attacker, defender, damage);
		}

		return super.proc(attacker, defender, damage);
	}

	@Override
	public Item random() {
		if (!stackable) return this;
		
		//2: 66.67% (2/3)
		//3: 26.67% (4/15)
		//4: 6.67%  (1/15)
		quantity = 2;
		if (Random.Int(3) == 0) {
			quantity++;
			if (Random.Int(5) == 0) {
				quantity++;
			}
		}
		return this;
	}

	public String status() {
		//show quantity even when it is 1
		return Integer.toString( quantity );
	}

	@Override
	public float castDelay(Char user, int dst) {
		float delay = delayFactor(user);
		if (user instanceof Hero) {
			// 短弓和投武直接结算投掷时间，不经过英雄的近战攻速计算。
			delay *= Talent.duelDanceMultiplier((Hero)user, false);
			delay /= OakAura.attackSpeedMultiplier(user);
		}
		return delay;
	}

	protected void rangedHit( Char enemy, int cell ){
		decrementDurability();
		if (durability > 0){
			// 击杀弹无法附着，按中矢相同的概率回收。
			if (sticky && enemy != null && !enemy.isAlive() && enemy.alignment != Char.Alignment.ALLY
					&& PinCushion.tryRecover(this, cell)) return;
			if (sticky && enemy != null && enemy.alignment != Char.Alignment.ALLY
					&& (enemy.isActive() || enemy instanceof SewerCrocodile
					&& ((SewerCrocodile) enemy).canKeepSubmergedMissile())){
				PinCushion p = Buff.affect(enemy, PinCushion.class);
				if (p.target == enemy){
					p.stick(this);
					return;
				}
			}
			Dungeon.level.drop( this, cell ).sprite.drop();
		}
	}
	
	protected void rangedMiss( int cell ) {
		parent = null;
		super.onThrow(cell);
	}

	public void copyStackFrom(MissileWeapon stack) {
		quantity(stack.quantity());
		durability = stack.durability;
	}

	public float durabilityLeft(){
		return durability;
	}

	public void repair( float amount ){
		durability += amount;
		durability = Math.min(durability, MAX_DURABILITY);
	}
	
	public float durabilityPerUse(){
		//classes that override durabilityPerUse can turn rounding off, to do their own rounding after more logic
		return durabilityPerUse(true);
	}

	protected final float durabilityPerUse( boolean rounded){
		float usages = baseUses * (float)(Math.pow(3, level()));

		//+50%/75% durability
		if (Dungeon.hero != null) {
			if (Dungeon.hero.hasTalent(Talent.DURABLE_PROJECTILES)){
				usages *= 1.25f + (0.25f*Dungeon.hero.pointsInTalent(Talent.DURABLE_PROJECTILES));
			}
		}
		if (holster) {
			usages *= MagicalHolster.HOLSTER_DURABILITY_FACTOR;
		}

		if (Dungeon.hero != null) {
			usages *= RingOfSharpshooting.durabilityMultiplier(Dungeon.hero);
		}

		//at 100 uses, items just last forever.
		if (usages >= 100f) return 0;

		if (rounded){
			usages = Math.round(usages);
			//add a tiny amount to account for rounding error for calculations like 1/3
			return (MAX_DURABILITY/usages) + 0.001f;
		} else {
			//rounding can be disabled for classes that override durability per use
			return MAX_DURABILITY/usages;
		}
	}
	
	protected void decrementDurability(){
		//if this weapon was thrown from a source stack, degrade that stack.
		//unless a weapon is about to break, then break the one being thrown
		if (parent != null){
			if (parent.durability <= parent.durabilityPerUse()){
				durability = 0;
				parent.durability = MAX_DURABILITY;
				if (parent.durabilityPerUse() < 100f) {
					GLog.n(Messages.get(this, "has_broken"));
				}
			} else {
				parent.durability -= parent.durabilityPerUse();
				if (parent.durability > 0 && parent.durability <= parent.durabilityPerUse()){
					GLog.w(Messages.get(this, "about_to_break"));
				}
			}
			parent = null;
		} else {
			durability -= durabilityPerUse();
			if (durability > 0 && durability <= durabilityPerUse()){
				GLog.w(Messages.get(this, "about_to_break"));
			} else if (durabilityPerUse() < 100f && durability <= 0){
				GLog.n(Messages.get(this, "has_broken"));
			}
		}
	}
	
	private int baseDamage(Char owner, boolean maximum) {
		Char previous = damageOwner;
		try {
			damageOwner = owner;
			return maximum ? max() : super.damageRoll(owner);
		} finally {
			damageOwner = previous;
		}
	}

	// 赌徒直接按上限抽档，不另掷伤害，也不计增幅和超力。
	public final int maxForRoll(Char owner) {
		return baseDamage(owner, true);
	}

	@Override
	public int damageRoll(Char owner) {
		int damage = augment.damageFactor(baseDamage(owner, false));
		
		if (owner instanceof Hero) {
			int exStr = ((Hero)owner).STR() - STRReq();
			if (exStr > 0) {
				damage += Char.combatRoll( 0, exStr );
			}
			if (owner.buff(Momentum.class) != null && owner.buff(Momentum.class).freerunning()) {
				damage = Math.round(damage * (1f + 0.15f * ((Hero) owner).pointsInTalent(Talent.PROJECTILE_MOMENTUM)));
			}
		}
		
		return damage;
	}
	
	@Override
	public void reset() {
		super.reset();
		durability = MAX_DURABILITY;
	}
	
	@Override
	public Item merge(Item other) {
		super.merge(other);
		if (isSimilar(other)) {
			durability += ((MissileWeapon)other).durability;
			durability -= MAX_DURABILITY;
			while (durability <= 0){
				quantity -= 1;
				durability += MAX_DURABILITY;
			}
		}
		return this;
	}
	
	@Override
	public Item split(int amount) {
		bundleRestoring = true;
		Item split = super.split(amount);
		bundleRestoring = false;
		
		//unless the thrown weapon will break, split off a max durability item and
		//have it reduce the durability of the main stack. Cleaner to the player this way
		if (split != null){
			MissileWeapon m = (MissileWeapon)split;
			m.durability = MAX_DURABILITY;
			m.parent = this;
		}
		
		return split;
	}
	
	@Override
	public boolean doPickUp(Hero hero, int pos) {
		parent = null;
		return super.doPickUp(hero, pos);
	}
	
	@Override
	public boolean isIdentified() {
		return true;
	}
	
	// 特殊投掷物可以单独说明命中与伤害规则，仍沿用通用的耐久和诅咒信息。
	protected String throwInfo() {
		// 数值
		String info = Messages.get( MissileWeapon.class, "stats",
				tier,
				Math.round(augment.damageFactor(min())),
				Math.round(augment.damageFactor(max())),
				STRReq());

		if (Dungeon.hero != null) {
			if (STRReq() > Dungeon.hero.STR()) {
				info += " " + Messages.get(Weapon.class, "too_heavy");
			} else if (Dungeon.hero.STR() > STRReq()) {
				info += " " + Messages.get(Weapon.class, "excess_str", Dungeon.hero.STR() - STRReq());
			}
		}

		// 效果
		String statsInfo = statsInfo();
		if (!statsInfo.equals("")) info += "\n\n" + statsInfo;

		// 武器特性
		String traits = traitsInfo();
		if (!traits.equals("")) info += "\n\n" + traits;

		// 攻击距离
		info += "\n\n" + Messages.get(MissileWeapon.class, "distance");
		return info;
	}

	@Override
	public String info() {

		String info = desc() + WeaponFamily.describe(this) + "\n\n" + throwInfo();

		// 耐久
		info += "\n\n" + Messages.get(this, "durability");
		if (durabilityPerUse() > 0){
			info += " " + Messages.get(this, "uses_left",
					(int)Math.ceil(durability/durabilityPerUse()),
					(int)Math.ceil(MAX_DURABILITY/durabilityPerUse()));
		} else {
			info += " " + Messages.get(this, "unlimited_uses");
		}

		// 附魔
		if (enchantment != null && (cursedKnown || !enchantment.curse())){
			info += "\n\n" + Messages.get(Weapon.class, "enchanted", enchantment.name());
			info += " " + enchantment.weaponDesc(this);
		}

		// 诅咒
		if (cursed && isEquipped( Dungeon.hero )) {
			info += "\n\n" + Messages.get(Weapon.class, "cursed_worn");
		} else if (cursedKnown && cursed) {
			info += "\n\n" + Messages.get(Weapon.class, "cursed");
		} else if (!isIdentified() && cursedKnown){
			info += "\n\n" + Messages.get(Weapon.class, "not_cursed");
		}

		return info;
	}

	/** 效果（默认读取 stats_desc）。 */
	public String statsInfo(){
		return Messages.get(this, "stats_desc");
	}

	/** 投掷武器特性：根据攻击速度、精准与力量需求自动生成。 */
	public String traitsInfo(){
		ArrayList<String> traits = new ArrayList<>();
		if (DLY < 1f) {
			traits.add(Messages.get(Weapon.class, "trait_fast"));
		} else if (DLY > 1f) {
			traits.add(Messages.get(Weapon.class, "trait_slow"));
		}
		if (ACC < 1f) {
			traits.add(Messages.get(Weapon.class, "trait_inaccurate"));
		} else if (ACC > 1f) {
			traits.add(Messages.get(Weapon.class, "trait_accurate"));
		}
		if (STRReq(0) > 2 * tier + 8) {
			traits.add(Messages.get(Weapon.class, "trait_heavy"));
		}
		return String.join(" ", traits);
	}
	
	@Override
	public int value() {
		return 6 * tier * quantity * (level() + 1);
	}
	
	private static final String DURABILITY = "durability";
	
	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(DURABILITY, durability);
	}
	
	private static boolean bundleRestoring = false;
	
	@Override
	public void restoreFromBundle(Bundle bundle) {
		bundleRestoring = true;
		super.restoreFromBundle(bundle);
		bundleRestoring = false;
		durability = bundle.getFloat(DURABILITY);
		// 旧版线路串联会将耗尽的第一件留在整叠投武里。
		if (bundle.contains(DURABILITY) && durability <= 0 && quantity() > 1) {
			quantity(quantity() - 1);
			durability = MAX_DURABILITY;
		}
	}

	public static class PlaceHolder extends MissileWeapon {

		{
			image = ItemSpriteSheet.MISSILE_HOLDER;
		}

		@Override
		public boolean isSimilar(Item item) {
			return item instanceof MissileWeapon;
		}

		@Override
		public String info() {
			return "";
		}
	}
}
