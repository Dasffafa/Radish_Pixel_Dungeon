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

package com.shatteredpixel.shatteredpixeldungeon.items.wands;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PhysicalEmpower;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerLoot.Source;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerLoot;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerPassive;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerRules;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerTalents;
import com.shatteredpixel.shatteredpixeldungeon.custom.utils.RangeMap;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoors;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TrapHack;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;

/**
 * 脉冲法杖：工程师的初始法杖。
 *
 * 放在 items.wands 包里是因为它要改充能器的充能因数，那个字段只在包内可见。
 */
public class PulseWand extends Wand {

	public static final String AC_DISARM = "disarm";

	{
		image = ItemSpriteSheet.PULSE;
		collisionProperties = Ballistica.PROJECTILE;

		unique = true;
		bones = false;
	}

	@Override
	public java.util.ArrayList<String> actions(Hero hero) {
		java.util.ArrayList<String> actions = super.actions(hero);
		actions.add(AC_DISARM);
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		if (!AC_DISARM.equals(action)) return;

		int cell = hero.pos;
		int terrain = Dungeon.level.map[cell];
		Trap trap = Dungeon.level.traps.get(cell);
		boolean hacked = TrapHack.isHacked(trap);
		if (Dungeon.depth != 15 && (terrain == Terrain.INACTIVE_TRAP || hacked
				|| (terrain == Terrain.PEDESTAL && hero.hasTalent(Talent.APART_ANYTHING)))) {
			Source source = hacked ? Source.DISMANTLE_HACKED_TRAP : Source.DISMANTLE_TRAP;
			int count = 1;
			clearCell(cell);
			for (int offset : PathFinder.NEIGHBOURS4) {
				int adjacent = cell + offset;
				if (Dungeon.level.map[adjacent] == Terrain.INACTIVE_TRAP) {
					clearCell(adjacent);
					count++;
				}
			}
			if (hero.hasTalent(Talent.GENERAL_DISARM)) {
				Buff.affect(hero, PhysicalEmpower.class).set(1 + hero.pointsInTalent(Talent.GENERAL_DISARM), 3);
			}
			finishDisarm(hero, source, count, cell, 2f);
			return;
		}
		if (hero.hasTalent(Talent.DISMANTLE_URGE)) {
			Char mech = hero.pointsInTalent(Talent.DISMANTLE_URGE) >= 2 ? findAdjacentMech(cell) : null;
			if (mech != null) {
				Buff.affect(mech, EngineerTalents.Dismantled.class);
				Buff.prolong(mech, Cripple.class, 999999f);
				finishDisarm(hero, Source.DISMANTLE_MECH, 1, mech.pos, 2f);
				return;
			}
			int door = findAdjacentDoor(cell);
			if (door != -1) {
				clearCell(door);
				Dungeon.observe();
				finishDisarm(hero, Source.DISMANTLE_DOOR, 1, door, 3f);
				return;
			}
		}
		GLog.w(Messages.get(this, "no_trap"));
	}

	private static void clearCell(int cell) {
		Level.set(cell, Terrain.EMPTY);
		GameScene.updateMap(cell);
	}

	private static void finishDisarm(Hero hero, Source source, int count, int cell, float turns) {
		EngineerLoot.give(hero, count * EngineerLoot.parts(hero, source), EngineerLoot.energy(hero, source), cell);
		hero.sprite.operate(cell);
		Sample.INSTANCE.play(Assets.Sounds.UNLOCK);
		hero.spendAndNext(turns);
	}

	private int findAdjacentDoor(int pos) {
		if (ordinaryDoor(pos)) return pos;
		for (int offset : PathFinder.NEIGHBOURS4) {
			if (ordinaryDoor(pos + offset)) return pos + offset;
		}
		return -1;
	}

	private boolean ordinaryDoor(int cell) {
		int terrain = Dungeon.level.map[cell];
		return (terrain == Terrain.DOOR || terrain == Terrain.OPEN_DOOR)
				&& SpecialDoors.get(Dungeon.level, cell) == null;
	}

