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

package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerTalents;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.custom.utils.RangeMap;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;

public class TrapHack {

	public static boolean isHacked(Trap trap) {
		return trap != null && trap.active && trap.hacked;
	}

	public static void hack(Trap trap) {
		if (trap == null || !trap.active || isHacked(trap)) return;
		trap.hacked = true;
		Dungeon.level.discover(trap.pos);
		GameScene.updateMap(trap.pos);
		GLog.p(Messages.get(TrapHack.class, "success", trap.name()));
	}

	public static int terrainFlags(Level level, int cell, int terrain) {
		if (terrain == Terrain.TRAP) {
			Trap trap = level.traps.get(cell);
			if (isHacked(trap) || trap instanceof DragonScaleTrap) return Terrain.flags[Terrain.EMPTY];
		}
		return Terrain.flags[terrain];
	}

	static boolean hackerActive() {
		return Dungeon.hero != null && Dungeon.hero.hasSubClass(HeroSubClasses.HACKER);
	}

	private static boolean ranged(Trap trap) {
		return trap instanceof WornDartTrap || trap.getClass() == PoisonDartTrap.class
				|| trap instanceof GrimTrap || trap instanceof DisintegrationTrap;
	}

	static int radius(Trap trap) {
		if (ranged(trap)) return 2;
		if (trap instanceof ToxicTrap || trap instanceof ConfusionTrap || trap instanceof CorrosionTrap
				|| trap instanceof BlazingTrap || trap instanceof BurningTrap || trap instanceof ChillingTrap
				|| trap instanceof ExplosiveTrap || trap instanceof FrostTrap || trap instanceof OozeTrap
				|| trap instanceof PitfallTrap || trap instanceof ShockingTrap || trap instanceof StormTrap
				|| trap instanceof GeyserTrap || trap instanceof FlockTrap || trap instanceof SummoningTrap
				|| trap instanceof DistortionTrap || trap instanceof RockfallTrap) return 1;
		return 0;
	}

	private static boolean repeated(Trap trap) {
		return trap instanceof FlashingTrap || trap instanceof GrippingTrap || trap instanceof GatewayTrap;
	}

	private static float now() {
		// 存档会把 Actor 时间轴的整回合部分移入 Statistics.duration。
		return Statistics.duration + Actor.now();
	}

	static float cooldown(Trap trap) {
		return Math.max(0, trap.readyAt - now());
	}

	private static boolean inRange(Trap trap, Char ch, int radius) {
		if (ch.alignment != Char.Alignment.ENEMY || Dungeon.level.distance(trap.pos, ch.pos) > radius
				|| !ch.isAlive()) return false;
		return !ranged(trap) || ch.pos == trap.pos
				|| new Ballistica(trap.pos, ch.pos, Ballistica.PROJECTILE).collisionPos == ch.pos;
	}

	private static Char nearbyEnemy(Trap trap, int radius) {
		for (Char ch : Actor.chars()) {
			if (inRange(trap, ch, radius)) return ch;
		}
		return null;
	}

	static boolean beginActivation(Trap trap) {
		if (ranged(trap) && nearbyEnemy(trap, 2) == null) return false;
		if (trap instanceof RockfallTrap && ((RockfallTrap) trap).rockCells().contains(Dungeon.hero.pos)) {
			trap.waitingForHero = true;
			return false;
		}
		if (repeated(trap)) {
			if (cooldown(trap) > 0) return false;
			trap.readyAt = now() + 10f;
		}
		return true;
	}

	private static boolean timeStopped(Hero hero) {
		return hero.buff(TimekeepersHourglass.timeFreeze.class) != null || hero.buff(Swiftthistle.TimeBubble.class) != null;
	}

	public static void checkNearby(Hero hero) {
		if (!hero.hasSubClass(HeroSubClasses.HACKER) || timeStopped(hero)) return;
		for (Trap trap : Dungeon.level.traps.valueList()) {
			if (!isHacked(trap) || Dungeon.level.traps.get(trap.pos) != trap) continue;
			int radius = radius(trap);
			if (trap.waitingForHero) {
				trap.trigger();
			} else if (radius > 0) {
				Char enemy = nearbyEnemy(trap, radius);
				if (enemy != null) trap.trigger(enemy);
			}
		}
	}

