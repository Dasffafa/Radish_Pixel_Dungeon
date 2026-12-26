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

package com.shatteredpixel.shatteredpixeldungeon.items.bombs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

public class Noisemaker extends Bomb {
	
	{
		image = ItemSpriteSheet.NOISEMAKER;
	}

	private boolean armed() {
		return fuse instanceof NoisemakerFuse && ((NoisemakerFuse) fuse).triggered;
	}

	@Override
	public String desc() {
		if (armed()) return Messages.get(this, "desc_armed");
		if (GrenadierBombs.active(Dungeon.hero) && fuse == null) {
			return Messages.get(this, "grenadier", level());
		}
		return super.desc();
	}

	@Override
	protected void onGrenadierThrow(Hero hero, int cell) {
		Char target = Actor.findChar(cell);
		Attached attached = new Attached();
		if (target != null && target.isAlive() && attached.attachTo(target)) {
			attached.bomb = this;
			attached.sound();
		} else {
			armOnGround(cell);
		}
	}

	private void armOnGround(int cell) {
		NoisemakerFuse ticking = new NoisemakerFuse();
		ticking.triggered = ticking.grenadier = true;
		Actor.add(fuse = ticking.ignite(this));
		Dungeon.level.drop(this, cell).sprite.drop();
	}

	public static void checkContact(Char entrant) {
		if (!GrenadierBombs.active(Dungeon.hero) || !entrant.isAlive()) return;
		for (int offset : PathFinder.NEIGHBOURS8) {
			Char other = Actor.findChar(entrant.pos + offset);
			if (other == null || !other.isAlive()) continue;
			if (other.alignment == Char.Alignment.ENEMY) explodeAttached(entrant);
			if (!entrant.isAlive()) return;
			if (entrant.alignment == Char.Alignment.ENEMY) explodeAttached(other);
			if (!entrant.isAlive()) return;
		}
	}

	private static void explodeAttached(Char carrier) {
		for (Attached attached : carrier.buffs(Attached.class)) attached.explode();
	}

	public static class Attached extends Buff {
		private Noisemaker bomb;
		private int left;

		@Override
		public String icon() {
			return BuffIndicator.TARGETED;
		}

		private void sound() {
			alert(target.pos, target);
			left = 6;
		}

		@Override
		public boolean act() {
			if (bomb == null) {
				detach();
				return true;
			}
			for (int offset : PathFinder.NEIGHBOURS8) {
				Char other = Actor.findChar(target.pos + offset);
				if (other != null && other.alignment == Char.Alignment.ENEMY && other.isAlive()) {
					explode();
					return true;
				}
			}
			if (--left <= 0) sound();
			spend(TICK);
			return true;
		}

		public void explode() {
			if (bomb == null) return;
			// 先从携带者移除，避免爆炸击杀携带者时又在原地留下同一枚鞭炮。
			Noisemaker item = bomb;
			bomb = null;
			detach();
			item.detonate(Dungeon.hero, target.pos, true);
		}

		@Override
		public void detach() {
			super.detach();
			if (bomb != null) {
				Noisemaker item = bomb;
				bomb = null;
				item.armOnGround(target.pos);
			}
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("noisemaker", bomb);
			bundle.put("left", left);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			bomb = (Noisemaker) bundle.get("noisemaker");
			left = bundle.getInt("left");
		}
	}

	private static void alert(int cell, Char carrier) {
		CellEmitter.center(cell).start(Speck.factory(Speck.SCREAM), 0.3f, 3);
		Sample.INSTANCE.play(Assets.Sounds.ALERT);
		for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (mob != carrier) mob.beckon(cell);
		}
	}

	@Override
	protected Fuse createFuse() {
		return new NoisemakerFuse();
	}

	@Override
	public boolean doPickUp(Hero hero, int pos) {
		if (armed()) return false;
		return super.doPickUp(hero, pos);
	}

	//does not instantly explode
	public static class NoisemakerFuse extends Fuse {

		private boolean triggered;
		private boolean grenadier;

		private int left;

		@Override
		protected boolean act() {
			if (!triggered){
				//acts like a normal fuse until first trigger
				return super.act();
			} else {

				for (Heap heap : Dungeon.level.heaps.valueList()) {
					if (heap.items.contains(bomb)) {

						//active noisemakers cannot be snuffed out, blow it up!
						if (bomb.fuse != this){
							trigger(heap);

						//check if there is a nearby char, blow up if there is
						} else if (Actor.findChar(heap.pos) != null)  {
							trigger(heap);

						//otherwise tick down our counter to alert
						} else {

							spend(TICK);
							left--;

							if (left <= 0){
								alert(heap.pos, null);
								left = 6;
							}
						}

						return true;
					}
				}

				//can't find our bomb, something must have removed it, do nothing.
				bomb.fuse = null;
				Actor.remove( this );
				return true;
			}
		}

		@Override
		protected void detonateNow(Heap heap) {
			triggered = true;
			trigger(heap);
		}

		@Override
		//first trigger sets the alarm mechanism, second explodes
		protected void trigger(Heap heap) {
			if (!triggered) {
				triggered = true;
			} else if (grenadier) {
				heap.remove(bomb);
				Actor.remove(this);
				bomb.detonate(Dungeon.hero, heap.pos, true);
			} else {
				super.trigger(heap);
			}
		}

		@Override
		public boolean freeze() {
			if (!triggered) {
				return super.freeze();
			} else {
				//noisemakers cannot have their fuse snuffed once triggered
				return false;
			}
		}

		private static final String LEFT = "left";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(LEFT, left);
			bundle.put("triggered", triggered);
			bundle.put("grenadier", grenadier);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			left = bundle.getInt(LEFT);
			triggered = bundle.getBoolean("triggered");
			grenadier = bundle.getBoolean("grenadier");
		}
	}
	
	@Override
	public int value() {
		//prices of ingredients
		return quantity * (20 + 40);
	}
}
