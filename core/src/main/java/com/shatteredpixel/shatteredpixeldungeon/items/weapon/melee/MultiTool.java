/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PhysicalEmpower;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerLoot;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerLoot.Source;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerRules;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerTalents;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoors;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TrapHack;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class MultiTool extends MeleeWeapon {

	public static final String AC_DISARM = "disarm";

	{
		image = ItemSpriteSheet.MULTITOOL;
		defaultAction = AC_DISARM;
		hitSound = Assets.Sounds.HIT_STAB;
		hitSoundPitch = 1.1f;
		tier = 1;
		unique = true;
		bones = false;
	}

	@Override
	public int max(int lvl) {
		return 7 + 2 * lvl;
	}

	@Override
	public int proc(Char attacker, Char defender, int damage) {
		Buff.affect(defender, Bleeding.class).inflict(
				Math.round((min() + 1) * Random.NormalFloat(1f, 1.5f)), attacker.getClass(), attacker);
		return super.proc(attacker, defender, damage);
	}

	@Override
	public String statsInfo() {
		int bleed = (levelKnown ? min() : min(0)) + 1;
		return Messages.get(this, levelKnown ? "stats_desc" : "typical_stats_desc", bleed, Math.round(bleed * 1.5f))
				+ "\n\n" + Messages.get(this, dismantleTime(Dungeon.hero, Source.DISMANTLE_HACKED_TRAP) == 0
						? "dismantle_free" : "dismantle_desc", dismantleTime(Dungeon.hero, Source.DISMANTLE_TRAP));
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_DISARM);
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		if (!AC_DISARM.equals(action)) return;

		GameScene.selectCell(new CellSelector.Listener() {
			@Override
			public String prompt() {
				return Messages.get(MultiTool.class, "prompt");
			}

			@Override
			public void onSelect(Integer cell) {
				if (cell == null || !hero.belongings.contains(MultiTool.this)) return;
				if (!dismantle(hero, cell)) GLog.w(Messages.get(MultiTool.class, "no_trap"));
			}
		});
	}

	private static int dismantleTime(Hero hero, Source source) {
		int rank = hero == null ? 0 : hero.pointsInTalent(Talent.EFFICIENT_DISMANTLING);
		if (rank >= 2 && source == Source.DISMANTLE_HACKED_TRAP) return 0;
		int base = source == Source.DISMANTLE_MECH ? 2 : 3;
		return rank > 0 ? base - 1 : base;
	}

	private boolean dismantle(Hero hero, int cell) {
		Level level = Dungeon.level;
		if (!level.insideMap(cell) || level.distance(hero.pos, cell) > 1) return false;

		int terrain = level.map[cell];
		boolean hacked = TrapHack.isHacked(level.traps.get(cell));
		// 矿洞首领房借用失效陷阱地形标记导电地板。
		boolean spent = terrain == Terrain.INACTIVE_TRAP && !(level instanceof CavesBossLevel);
		Source source;
		if (spent || hacked || (terrain == Terrain.PEDESTAL && hero.hasTalent(Talent.APART_ANYTHING))) {
			source = hacked ? Source.DISMANTLE_HACKED_TRAP : Source.DISMANTLE_TRAP;
			if (hero.hasTalent(Talent.GENERAL_DISARM)) {
				Buff.affect(hero, PhysicalEmpower.class).set(1 + hero.pointsInTalent(Talent.GENERAL_DISARM), 3);
			}
		} else if (hero.hasTalent(Talent.DISMANTLE_URGE)
				&& (terrain == Terrain.DOOR || terrain == Terrain.OPEN_DOOR)
				&& SpecialDoors.get(level, cell) == null) {
			source = Source.DISMANTLE_DOOR;
		} else {
			Char mech = Actor.findChar(cell);
			if (hero.pointsInTalent(Talent.DISMANTLE_URGE) < 2 || !EngineerRules.isMechanical(mech)
					|| mech.alignment != Char.Alignment.ENEMY || !mech.isAlive()
					|| mech.buff(EngineerTalents.Dismantled.class) != null) return false;
			Buff.affect(mech, EngineerTalents.Dismantled.class);
			Buff.prolong(mech, Cripple.class, 999999f);
			source = Source.DISMANTLE_MECH;
		}

		if (source != Source.DISMANTLE_MECH) {
			Level.set(cell, Terrain.EMPTY);
			GameScene.updateMap(cell);
			if (source == Source.DISMANTLE_DOOR) Dungeon.observe();
		}
		EngineerLoot.give(hero, EngineerLoot.parts(hero, source), EngineerLoot.energy(hero, source), cell);
		hero.busy();
		hero.spend(dismantleTime(hero, source));
		hero.sprite.operate(cell);
		Sample.INSTANCE.play(Assets.Sounds.UNLOCK);
		return true;
	}

	// 兼容旧存档中军刀放进背包时附加的空增益。
	public static class ConductiveLoot extends Buff {
		@Override
		public boolean act() {
			detach();
			return true;
		}
	}
}
