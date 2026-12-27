package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.MoonlightPainter;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.events.AttackHitEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.RegionalSprite;
import com.watabou.utils.Random;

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

	private static boolean canIgnite(Char target) {
		return !Dungeon.level.water[target.pos] || target.flying || MoonlightPainter.keepsBurning(target);
	}

	// 等凤凰和火焰之力结算后再试一次，附伤不会重复掷骰。
	@SubscribeEvent(event = AttackHitEvent.class, priority = -110)
	public static void igniteMelee(AttackHitEvent event) {
		Char attacker = event.getAttacker();
		Char victim = event.getDefender();
		if (!(attacker instanceof Mob) || attacker.alignment != Alignment.ENEMY
				|| victim.alignment != Alignment.ALLY || !attacker.isActive() || !victim.isActive()) return;
		AttackBundle attack = AttackBundle.active();
		if (attack == null || attack.getPrimaryDamage() != event.getDamage() || attack.rangedMobAttack) return;

		for (Mob mob : Dungeon.level.mobs) {
			if (mob instanceof FireCrystalFlower && mob.alignment == Alignment.ENEMY && mob.isActive()
					&& canIgnite(victim) && Random.Int(2) == 0) {
				Buff.affect(victim, Burning.class).reigniteAtLeast(victim, 4f, mob);
				return;
			}
		}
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
				|| (primary ? attack.rangedMobAttack
						: attacker instanceof Mob && !Dungeon.level.adjacent(pos, attacker.pos));
		// 这一下即使打醒了被麻痹或冻结的花，也不触发反击。
		boolean counter = paralysed == 0 && (primary || (attack == null && (ranged || info.getSource() == attacker)));
		super.damage(info);
		if (!counter || attacker == null || attacker == this || !attacker.isActive()
				|| info.getSource() instanceof ReflectedFireball) return;

		if (ranged && (distance(attacker) > viewDistance
				|| new Ballistica(pos, attacker.pos, Ballistica.PROJECTILE).collisionPos != attacker.pos)) return;
		// 踩在水中可以避开点燃，火球本身仍造成伤害。
		if (canIgnite(attacker)) {
			Buff.affect(attacker, Burning.class).reigniteFrom(attacker, this);
		}
		if (ranged) {
			if (sprite != null && sprite.parent != null && attacker.sprite != null
					&& (sprite.visible || attacker.sprite.visible)) {
				MagicMissile.boltFromChar(sprite.parent, MagicMissile.FIRE, sprite, attacker.pos, null);
			}
			strike(attacker, Char.combatRoll(3, 6), DamageType.FIRE, new ReflectedFireball());
		}
	}

	public static class ReflectedFireball {}
}
