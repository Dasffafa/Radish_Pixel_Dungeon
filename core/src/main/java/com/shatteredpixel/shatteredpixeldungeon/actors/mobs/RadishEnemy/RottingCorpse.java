package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.events.CharFinalDamageEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.RegionalSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

public class RottingCorpse extends RegionalMob {
	{
		spriteClass = RegionalSprite.Corpse.class;
		HP = HT = 30;
		minDamage = 2;
		maxDamage = 6;
		minArmor = maxArmor = 1;
		baseSpeed = 0.75f;
		defenseSkill = 0;
		accuracy = 8;
		EXP = 4;
		maxLvl = 10;
		properties.add(Property.UNDEAD);
	}

	private int lost;

	// 监听实际扣血，包含致死的一击。先扣掉跨过的阈值，再处理相邻腐尸的连锁。
	@SubscribeEvent(event = CharFinalDamageEvent.class)
	public static void onWounded(CharFinalDamageEvent event) {
		if (event.getTarget() instanceof RottingCorpse) {
			((RottingCorpse) event.getTarget()).burst(event.getDamage());
		}
	}

	private void burst(int damage) {
		lost += damage;
		int times = lost / 15;
		lost %= 15;
		if (times == 0) return;
		for (int offset : PathFinder.NEIGHBOURS8) {
			Char victim = Actor.findChar(pos + offset);
			if (victim == null || !victim.isActive()) continue;
			// 同一击跨过两道阈值时，先逐次结算伤害，避免本次新施加的易伤放大第二跳。
			for (int i = 0; i < times && victim.isActive(); i++) {
				strike(victim, 2, DamageType.PHYSICAL_NO_ARMOR, this);
			}
			if (victim.isActive()) Buff.prolong(victim, Vulnerable.class, 2f);
		}
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("lost", lost);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		// 只迁移旧版自然生成的上限，保留陷阱等来源单独设置的数值。
		if (maxLvl == 8) maxLvl = 10;
		lost = bundle.getInt("lost");
	}
}
