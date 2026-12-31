/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2024 Evan Debenham
 *
 * Radish Pixel Dungeon
 * Copyright (C) 2026 TheCatist
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hex;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ArmoredStatue;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CausticSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalGuardian;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalWisp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM200;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Golem;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.DM175;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.StoneSpirit;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Slime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.stats.DM100H;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamagePipeline;
import com.shatteredpixel.shatteredpixeldungeon.events.CharFinalDamageEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.HitCheckEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.watabou.utils.Random;

import java.util.HashMap;

/**
 * 工程师的分类规则与两个职业被动。
 *
 * 「机械类」按怪物的类判断而不是给 Char.Property 加一项：这样不用改 Char.java，
 * 名单也集中在这一个文件里。
 */
public class EngineerRules {

	//机械类名单，子类一并算（DM-201 继承 DM-200，矮人王的魔像继承魔像）。
	//DM-300 和能量塔是头目战单位，不算
	private static final Class<?>[] MECHANICAL = {
			DM100.class, DM200.class, Golem.class, DM175.class, DM100H.class
	};

	//依赖工程师专属物品（脉冲法杖、多用军刀、金属零件、已骇入陷阱）的天赋，别的职业拿到也用不了
	private static final Talent[] ENGINEER_ONLY = {
			Talent.GENERAL_DISARM, Talent.PULSE_ENERGY,
			Talent.STRONG_PULSE, Talent.DISMANTLE_URGE, Talent.FAVORITE_WORK,
			Talent.COORDINATED_ACTION, Talent.ELECTRONIC_REPAIR
	};

	public static boolean isEngineer( Hero hero ) {
		return hero != null && hero.heroClass == HeroClasses.ENGINEER;
	}

	public static boolean isMechanicalClass( Class<?> actorClass ) {
		if (actorClass == null) return false;
		for (Class<?> cls : MECHANICAL) {
			if (cls.isAssignableFrom( actorClass )) return true;
		}
		return false;
	}

	public static boolean isMechanical( Char ch ) {
		return ch != null && isMechanicalClass( ch.getClass() );
	}

	// 仅给设计指定的两类小头目使用独立的沉沦效果，保留其它来源的友军转化免疫。
	public static class PulseEnthralled extends ScrollOfSirensSong.Enthralled { }

	private static Class<? extends ScrollOfSirensSong.Enthralled> enthrallEffect(Char target) {
		return target instanceof CrystalGuardian || target instanceof Elemental.NewbornFireElemental
				? PulseEnthralled.class : ScrollOfSirensSong.Enthralled.class;
	}

	public static boolean canEnthrall( Hero hero, Char target ) {
		return enthrallChance(hero, target) > 0;
	}

	private static float enthrallChance(Hero hero, Char target) {
		if (hero == null || !hero.hasSubClass(HeroSubClasses.HACKER)
				|| !(target instanceof Mob) || target.alignment != Char.Alignment.ENEMY
				|| target.isImmune(enthrallEffect(target))) return 0f;

		// 召唤守卫也是未着甲的活化石像。原本就能沉沦的目标不降低概率。
		boolean standard = isMechanical(target)
				|| (target instanceof Statue && !(target instanceof ArmoredStatue))
				|| target instanceof Elemental || target instanceof StoneSpirit
				|| target instanceof CrystalWisp || target instanceof CrystalGuardian
				|| (target instanceof Slime && !(target instanceof CausticSlime));
		if (!standard && !Char.hasProp(target, Char.Property.UNDEAD)
				&& !Char.hasProp(target, Char.Property.DEMONIC)) return 0f;

		int dark = hero.pointsInTalent(Talent.DARK_MAGIC);
		if (dark >= 3) return 0.25f;
		return standard || dark >= 2 ? 0.10f : 0.05f;
	}

	/** 职业被动：工程师对机械敌人的闪避 ×1.25。 */
	@SubscribeEvent(event = HitCheckEvent.class, priority = 0)
	public static void onHitCheck( HitCheckEvent event ) {
		if (event.getDefender() instanceof Hero && isEngineer( (Hero) event.getDefender() )
				&& isMechanical( event.getAttacker() )) {
			event.setEvasion( event.getEvasion() * 1.25f );
		}
	}

