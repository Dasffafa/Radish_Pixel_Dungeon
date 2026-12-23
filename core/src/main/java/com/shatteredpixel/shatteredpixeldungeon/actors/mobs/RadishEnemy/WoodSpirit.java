package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.RegionalSprite;
import com.watabou.utils.Bundle;

public class WoodSpirit extends RegionalMob implements AttackBundle.WeaponRoller {
	{
		spriteClass = RegionalSprite.Spirit.class;
		HP = HT = 120;
		minDamage = 4;
		maxDamage = 12;
		maxArmor = 4;
		defenseSkill = 10;
		accuracy = 18;
		EXP = 8;
		maxLvl = 17;
	}

	public static void trampled(Level level, int cell) {
		if (Dungeon.level != level) return;
		for (Mob mob : level.mobs) {
			if (!(mob instanceof WoodSpirit) || !mob.isActive()) continue;
			// 踩踏者可能刚移动，旧视野既可能过期，也可能尚未计算。
			boolean[] sight = new boolean[level.length()];
			level.updateFieldOfView(mob, sight);
			if (!sight[cell]) continue;
			WoodSpirit spirit = (WoodSpirit) mob;
			spirit.heal(10);
			spirit.minDamage++;
			spirit.maxDamage++;
		}
	}

	@Override
	public int rollEquippedDamage(KindOfWeapon weapon) {
		return weapon.damageRoll(this) + (minDamage - 4);
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("growth", minDamage - 4);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		int growth = bundle.getInt("growth");
		minDamage = 4 + growth;
		maxDamage = 12 + growth;
	}
}
