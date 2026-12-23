package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

// 新怪的面板和攻击共用同一组基础数值，查看图鉴时不试掷伤害。
public abstract class RegionalMob extends Mob {

	protected int minDamage, maxDamage, minArmor, maxArmor, accuracy;
	protected float delay = 1f;

	@Override
	public int damageRoll() {
		return Char.combatRoll(minDamage, maxDamage);
	}

	@Override
	public int attackSkill(Char target) {
		return accuracy;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Char.combatRoll(minArmor, maxArmor);
	}

	@Override
	public float attackDelay() {
		return super.attackDelay() * delay;
	}

	public String[] baseStats() {
		return new String[]{minDamage + "-" + maxDamage, minArmor + "-" + maxArmor, String.valueOf(accuracy)};
	}

	@Override
	protected String heroKilledMessage() {
		return Messages.get(this, "kill");
	}

	// 主攻击由 Char.attack 结算死亡，独立触发的技能才在此处理。
	protected void strike(Char target, int amount, DamageType type, Object source) {
		if (target == null || !target.isActive()) return;
		target.damage(DamageInfo.of(amount, type, this, source));
		if (target == Dungeon.hero && !target.isAlive()) {
			Dungeon.fail(getClass());
			GLog.n(heroKilledMessage());
		}
	}
}