	/**
	 * 职业被动：机械敌人找工程师时，工程师潜行 +1（由常驻状态的 stealthBonus 提供）。
	 * 怪物是在自己的回合里读英雄潜行值的，所以看「当前正在行动的是谁」就知道是不是机械怪在找人。
	 */
	public static float stealthBonus( Hero hero ) {
		return isEngineer( hero ) && isMechanicalClass( Actor.getCurrentActorClass() ) ? 1f : 0f;
	}

	/**
	 * 脉冲效果的统一入口：脉冲法杖命中、「附着脉冲」触发都走这里。
	 * wandLevel 是脉冲法杖当时的等级。
	 */
	private static boolean enthrall(Hero hero, Mob target) {
		AllyBuff.affectAndLoot(target, hero, enthrallEffect(target));
		if (target.alignment != Char.Alignment.ALLY) return false;
		target.clearEnemy();
		if (target instanceof Elemental.NewbornFireElemental) {
			((Elemental.NewbornFireElemental) target).onPulseEnthralled();
		}
		return true;
	}

	@SubscribeEvent(event = CharFinalDamageEvent.class, priority = 100)
	public static void onServantKill(CharFinalDamageEvent event) {
		if (event.getHpAfter() > 0 || !(event.getTarget() instanceof Mob)) return;
		Hero hero = Dungeon.hero;
		if (hero == null || hero.pointsInTalent(Talent.DARK_MAGIC) < 4) return;
		Char attacker = event.getAttacker();
		DamageInfo info = DamagePipeline.activeInfo();
		if (attacker == null && info != null) attacker = info.getAttacker();
		if (attacker == null || attacker.alignment != Char.Alignment.ALLY
				|| attacker.buffs(ScrollOfSirensSong.Enthralled.class).isEmpty()) return;
		Mob victim = (Mob) event.getTarget();
		if (victim.alignment != Char.Alignment.ENEMY || victim.isImmune(ScrollOfSirensSong.Enthralled.class)
				|| victim.isAlive() || Random.Float() >= 0.15f) return;
		// 事件发生在 die 之前，沿用沉沦的掉落与经验结算，避免死亡后再生成一只带奖励的同类。
		int previousHP = victim.HP;
		victim.HP = victim.HT;
		if (!enthrall(hero, victim)) victim.HP = previousHP;
	}

	public static float pulseDuration(Hero src, int wandLevel) {
		return 2f + 1.5f * wandLevel + (src != null && src.hasTalent(Talent.STRONG_PULSE) ? 2f : 0f);
	}

	public static void applyPulse( Hero src, Char target, int wandLevel ) {
		if (!target.isAlive() || target.alignment != Char.Alignment.ENEMY) return;
		EngineerTalents.markCoordinated(target);
		float chance = enthrallChance(src, target);
		if (chance > 0 && Random.Float() < chance && enthrall(src, (Mob) target)) return;
		float duration = pulseDuration(src, wandLevel);
		if (src.hasTalent(Talent.DARK_MAGIC)) Buff.prolong(target, Hex.class, duration);
		if (isMechanical( target )) {
			Buff.prolong( target, Amok.class, duration );
		} else if (target.properties().contains( Char.Property.INORGANIC )) {
			Buff.prolong( target, Vertigo.class, duration );
		} else {
			Buff.prolong( target, Paralysis.class, duration );
		}
		int engineering = src.pointsInTalent( Talent.WAND_ENGINEERING );
		if (engineering >= 1) Buff.prolong( target, Weakness.class, duration );
		if (engineering >= 2) Buff.prolong( target, Vulnerable.class, duration );
	}

	/** 蜕变秘卷与「混乱变化」各有一份「只能给某职业」的名单，两处都来这里登记工程师的。 */
	public static void restrictToEngineer( HashMap<Talent, HeroClass> restricted ) {
		for (Talent talent : ENGINEER_ONLY) {
			restricted.put( talent, HeroClasses.ENGINEER );
		}
	}
}
