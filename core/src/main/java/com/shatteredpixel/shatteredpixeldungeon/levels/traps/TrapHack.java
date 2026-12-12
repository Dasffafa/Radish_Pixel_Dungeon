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
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerTalents;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.utils.PathFinder;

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
		if (terrain == Terrain.TRAP && isHacked(level.traps.get(cell))) return Terrain.flags[Terrain.EMPTY];
		return Terrain.flags[terrain];
	}

	public static void checkNearby(Hero hero) {
		if (!hero.hasSubClass(HeroSubClasses.HACKER)) return;
		for (Trap trap : Dungeon.level.traps.values()) {
			if (!isHacked(trap) || !(trap instanceof WornDartTrap || trap.getClass() == PoisonDartTrap.class)) continue;
			for (int offset : PathFinder.NEIGHBOURS8) {
				Char enemy = Actor.findChar(trap.pos + offset);
				if (enemy != null && enemy.isAlive() && enemy.alignment == Char.Alignment.ENEMY) {
					trap.trigger();
					break;
				}
			}
		}
	}

	public static boolean canTrigger(Trap trap, Char ch) {
		if (ch == null) return true;
		if (isHacked(trap)) {
			if (ch.alignment != Char.Alignment.ENEMY) return false;
			EngineerTalents.markCoordinated(ch);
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
