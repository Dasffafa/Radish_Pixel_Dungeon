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
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.RegionalSprite;
import com.watabou.utils.Random;

public class FireCrystalFlower extends RegionalMob {
	// 警戒范围只管主动发现敌人，受击时仍按独立射程回击。
	private static final int COUNTER_RANGE = 8;

	{
		spriteClass = RegionalSprite.Flower.class;
		HP = HT = 120;
		minDamage = 12;
		maxDamage = 24;
		minArmor = 4;
		maxArmor = 8;
		baseSpeed = 0f;
		viewDistance = 1;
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

	boolean canFireAt(Char target) {
		return distance(target) <= COUNTER_RANGE
				&& new Ballistica(pos, target.pos, Ballistica.PROJECTILE).collisionPos == target.pos;
	}

	@Override
	public void damage(DamageInfo info) {
		if (!isActive()) return;
		// 引导弹仍是印刻者打中花，只有花的回击改向烙印目标。
		boolean guided = info.getSource() instanceof Deminion.FlowerBolt;
		Char attacker = guided ? Dungeon.hero : info.getAttacker();
		AttackBundle attack = AttackBundle.active();
		boolean primary = attack != null && attack.getPrimaryDamage() == info;
		// 逆转未命中时的补伤不经过攻击包。长柄怪物隔格补伤仍是近战。
		boolean melee = info.getSourceItem() instanceof MeleeWeapon && info.getSource() == attacker;
		// 投掷、卡牌和魔杖即使贴身使用也会反弹。
		boolean ranged = guided || info.getSourceItem() instanceof MissileWeapon
				|| info.getSourceItem() instanceof Wand || info.getSource() instanceof Card
				|| (primary ? attack.rangedMobAttack
						: !melee && attacker instanceof Mob && !Dungeon.level.adjacent(pos, attacker.pos));
		// 这一下即使打醒了被麻痹或冻结的花，也不触发反击。
		boolean counter = attacker != null && attacker != this && paralysed == 0
				&& (primary || (attack == null && (ranged || info.getSource() == attacker)))
				&& !(alignment == Alignment.ALLY && attacker.alignment == Alignment.ALLY)
				&& !isCharmedBy(attacker)
				// 烙印附伤与原法术分开结算，同一次施法只还击一次。
				&& !(info.getSource() instanceof Deminion.DeminionCritClass);
		super.damage(info);
		if (!counter || !attacker.isActive()
				|| info.getSource() instanceof ReflectedFireball) return;

		if (ranged && !canFireAt(attacker)) return;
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
