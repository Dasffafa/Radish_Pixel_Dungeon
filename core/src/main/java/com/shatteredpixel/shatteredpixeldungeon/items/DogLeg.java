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

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

/**
 * 狗腿 (Dog Leg)
 * 杀死狗后15%掉落。
 * 投向一个格子后会像点燃的炸弹一样留下一个可见的狗腿（无法捡回），
 * 并持续吸引附近(5格)的敌对怪物走向它。第一个触及它的怪物会使其消失，
 * 同时那只怪物会失去当前追击目标（同净化飞镖）。
 */
public class DogLeg extends Item {

	public static final float LURE_RANGE = 5f;

	{
		defaultAction = AC_THROW;
		usesTargeting = true;

		image = ItemSpriteSheet.DOG_LEG;
		stackable = true;

		bones = true;
	}

	//非空表示这是一根已经被投掷到地面、正在生效的诱饵狗腿（不可捡回）
	public Lure lure;

	@Override
	protected void onThrow(int cell) {
		if (Dungeon.level.pit[cell]) {
			//掉进深渊则消失
			super.onThrow(cell);
			return;
		}

		// 落地时物堆会立即合并同类物品，须先将这一根变成独立诱饵。
		stackable = false;
		lure = new Lure().ignite(this);
		// 落地压格可能将诱饵和怪物一起传送，甚至在 drop 返回前就已触发。
		Actor.add(lure);
		Dungeon.level.drop(this, cell);
		if (lure == null) return;
		int landed = lure.pos();
		if (landed == -1) {
			Actor.remove(lure);
			lure = null;
			return;
		}
		Heap heap = Dungeon.level.heaps.get(landed);
		heap.sprite.drop(landed);
		Char occupant = Actor.findChar(landed);
		if (checkContact(heap, occupant)) ((Mob) occupant).eatBaitInPlace();
	}

	@Override
	public boolean collect(Bag container) {
		return lure == null && super.collect(container);
	}

	/**
	 * 只看已投掷的那一根，同格未投掷的掉落物不会被吃掉。
	 */
	public static DogLeg activeIn(Heap heap) {
		if (heap != null) {
			for (Item item : heap.items) {
				if (item instanceof DogLeg && ((DogLeg) item).lure != null) return (DogLeg) item;
			}
		}
		return null;
	}

	public static boolean checkContact(Heap heap, Char ch) {
		if (heap == null || !(ch instanceof Mob) || !ch.isAlive()) return false;
		DogLeg leg = activeIn(heap);
		if (leg == null || !((Mob) ch).canTakeBait()) return false;

		Actor.remove(leg.lure);
		leg.lure = null;
		heap.remove(leg);
		Sample.INSTANCE.play(Assets.Sounds.HIT);
		Splash.at(ch.pos, 0xFF8C3B, 3);
		Lure.cleanse((Mob) ch);
		return true;
	}

	/**
	 * 唤醒附近的怪物，移动和攻击的优先级由怪物自己在行动时判断。
	 */
	public static class Lure extends Actor {

		{ actPriority = BLOB_PRIO + 1; }

		protected DogLeg owner;

		public Lure ignite(DogLeg owner) {
			this.owner = owner;
			return this;
		}

		private int pos() {
			//从 heaps 中找到自己所属的狗腿的位置
			for (Heap heap : Dungeon.level.heaps.valueList()) {
				if (heap.items.contains(owner)) {
					return heap.pos;
				}
			}
			return -1;
		}

		@Override
		protected boolean act() {

			//狗腿已被移除/销毁，清理自己
			if (owner == null || owner.lure != this) {
				Actor.remove(this);
				return true;
			}

			int cell = pos();
			if (cell == -1) {
				//找不到所属狗腿，清理自己
				owner.lure = null;
				Actor.remove(this);
				return true;
			}

			// 兼容旧存档中已经踩上诱饵、尚未结算的怪物。
			checkContact(Dungeon.level.heaps.get(cell), Actor.findChar(cell));
			if (owner.lure != this) return true;

			for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
				if (mob.state == mob.SLEEPING && mob.isAlive() && mob.canTakeBait()
						&& Dungeon.level.distance(mob.pos, cell) <= LURE_RANGE && mob.nearestLure() == cell) {
					mob.beckon(cell);
				}
			}
			spend(TICK);
			return true;
		}

		private static void cleanse(final Mob mob) {
			new FlavourBuff() {
				{ actPriority = VFX_PRIO; }

				public boolean act() {
					if (!mob.isAlive() || !mob.canTakeBait()) return super.act();
					mob.clearEnemy();
					mob.beckon(Dungeon.level.randomDestination(mob));
					mob.sprite.showLost();
					return super.act();
				}
			}.attachTo(mob);
		}
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("lure", lure);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains("lure")) {
			lure = (Lure) bundle.get("lure");
			//若这是一根地面上的诱饵狗腿，重新把诱饵 actor 挂回时间轴
			if (lure != null) {
				stackable = false;
				lure.owner = this;
				Actor.add(lure);
			}
		}
	}

	@Override
	public boolean isSimilar(Item item) {
		return super.isSimilar(item) && this.lure == ((DogLeg) item).lure;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public String name() {
		return Messages.get(this, "name");
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc");
	}

	@Override
	public int value() {
		return 30 * quantity;
	}
}
