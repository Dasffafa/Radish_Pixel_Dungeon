package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HealingBlocked;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DruidSunflowerSprite;
import com.watabou.utils.Bundle;

/** 德鲁伊召唤物：太阳花（远程吸血）。 */
public class DruidSunflower extends DruidPlant {

	{
		spriteClass = DruidSunflowerSprite.class;
	}

	public int grassTiles = 0;

	public float power = 1f;
	private int allyHealing = 0;

	@Override
	public int damageRoll() {
		return Math.round( (Char.combatRoll( 12, 20 ) + grassTiles) * power );
	}

	@Override
	public int attackSkill( Char target ) {
		Hero h = Dungeon.hero;
		return h == null ? 10 : Math.round( h.attackSkill( target ) * 1.5f );
	}

	@Override
	public int defenseSkill( Char enemy ) {
		return 0; // 闪避为零
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Char.combatRoll( 8, 12 ) + grassTiles;
	}

	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		// 吸取等量生命；自身满血则分给盟友
		int ownShare = Math.min( damage, Math.max( 0, HT - HP ) );
		// 仅分配真正溢出的部分，自己被禁疗时也不把被阻止的治疗转送给友军。
		heal(ownShare, false);
		int left = damage - ownShare;
		if (left > 0 && allyHealing < 200) {
			left = Math.min( left, 200 - allyHealing );
			java.util.ArrayList<Char> allies = new java.util.ArrayList<>();
			for (Char ch : Actor.chars()) {
				if (ch.alignment == Alignment.ALLY && ch != this && ch.isAlive()
						&& ch.HP < ch.HT && !HealingBlocked.isBlocked(ch)) {
					if (ch == Dungeon.hero && Dungeon.isChallenged(Challenges.DAMAGE_NO)) {
						// 先给英雄一次外源治疗，余量只在其他受伤的友军间分配。
						int healed = ch.heal(1, false);
						left -= healed;
						allyHealing += healed;
					} else {
						allies.add(ch);
					}
				}
			}
			allies.sort( java.util.Comparator.comparingInt( Char::id ) );
			while (left > 0 && !allies.isEmpty()) {
				int share = Math.max( 1, left / allies.size() );
				int before = left;
				for (Char ch : allies) {
					int give = ch.heal(Math.min(left, share), false);
					left -= give;
					allyHealing += give;
					if (left == 0) break;
				}
				if (left == before) break;
				allies.removeIf( ch -> ch.HP >= ch.HT );
			}
		}
		return damage;
	}

	private static final String GRASS = "grass";
	private static final String POWER = "power";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( GRASS, grassTiles );
		bundle.put( POWER, power );
		bundle.put( "ally_healing", allyHealing );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		grassTiles = bundle.getInt( GRASS );
		// 旧存档没有这个键，按未强化处理
		power = bundle.contains( POWER ) ? bundle.getFloat( POWER ) : 1f;
		allyHealing = bundle.getInt( "ally_healing" );
	}
}
