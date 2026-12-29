package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.dicemage.DiceMageSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deminion;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Profane;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRetribution;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfPsionicBlast;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;

// 火晶花和鳄鱼只回应非贴身的直接攻击，不能让余伤、反击弹或同一次攻击的附伤触发第二次。
public final class RangedReaction {

	private RangedReaction() {}

	public static Char attacker(DamageInfo info) {
		Char attacker = info.getAttacker();
		Object src = info.getSource();
		if (attacker == null && src instanceof DiceMageSpell) attacker = Dungeon.hero;
		if (attacker == null || src instanceof FireCrystalFlower.ReflectedFireball
				|| src instanceof ScrollOfRetribution || src instanceof ScrollOfPsionicBlast
				|| src instanceof Deminion.DeminionCritClass) return null;

		AttackBundle attack = AttackBundle.active();
		if (attack != null) return attack.getPrimaryDamage() == info ? attacker : null;
		if (info.isDoT() || src instanceof Buff || src instanceof Blob) return null;
		return info.isPhysical() || info.isMagical() || src == attacker ? attacker : null;
	}

	public static boolean canReact(Mob mob, Char attacker) {
		if (attacker == null || attacker == mob || !attacker.isActive() || !mob.isActive()
				|| mob.paralysed != 0 || mob.isInvulnerable(attacker.getClass())
				|| mob.isCharmedBy(attacker) || mob.canAttack(attacker)) return false;
		for (Char ch : Actor.chars()) {
			if (ch == mob || !ch.isActive() || ch.invisible > 0 || mob.isCharmedBy(ch)) continue;
			if (ch.alignment == Char.Alignment.NEUTRAL || (ch.alignment == mob.alignment
					&& mob.buff(Amok.class) == null && ch.buff(StoneOfAggression.Aggression.class) == null)) continue;
			if (mob.distance(ch) <= mob.viewDistance && mob.canAttack(ch) && Dungeon.level.canSeeNow(mob, ch.pos)
					&& (ch != Dungeon.hero || !Profane.hides(mob, Dungeon.hero))) return false;
		}
		return true;
	}
}
