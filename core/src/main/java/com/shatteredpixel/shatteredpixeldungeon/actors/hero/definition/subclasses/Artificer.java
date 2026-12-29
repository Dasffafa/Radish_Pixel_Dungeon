package com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.RoyalGuard;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 奇械师：法师的第三转职。
 *
 * 炼金配方能量消耗降低，并获得投掷武器/药水包等新配方；
 * 投掷武器会继承上一次使用的法杖特性。
 */
public class Artificer extends HeroSubClass {

	public Artificer() {
		super("ARTIFICER", HeroIcon.ARTIFICER);
	}

	@Override
	public Talent[] subclassT3() {
		return new Talent[]{ Talent.POTION_DISTILLATION, Talent.CIRCUIT_CHAIN, Talent.READY_MODIFICATION };
	}

	@Override
	public Talent[] subclassT4() {
		return new Talent[]{ Talent.WAND_DODGE, Talent.MAGIC_WORKMAN };
	}

	/** 线路串联：武器攻击距离加成（+1/+1/+2）。 */
	public static int attackReachBonus( Char owner ) {
		if (!(owner instanceof Hero)) {
			return 0;
		}
		Hero hero = (Hero) owner;
        if (!hero.hasSubClass(com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses.ARTIFICER)) {
            return 0;
        }
		int pts = hero.pointsInTalent( Talent.CIRCUIT_CHAIN );
		if (pts <= 0) {
			return 0;
		}
		return pts >= 3 ? 2 : 1;
	}

	@Override
	public void onAttackProc( Hero hero, Char enemy, int damage, boolean hit, boolean wasEnemy ) {
		if (!hit || !wasEnemy || enemy == null) {
			return;
		}
		// 上一次法杖的附加伤害是转职能力，末枚投武离开背包后仍然生效。
		Item w = hero.belongings.attackingWeapon();
		if (w instanceof MissileWeapon) {
			LastWand lw = hero.buff( LastWand.class );
			if (lw != null && lw.wandClass != null && !lw.wandClass.isEmpty()) {
				enemy.damage( new com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo(
						Math.max( 2, 2 + lw.wandLevel ),
						com.shatteredpixel.shatteredpixeldungeon.damage.DamageType.MAGICAL,
						hero, w, this ) );
			}
		}

		int pts = hero.pointsInTalent( Talent.CIRCUIT_CHAIN );
		if (pts <= 0) {
			return;
		}
		float cost = pts >= 2 ? 2f : 3f;

		ArrayList<MissileWeapon> missiles = hero.belongings.getAllItems( MissileWeapon.class );
		ArrayList<MissileWeapon> usable = new ArrayList<>();
		for (MissileWeapon m : missiles) {
			if (m.canSpendCircuitDurability(hero, cost)) {
				usable.add( m );
			}
		}
		if (usable.isEmpty()) {
			return;
		}
		MissileWeapon m = Random.element( usable );
		m.spendCircuitDurability(hero, cost);
	}

	// ===== 投掷武器继承上一次法杖的特性 =====

	public static int alchemyDiscount( Hero hero, int cost ) {
        if (hero != null && hero.hasSubClass(com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses.ARTIFICER)) {
            return Math.max( 0, cost - 2 );
        }
        return cost;
	}

	public static void recordWand( Hero hero, com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand wand ) {
        if (hero == null || wand == null
                || !hero.hasSubClass(com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses.ARTIFICER)) {
            return;
        }
		LastWand lw = Buff.affect( hero, LastWand.class );
		lw.wandClass = wand.getClass().getName();
		lw.wandLevel = wand.level();
	}

	public static class LastWand extends Buff {

		{
			type = buffType.POSITIVE;
			announced = false;
		}

		public String wandClass = "";
		public int wandLevel = 0;

		@Override
		public String icon() {
			return BuffIndicator.NONE;
		}