	private Char findAdjacentMech(int pos) {
		for (int offset : PathFinder.NEIGHBOURS8) {
			Char ch = Actor.findChar(pos + offset);
			if (EngineerRules.isMechanical(ch) && ch.alignment == Char.Alignment.ENEMY
					&& ch.buff(EngineerTalents.Dismantled.class) == null) return ch;
		}
		return null;
	}

	@Override
	public void onZap(Ballistica attack) {
		Hero hero = curUser;
		int cell = attack.collisionPos;
		int[] cells = hero.hasSubClass(HeroSubClasses.HACKER)
				? RangeMap.centeredRect(cell, 1, 1) : new int[]{cell};
		int field = hero.pointsInTalent(Talent.ELECTRIC_CHARGE);
		Trap repair = null;
		for (int hit : cells) {
			if (!Dungeon.level.insideMap(hit) || Dungeon.level.solid[hit]) continue;
			Char enemy = Actor.findChar(hit);
			if (enemy != null && enemy.alignment == Char.Alignment.ENEMY) {
				EngineerRules.applyPulse(hero, enemy, level());
				partialCharge += 0.05f * hero.pointsInTalent(Talent.BACKFIRE);
			}
			if (field >= 2 || (field == 1 && hit == cell)) {
				GameScene.add(Blob.seed(hit, field, Electricity.class));
			}
			Trap trap = Dungeon.level.traps.get(hit);
			if (trap == null) continue;
			if (trap.active) TrapHack.hack(trap);
			else if (hit == cell || repair == null) repair = trap;
		}
		if (repair != null && !isTwinCast()) TrapHack.offerRepair(hero, repair);
		int shielding = 4 * hero.pointsInTalent(Talent.PULSE_ENERGY);
		if (shielding > 0) Buff.affect(hero, Barrier.class).setShield(shielding);
	}

	@Override
	public int initialCharges() {
		return 1;
	}

	@Override
	public int level() {
		return Dungeon.hero == null ? 0 : Dungeon.hero.lvl / 5;
	}

	@Override
	public void updateLevel() {
		updateCapacity(Dungeon.hero);
	}

	private void updateCapacity(Hero owner) {
		maxCharges = owner != null && owner.pointsInTalent(Talent.WAND_ENGINEERING) >= 3 ? 2 : 1;
		curCharges = Math.min( curCharges, maxCharges );
	}

	@Override
	public void charge( Char owner ) {
		// 读档时背包先于 Dungeon.hero 恢复，必须从实际持有者取天赋。
		if (owner instanceof Hero) updateCapacity((Hero) owner);
		super.charge( owner );
		charger.setScaleFactor( 0.75f );
	}

	@Override
	public void charge( Char owner, float scale ) {
		charge( owner );
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public void onHit( MagesStaff staff, Char attacker, Char defender, int damage ) {
	}

	/** 点天赋时调用（Talent.onTalentUpgraded）：「杖构工学」+3 把充能上限提到 2。 */
	public static void onTalentUpgraded( Hero hero, Talent talent ) {
		if (talent == Talent.WAND_ENGINEERING) {
			PulseWand wand = hero.belongings.getItem( PulseWand.class );
			if (wand != null) wand.updateCapacity(hero);
		}
	}

	/** 工程师身上没有脉冲法杖、也没发过时补发一根（旧存档）。由常驻状态每回合调用，要足够便宜。 */
	public static void ensureGranted( Hero hero ) {
		EngineerPassive passive = hero.buff( EngineerPassive.class );
		if (passive == null || passive.pulseWandGranted) return;
		if (hero.belongings.getItem( PulseWand.class ) == null) {
			PulseWand wand = new PulseWand();
			wand.identify();
			if (!wand.collect()) return;
		}
		passive.pulseWandGranted = true;
		Buff.detach( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Pulse.class );
	}
}
