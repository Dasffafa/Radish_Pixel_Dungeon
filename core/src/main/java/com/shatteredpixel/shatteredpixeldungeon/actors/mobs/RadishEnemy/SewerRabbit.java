package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.RegionalSprite;
import com.watabou.utils.Bundle;

public class SewerRabbit extends RegionalMob implements AttackBundle.WeaponRoller {
	{
		spriteClass = RegionalSprite.Rabbit.class;
		HP = HT = 12;
		minDamage = 1;
		maxDamage = 7;
		maxArmor = 2;
		delay = 1.5f;
		defenseSkill = 4;
		accuracy = 6;
		EXP = 3;
		maxLvl = 6;
	}

	private boolean primed;

	@Override
	public int damageRoll() {
		return primed ? maxDamage : super.damageRoll();
	}

	private static int maximum(KindOfWeapon weapon) {
		return weapon instanceof Weapon ? ((Weapon) weapon).augment.damageFactor(weapon.max()) : weapon.max();
	}

	@Override
	public int rollEquippedDamage(KindOfWeapon weapon) {
		if (!primed) return weapon.damageRoll(this);
		// 真实智能和巧匠可以交给怪物武器。保底取当前武器上限，沿用其最高掷点提示。
		weapon.recordWeaponRoll(weapon.min(), weapon.max(), weapon.max());
		return maximum(weapon);
	}

	@Override
	public int attackProc(Char enemy, int damage) {
		// 只在确认命中后改变状态，格挡和减伤不能让每一次攻击都触发保底。
		AttackBundle hit = AttackBundle.active();
		int base = hit == null ? damage : hit.getPrimaryDamage().getBaseDamage();
		int high = mobEquipment.weapon == null ? maxDamage : maximum(mobEquipment.weapon);
		primed = !primed && base < high;
		return super.attackProc(enemy, damage);
	}

	@Override
	public String description() {
		return super.description() + (primed ? "\n\n" + Messages.get(this, "ready") : "");
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("primed", primed);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		primed = bundle.getBoolean("primed");
	}
}