		private static final String WAND_CLASS = "wand_class";
		private static final String WAND_LEVEL = "wand_level";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( WAND_CLASS, wandClass );
			bundle.put( WAND_LEVEL, wandLevel );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			wandClass = bundle.getString( WAND_CLASS );
			wandLevel = bundle.getInt( WAND_LEVEL );
		}
	}

	private static ArrayList<MissileWeapon> usableMissiles(Hero hero) {
		ArrayList<MissileWeapon> result = new ArrayList<>();
		for (MissileWeapon missile : hero.belongings.getAllItems(MissileWeapon.class)) {
			if (missile.quantity() > 0 && missile.durabilityLeft() > 0) result.add(missile);
		}
		return result;
	}

	public static boolean craftChain(Hero hero) {
		if (hero == null || !hero.hasSubClass(HeroSubClasses.ARTIFICER)
				|| hero.buff(ChainReady.class) != null || usableMissiles(hero).isEmpty()) return false;
		Buff.affect(hero, ChainReady.class);
		hero.spendAndNext(5f);
		return true;
	}

	public static boolean craftPack(Hero hero) {
		if (hero == null || !hero.hasSubClass(HeroSubClasses.ARTIFICER)
				|| hero.buff(PackReady.class) != null || hero.belongings.getItem(Potion.class) == null) return false;
		Buff.affect(hero, PackReady.class);
		hero.spendAndNext(5f);
		return true;
	}

	public static class ChainReady extends Buff {

		{
			type = buffType.POSITIVE;
			announced = false;
		}

		@Override
		public String icon() {
			return BuffIndicator.NONE;
		}
	}

	public static class PackReady extends Buff {

		{
			type = buffType.POSITIVE;
			announced = false;
		}

        @Override
        public String icon() {
            return BuffIndicator.NONE;
        }
    }

	public static boolean throwChain(Hero hero, int cell) {
		if (hero == null || !hero.hasSubClass(HeroSubClasses.ARTIFICER)
				|| hero.buff(ChainReady.class) == null) return false;
		ArrayList<MissileWeapon> missiles = usableMissiles(hero);
		if (missiles.isEmpty()) return false;

		Buff.detach(hero, ChainReady.class);
		hero.sprite.zap(cell);
		hero.playAnimationNoTime(null);
		int[] pending = {missiles.size()};
		// 各堆都走自己的落点和耐久逻辑。千本整束也只算一次回调。
		for (MissileWeapon missile : missiles) {
			missile.launchFromChain(hero, cell, () -> {
				if (--pending[0] == 0) {
					hero.animationBusy = false;
					Talent.finishDuelDanceAction(hero, hero.applyLethalMomentum(Actor.TICK), false);
				}
			});
		}
		return true;
	}

	public static boolean throwPotionPack(Hero hero, int cell) {
		if (hero == null || !hero.hasSubClass(HeroSubClasses.ARTIFICER)
				|| hero.buff(PackReady.class) == null || Dungeon.level == null
				|| cell < 0 || cell >= Dungeon.level.length()) return false;
		int landing = new Ballistica(hero.pos, cell, Ballistica.PROJECTILE).collisionPos;
		if (!Dungeon.level.insideMap(landing)) return false;
		ArrayList<Potion> potions = hero.belongings.getAllItems(Potion.class);
		if (potions.isEmpty()) return false;
		Buff.detach(hero, PackReady.class);
		for (Potion potion : potions) {
			Potion single = (Potion) potion.detach(hero.belongings.backpack);
			if (single != null) single.shatter(landing);
		}
		hero.spendAndNext(Actor.TICK);
		return true;
	}

	public static boolean canReadyModify( Hero hero, Char ally, Item gear ) {
		return hero != null && hero.hasSubClass(HeroSubClasses.ARTIFICER)
				&& hero.pointsInTalent( Talent.READY_MODIFICATION ) > 0
				&& ally instanceof Mob && ally.isAlive() && ally.alignment == Char.Alignment.ALLY
				&& (gear instanceof Weapon || gear instanceof Armor) && !Pickaxe.neededForQuest(gear)
				// 弓弩射出的临时弹体也属于投武，但不能成为友军的装备。
				&& (!(gear instanceof MissileWeapon) || hero.belongings.contains(gear));
	}

	public static boolean readyModify( Hero hero, Char ally, Item gear ) {
		if (!canReadyModify( hero, ally, gear )) {
			return false;
		}
		int tier;
		if (gear instanceof Armor) {
			tier = ((Armor) gear).tier;
		} else if (gear instanceof MeleeWeapon) {
			tier = ((MeleeWeapon) gear).tier;
		} else if (gear instanceof MissileWeapon) {
			tier = ((MissileWeapon) gear).tier;
		} else {
			tier = 1;
		}
		int quality = Math.max( 0, tier + gear.level() );
		if (gear.isEquipped( hero )) {
			if (!((EquipableItem) gear).doUnequip( hero, false, false )) {
				return false;
			}
		} else {
			gear = gear.detach( hero.belongings.backpack );
			if (gear == null) {
				return false;
			}
		}

		Mob mob = (Mob) ally;
		Item previous;
		if (gear instanceof KindOfWeapon) {
			previous = mob instanceof RoyalGuard ? ((RoyalGuard) mob).takeWeapon() : mob.mobEquipment.weapon;
			mob.mobEquipment.cancelWindup();
			mob.mobEquipment.weapon = (KindOfWeapon) gear;
		} else {
			previous = mob.mobEquipment.armor;
			mob.mobEquipment.armor = (Armor) gear;
		}
		if (previous != null) {
			Dungeon.level.drop( previous, ally.pos ).sprite.drop();
		}
		((EquipableItem) gear).activate( ally );
		int points = hero.pointsInTalent( Talent.READY_MODIFICATION );
		ReadyMod mod = Buff.affect( ally, ReadyMod.class );
		mod.apply( quality * (2 + 2 * points) );
		if (gear instanceof KindOfWeapon) {
			mod.gaveWeapon = true;
		} else {
			mod.gaveArmor = true;
		}
		return true;
	}

	public static class ReadyMod extends Buff {

		public ReadyMod() {
			type = buffType.POSITIVE;
			announced = false;
		}

		public int bonusHp = 0;
		private boolean gaveWeapon = false;
		private boolean gaveArmor = false;

		// 装备的攻击力/防御力由装备本身提供：攻击走 OrdinaryAttackDamage.rollBaseDamage 的武器伤害，
		// 防御走 Char.drRoll 的护甲 DR。此前额外把 (阶数+等级)*2 加到 Mob.defenseSkill 上，
		// 加的是“闪避”而不是防御，还会让 Bee 这类 attackSkill() 直接取 defenseSkill 的怪命中一起上涨。
		// 读档时不需要再补这段加成，只需恢复额外生命值。

		public void apply( int hp ) {
			unapply();
			bonusHp = hp;
			if (target != null) {
				target.HT += hp;
				target.HP += hp;
			}
		}

		private void unapply() {
			if (target != null && bonusHp != 0) {
				target.HT -= bonusHp;
				target.HP = Math.min( target.HP, target.HT );
			}
		}

		// 友方死亡时 Mob.die 只给敌人掉装备；这里按说明让改装上去的每件有一半概率留在原地
		@Override
		public void detach() {
			if (target instanceof Mob && !target.isAlive() && target.alignment == Char.Alignment.ALLY
					&& com.shatteredpixel.shatteredpixeldungeon.Dungeon.level != null) {
				Mob mob = (Mob) target;
				if (gaveWeapon && mob.mobEquipment.weapon != null) {
					if (Random.Int( 2 ) == 0) {
						com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.drop( mob.mobEquipment.weapon, mob.pos ).sprite.drop();
					}
					mob.mobEquipment.cancelWindup();
					mob.mobEquipment.weapon = null;
				}
				if (gaveArmor && mob.mobEquipment.armor != null) {
					if (Random.Int( 2 ) == 0) {
						com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.drop( mob.mobEquipment.armor, mob.pos ).sprite.drop();
					}
					mob.mobEquipment.armor = null;
				}
			}
			unapply();
			super.detach();
		}

		@Override
		public String icon() {
			return BuffIndicator.UPGRADE;
		}

		private static final String HP = "bonus_hp";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( HP, bonusHp );
			bundle.put( "gave_weapon", gaveWeapon );
			bundle.put( "gave_armor", gaveArmor );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			bonusHp = bundle.getInt( HP );
			gaveWeapon = bundle.getBoolean( "gave_weapon" );
			gaveArmor = bundle.getBoolean( "gave_armor" );
		}
	}

	// ===== 药剂蒸馏冷却 =====

	public static boolean canDistill( Hero hero ) {
        return hero != null
                && hero.hasSubClass(com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses.ARTIFICER)
                && hero.pointsInTalent( Talent.POTION_DISTILLATION ) > 0
                && hero.buff( DistillCooldown.class ) == null;
	}

	public static void startDistillCooldown( Hero hero ) {
		int pts = hero.pointsInTalent( Talent.POTION_DISTILLATION );
		float cd = pts >= 3 ? 150f : (pts >= 2 ? 225f : 300f);
		Buff.affect( hero, DistillCooldown.class, cd );
	}

	public static class DistillCooldown extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {

		{
			type = buffType.NEUTRAL;
			announced = false;
			revivePersists = true;
		}

		@Override
		public String icon() {
			return BuffIndicator.NONE;
		}
	}
}

