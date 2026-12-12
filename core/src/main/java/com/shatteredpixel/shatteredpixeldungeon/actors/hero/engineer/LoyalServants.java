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
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Piranha;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayDeque;
import java.util.List;

/**
 * 「忠诚仆从」：首次进入新的一层时，把上一层还活着的友方单位带过去。
 */
public class LoyalServants {

	public static void hold(Level from, LevelTransition dest, List<Mob> companions) {
		if (dest == null || dest.destBranch == null || Dungeon.hero == null) return;
		int rank = Dungeon.hero.pointsInTalent(Talent.LOYAL_SERVANTS);
		if (rank <= 0 || Dungeon.levelHasBeenGenerated(dest.destDepth, dest.destBranch)) return;

		// 常规随从已由 Mob.holdAllies 收走，余下的友军只在首次正常换层时判定一次。
		for (Mob mob : from.mobs.toArray(new Mob[0])) {
			if (mob.alignment != Char.Alignment.ALLY || !mob.isAlive() || mob instanceof Piranha
					|| Char.hasProp(mob, Char.Property.IMMOVABLE) || Char.hasProp(mob, Char.Property.BOSS)) continue;
			if (rank >= 4 || Random.Int(4) < rank) {
				mob.clearEnemy();
				from.mobs.remove(mob);
				companions.add(mob);
			}
		}
	}

	// 周边八格被占满时，优先在入口房间内找可达的空位，避免让随从叠在英雄脚下。
	public static int findSpace(Level level, int origin, Mob ally) {
		Room room = level instanceof RegularLevel ? ((RegularLevel) level).room(origin) : null;
		boolean large = Char.hasProp(ally, Char.Property.LARGE);
		boolean[] visited = new boolean[level.length()];
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		queue.add(origin);
		visited[origin] = true;
		int fallback = -1;
		while (!queue.isEmpty()) {
			int current = queue.removeFirst();
			for (int offset : PathFinder.NEIGHBOURS8) {
				int next = current + offset;
				if (!level.insideMap(next) || visited[next] || !level.passable[next] || level.avoid[next]) continue;
				visited[next] = true;
				queue.addLast(next);
				if (level.solid[next] || (large && !level.openSpace[next]) || level.findMob(next) != null) continue;
				if (room == null || room.inside(level.cellToPoint(next))) return next;
				if (fallback < 0) fallback = next;
			}
		}
		return fallback >= 0 ? fallback : origin;
	}
}
