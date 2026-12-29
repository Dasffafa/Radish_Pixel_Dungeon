/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2024 Evan Debenham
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
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Calm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CriticalAttack;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.RoyalGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Taijutsu;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;

public class DisarmingTrap extends Trap{

	{
		color = RED;
		shape = LARGE_DOT;
	}

	@Override
	public void activate() {
		Heap heap = Dungeon.level.heaps.get( pos );

		if (heap != null && heap.type == Heap.Type.HEAP){

			int cell = destination(false);
			if (cell != -1) {
				TeleportationTrap.moveItem(heap, cell).seen = true;
				for (int i : PathFinder.NEIGHBOURS9) Dungeon.level.visited[cell+i] = true;
				GameScene.updateFog();
				teleportEffect();
			}
		}

		Char target = Actor.findChar(pos);
		if (target instanceof Statue) {
			target.die(this);
			teleportEffect();
		} else if (target instanceof RoyalGuard && !target.flying) {
			RoyalGuard guard = (RoyalGuard) target;
			if (guard.equipment() == null) return;
			if (guard.equipment().cursed) {
				if (Dungeon.level.heroFOV[pos]) GLog.w(Messages.get(this, "guard_cursed"));
				return;
			}
			int cell = destination(true);
			if (cell == -1) {
				if (Dungeon.level.heroFOV[pos]) GLog.w(Messages.get(this, "guard_no_space"));
				return;
			}
			KindOfWeapon weapon = guard.takeWeapon();
			if (weapon == null) {
				// 祭坛卫兵的第一把武器只用于战斗，没有可供拾取的原件，也不能标记落点。
				teleportEffect();
				if (Dungeon.level.heroFOV[pos]) GLog.w(Messages.get(this, "guard_vanish"));
			} else {
				teleportWeapon(weapon, cell);
				GLog.w(Messages.get(this, "guard_disarm"));
			}
		} else if (target == Dungeon.hero && !Dungeon.hero.flying) {
			Hero hero = Dungeon.hero;
			KindOfWeapon weapon = hero.belongings.equippedWeapon();
			if (weapon == null || weapon.cursed) return;
			int cell = destination(true);
			if (cell == -1) return;
			hero.belongings.setWeapon(null);
			Dungeon.quickslot.clearItem(weapon);
			weapon.updateQuickslot();

			teleportWeapon(weapon, cell);
			if (weapon instanceof Taijutsu) {
				if (hero.buff(Calm.class) != null) hero.buff(Calm.class).detach();
				if (hero.buff(CriticalAttack.class) != null) hero.buff(CriticalAttack.class).detach();
			}
			GLog.w(Messages.get(this, "disarm"));
		}
	}

	private int destination(boolean weapon) {
		int fallback = -1;
		if (weapon) PathFinder.buildDistanceMap(pos, Dungeon.level.passable);
		for (int i = 0; i < 20; i++) {
			int cell = Dungeon.level.randomRespawnCell(null);
			if (cell == -1 || cell == pos || !Dungeon.level.insideMap(cell)
					|| !Dungeon.level.passable[cell] || Dungeon.level.pit[cell]
					|| Dungeon.level.traps.get(cell) != null || Actor.findChar(cell) != null) continue;
			Heap heap = Dungeon.level.heaps.get(cell);
			if (heap != null && heap.type != Heap.Type.HEAP) continue;
			if (!weapon) return cell;
			int distance = PathFinder.distance[cell];
			if (distance >= 10 && distance <= 20) return cell;
			if (distance != Integer.MAX_VALUE) fallback = cell;
		}
		return fallback;
	}

	private void teleportWeapon(KindOfWeapon weapon, int cell) {
		Dungeon.level.drop(weapon, cell).seen = true;
		for (int i : PathFinder.NEIGHBOURS9) Dungeon.level.mapped[cell+i] = true;
		GameScene.updateFog(cell, 1);
		teleportEffect();
	}

	private void teleportEffect() {
		Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
		CellEmitter.get(pos).burst(Speck.factory(Speck.LIGHT), 4);
	}
}