	// 高速敌人可能在两次英雄行动之间穿过整个感应区，不能只在英雄回合扫描。
	public static void onEntered(Char ch) {
		if (!hackerActive() || !ch.isAlive() || timeStopped(Dungeon.hero)) return;
		if (ch == Dungeon.hero) {
			for (Trap trap : Dungeon.level.traps.valueList()) {
				if (isHacked(trap) && trap.waitingForHero && Dungeon.level.traps.get(trap.pos) == trap) {
					trap.trigger();
				}
			}
		} else if (ch.alignment == Char.Alignment.ENEMY) {
			int pos = ch.pos;
			for (int cell : RangeMap.centeredRect(pos, 2, 2)) {
				if (pos != ch.pos || !ch.isAlive()) break;
				Trap trap = Dungeon.level.traps.get(cell);
				if (!isHacked(trap) || trap.waitingForHero) continue;
				int radius = radius(trap);
				if (radius > 0 && inRange(trap, ch, radius)) trap.trigger(ch);
			}
		}
	}

	static void enrage(int pos, int radius) {
		for (Char ch : Actor.chars()) {
			if (ch.alignment == Char.Alignment.ENEMY && Dungeon.level.distance(ch.pos, pos) <= radius
					&& ch.isAlive()) Buff.prolong(ch, Amok.class, 10f);
		}
	}

	static void corrupt(Mob mob) {
		// 伪装中的怪物可能以中立阵营生成，不能按初始阵营排除它。
		if (mob != null && !Char.hasProp(mob, Char.Property.NPC)) {
			Buff.affect(mob, Corruption.class);
			if (mob.alignment == Char.Alignment.ALLY) mob.clearEnemy();
		}
	}

	static String description(Trap trap) {
		if (!isHacked(trap)) return "";
		String text = "\n\n" + Messages.get(TrapHack.class, "hacked");
		if (!hackerActive()) return text;
		String effect;
		if (ranged(trap)) effect = "ranged";
		else if (trap instanceof RockfallTrap) effect = trap.waitingForHero ? "waiting" : "rockfall";
		else if (trap instanceof SummoningTrap || trap instanceof DistortionTrap) effect = "summoning";
		else if (radius(trap) == 1) effect = "nearby";
		else if (trap instanceof AlarmTrap) effect = "alarm";
		else if (trap instanceof GuardianTrap) effect = "guardian";
		else if (repeated(trap)) {
			int turns = (int) Math.ceil(cooldown(trap));
			if (turns > 0) return text + " " + Messages.get(TrapHack.class, "cooling", turns);
			effect = "repeat";
		} else return text;
		return text + " " + Messages.get(TrapHack.class, effect);
	}

	public static boolean canTrigger(Trap trap, Char ch) {
		if (trap instanceof DragonScaleTrap && ch != null && (ch.flying || ch.alignment != Char.Alignment.ENEMY)) return false;
		if (ch == null) return true;
		if (isHacked(trap)) {
			if (ch.alignment != Char.Alignment.ENEMY) return false;
			if (hackerActive() && cooldown(trap) > 0) return false;
		} else if (ch == Dungeon.hero && !trap.visible
				&& ch.buff(EngineerTalents.Vigilance.class) != null) {
			ch.buff(EngineerTalents.Vigilance.class).detach();
			Dungeon.level.discover(trap.pos);
			GameScene.updateMap(trap.pos);
			return false;
		}
		return true;
	}

	private static int repairCost(Hero hero) {
		return 6 - hero.pointsInTalent(Talent.ELECTRONIC_REPAIR);
	}

	public static boolean offerRepair(Hero hero, Trap trap) {
		if (trap.active || !hero.hasTalent(Talent.ELECTRONIC_REPAIR)) return false;
		int cost = repairCost(hero);
		if (Dungeon.energy < cost) {
			GLog.w(Messages.get(TrapHack.class, "shortage", cost));
			return false;
		}
		Game.runOnRenderThread(() -> GameScene.show(new WndOptions(trap.name(),
				Messages.get(TrapHack.class, "repair", cost),
				Messages.get(TrapHack.class, "yes"), Messages.get(TrapHack.class, "no")) {
			@Override
			protected void onSelect(int index) {
				if (index == 0) repair(hero, trap, cost);
			}
		}));
		return true;
	}

	private static void repair(Hero hero, Trap trap, int cost) {
		if (hero != Dungeon.hero || !hero.isAlive() || !hero.hasTalent(Talent.ELECTRONIC_REPAIR)
				|| Dungeon.energy < cost || trap.active || Dungeon.level.traps.get(trap.pos) != trap
				|| Dungeon.level.map[trap.pos] != Terrain.INACTIVE_TRAP) return;
		Dungeon.energy -= cost;
		trap.active = true;
		Level.set(trap.pos, Terrain.TRAP);
		hack(trap);
	}
}
