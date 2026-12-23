package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.RegionalSprite;

public class FireCrystalFlower extends RegionalMob {
	{
		spriteClass = RegionalSprite.Flower.class;
		HP = HT = 120;
		minDamage = 12;
		maxDamage = 24;
		minArmor = 4;
		maxArmor = 8;
		baseSpeed = 0f;
		defenseSkill = 26;
		accuracy = 32;
		EXP = 15;
		maxLvl = 28;
		properties.add(Property.IMMOVABLE);
		properties.add(Property.FIERY);
	}

	@Override
	protected boolean getCloser(int target) {
		return false;
	}

	@Override
	protected boolean getFurther(int target) {
		return false;
	}

	private boolean rangedMobAttack(Char attacker, boolean primary) {
		if (!(attacker instanceof Mob) || Dungeon.level.adjacent(pos, attacker.pos)) return false;
		// 独立发射的弹道与射线不走普通攻击。近战加长攻击距离也不变成投掷。
		if (!primary) return true;
		if (attacker instanceof OversizedCrab || attacker instanceof Torturer
				|| attacker instanceof DemonLord || attacker instanceof GnollGuard || attacker instanceof Goo) return false;
		if (attacker.attackingWeapon() instanceof KindOfWeapon
				&& ((KindOfWeapon) attacker.attackingWeapon()).reachFactor(attacker) >= Dungeon.level.distance(pos, attacker.pos)) return false;
		for (ChampionEnemy buff : attacker.buffs(ChampionEnemy.class)) {
			if (buff.canAttackWithExtraReach(this)) return false;
		}
		return true;
	}

	@Override
	public void damage(DamageInfo info) {
		if (!isActive()) return;
		Char attacker = info.getAttacker();
		AttackBundle attack = AttackBundle.active();
		boolean primary = attack != null && attack.getPrimaryDamage() == info;
		// 长柄武器隔格攻击仍是近战。投掷、卡牌和魔杖即使贴身使用也会反弹。
		boolean ranged = info.getSourceItem() instanceof MissileWeapon
				|| info.getSourceItem() instanceof Wand || info.getSource() instanceof Card
				|| rangedMobAttack(attacker, primary);
		boolean direct = primary || (attack == null && (ranged || info.getSource() == attacker));
		super.damage(info);
		if (!direct || attacker == null || attacker == this || !attacker.isActive()
				|| info.getSource() instanceof ReflectedFireball) return;

		Buff.affect(attacker, Burning.class).reigniteFrom(attacker, this);
		if (ranged) {
			if (sprite != null && sprite.parent != null && attacker.sprite != null
					&& (sprite.visible || attacker.sprite.visible)) {
				MagicMissile.boltFromChar(sprite.parent, MagicMissile.FIRE, sprite, attacker.pos, null);
			}
			strike(attacker, Char.combatRoll(6, 12), DamageType.FIRE, new ReflectedFireball());
		}
	}

	public static class ReflectedFireball {}
}
