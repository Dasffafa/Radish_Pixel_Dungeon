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

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM200;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM201;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Golem;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.DM175;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public class SummoningBeacon extends ArmorAbility {

	{
		baseChargeUse = 65;
	}

	@Override
	protected void activate(ClassArmor armor, Hero hero, Integer target) {
		Beacon beacon = new Beacon();
		beacon.pos = hero.pos;
		beacon.depth = Dungeon.depth;
		beacon.branch = Dungeon.branchId;
		if (!beacon.attachTo(hero)) return;
		beacon.delayArrival();
		armor.charge -= chargeUse(hero);
		hero.busy();
		hero.spend(Actor.TICK);
		hero.sprite.operate(hero.pos);
		Sample.INSTANCE.play(Assets.Sounds.BEACON);
		Item.updateQuickslot();
	}

	public static class Beacon extends Buff {
		{
			actPriority = HERO_PRIO + 1;
			revivePersists = true;
		}

		private int pos;
		private int depth;
		private String branch;
		private Emitter emitter;
		private int survivors = -1;
		private boolean pushed;

		private void delayArrival() {
			spendConstant(3f);
		}

		private boolean here() {
			return depth == Dungeon.depth && branch != null && branch.equals(Dungeon.branchId);
		}

		@Override
		public void fx(boolean on) {
			if (emitter != null) {
				emitter.on = false;
				emitter = null;
			}
			if (on && here() && Dungeon.level.insideMap(pos)) {
				emitter = CellEmitter.center(pos);
				emitter.pour(MagicMissile.WardParticle.UP, 0.05f);
			}
		}

		@Override
		public boolean act() {
			if (!here()) {
				spendConstant(TICK);
				return true;
			}
			if (!Dungeon.level.insideMap(pos)) {
				detach();
				return true;
			}
			if (survivors > 0) {
				diactivate();
				return true;
			}
			Hero hero = (Hero) target;
			int leap = hero.pointsInTalent(Talent.VIOLENT_LEAP);
			if (leap > 0 && !pushed) {
				// 击退由优先级更高的 Pushing 完成，在同一时刻重新找空位。
				pushed = true;
				repel(hero, leap);
				return true;
			}
			pushed = false;
			int rank = hero.pointsInTalent(Talent.SKYNET);
			boolean second = survivors == 0;
			int count = second ? Random.IntRange(1, Math.max(1, rank - 1))
					: Random.IntRange(rank >= 2 ? 3 : 2, rank == 0 ? 3 : 4);
			survivors = 0;
			boolean reserve = !second && rank >= 3;
			Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
			int spawned = 0;
			while (spawned < count && summon(hero, reserve)) spawned++;
			if (!reserve || spawned == 0) detach();
			else if (survivors > 0) diactivate();
			else spendConstant(TICK);
			return true;
		}

		private void repel(Hero hero, int rank) {
			for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
				if (mob.alignment != Char.Alignment.ENEMY || !mob.isAlive()
						|| Dungeon.level.distance(pos, mob.pos) > 1) continue;
				int damage = Random.IntRange(5 + 5 * rank, 5 + 10 * rank);
				mob.damage(new DamageInfo(damage, DamageType.PHYSICAL, hero));
				if (!mob.isAlive()) continue;
				Buff.prolong(mob, Paralysis.class, 3 + rank / 2);
				int dest = mob.pos + (mob.pos - pos);
				if (mob.pos == pos) {
					ArrayList<Integer> free = cells(Char.hasProp(mob, Char.Property.LARGE));
					if (free.isEmpty()) continue;
					dest = Random.element(free);
				}
				if (Dungeon.level.insideMap(dest)) {
					Ballistica line = new Ballistica(mob.pos, dest, Ballistica.PROJECTILE);
					WandOfBlastWave.throwChar(mob, line, 1, false, false, hero);
				}
			}
		}

		private ArrayList<Integer> cells(boolean large) {
			ArrayList<Integer> free = new ArrayList<>();
			for (int offset : PathFinder.NEIGHBOURS9) {
				int cell = pos + offset;
				if (!Dungeon.level.insideMap(cell) || !Dungeon.level.passable[cell]
						|| Actor.findChar(cell) != null || (large && !Dungeon.level.openSpace[cell])) continue;
				free.add(cell);
			}
			return free;
		}

		private boolean summon(Hero hero, boolean reserve) {
			ArrayList<Integer> free = cells(false);
			if (free.isEmpty()) return false;
			ArrayList<Integer> large = cells(true);
			Class<? extends Mob> type = large.isEmpty()
					? Random.oneOf(DM100.class, DM175.class)
					: Random.oneOf(DM100.class, DM175.class, DM200.class, DM201.class, Golem.class);
			Mob machine = Reflection.newInstance(type);
			machine.pos = Random.element(Char.hasProp(machine, Char.Property.LARGE) ? large : free);
			machine.state = machine.HUNTING;
			Buff.affect(machine, AscensionChallenge.AscensionBuffBlocker.class);
			// 精英词条会免疫后加的友方效果，先沉沦也可保证读档时的附加顺序。
			Buff.affect(machine, ScrollOfSirensSong.Enthralled.class);
			int assault = hero.pointsInTalent(Talent.ASSAULT);
			if (assault > 0) {
				Buff.affect(machine, Adrenaline.class, 5f * assault);
				if (Random.Int(100) < 3 * assault) {
					Class<? extends ChampionEnemy> trait = ChampionEnemy.randomType(Dungeon.level.openSpace[machine.pos]);
					Buff.affect(machine, trait);
				}
			}
			if (reserve) {
				Link link = new Link();
				link.beacon = id();
				if (link.attachTo(machine)) survivors++;
			}
			GameScene.add(machine);
			Dungeon.level.occupyCell(machine);
			if (machine.isAlive()) ScrollOfTeleportation.appearVFX(machine);
			return true;
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("pos", pos);
			bundle.put("depth", depth);
			bundle.put("branch", branch);
			bundle.put("survivors", survivors);
			bundle.put("pushed", pushed);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			pos = bundle.getInt("pos");
			depth = bundle.getInt("depth");
			branch = bundle.getString("branch");
			survivors = bundle.getInt("survivors");
			pushed = bundle.getBoolean("pushed");
		}
	}

	// 忠诚仆从可以带走首批机械，离开信标所在楼层不代表阵亡。
	public static class Link extends Buff {
		private int beacon;

		@Override
		public void detach() {
			if (!target.isAlive() && beacon != 0) {
				Actor owner = Actor.findById(beacon);
				if (owner instanceof Beacon) {
					Beacon marker = (Beacon) owner;
					if (--marker.survivors == 0) marker.timeToNow();
				}
				beacon = 0;
			}
			super.detach();
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("beacon", beacon);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			beacon = bundle.getInt("beacon");
		}
	}

	@Override
	public String icon(){
		return HeroIcon.SUMMON_BEACON;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.SKYNET, Talent.VIOLENT_LEAP, Talent.ASSAULT, Talent.HEROIC_ENERGY};
	}
}