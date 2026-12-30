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

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Visual;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;

import java.util.ArrayList;

public class Pushing extends Actor {

	private CharSprite sprite;
	private int from;
	private float arcHeight;

	/** 抛起与平推共用整批移动的结束回调。只改变可见轨迹，不改变落点与耗时。 */
	public static Pushing toss(Char ch, int from, int to) {
		Pushing push = new Pushing(ch, from, to);
		push.arcHeight = 24f;
		return push;
	}
	private int to;
	
	private int remaining;
	private Char ch;

	private Callback callback;

	{
		actPriority = VFX_PRIO+10;
	}
	
	public Pushing( Char ch, int from, int to ) {
		this.ch = ch;
		sprite = ch.sprite;
		this.from = from;
		this.to = to;
		this.callback = null;

		if (ch == Dungeon.hero){
			Camera.main.panFollow(ch.sprite, 20f);
		}
	}

	public Pushing( Char ch, int from, int to, Callback callback ) {
		this(ch, from, to);
		this.callback = callback;
	}
	
	@Override
	protected boolean act() {
		Actor.remove(this);
		ArrayList<Pushing> group = new ArrayList<>();
		group.add(this);
		for (Actor actor : Actor.all()) {
			if (actor instanceof Pushing && actor.cooldown() == 0) {
				Actor.remove(actor);
				group.add((Pushing)actor);
			}
		}

		Level level = Dungeon.level;
		for (int i = group.size() - 1; i >= 0; i--) {
			Pushing move = group.get(i);
			CharSprite target = move.sprite;
			// 即时位移可能在动画前已踩陷阱传走。回调式位移则要等动画结束才真正落地。
			if (target == null || target.parent == null || (move.callback == null && move.ch.pos != move.to)) {
				group.remove(i);
			}
		}
		if (group.isEmpty()) return true;

		// 同时击退时，精灵排序可能使部分落地回调晚一帧。全部结算完才允许角色线程继续。
		Game.runOnRenderThread(() -> {
			if (Dungeon.level != level || Game.switchingScene()) {
				next();
				return;
			}
			remaining = group.size();
			for (Pushing push : group) {
				if (push.sprite.parent == null) {
					finishOne();
					continue;
				}
				if (level.heroFOV[push.from] || level.heroFOV[push.to]) {
					push.sprite.visible = true;
				}
				push.new Effect(this);
			}
		});
		return false;
	}

	private void finishOne() {
		if (--remaining == 0) {
			GameScene.sortMobSprites();
			next();
		}
	}

	public static boolean pushingExistsForChar(Char ch) {
		for (Actor a : all()){
			if (a instanceof Pushing && ((Pushing)a).ch == ch){
				return true;
			}
		}
		return false;
	}

	public class Effect extends Visual {

		private final float duration = arcHeight > 0 ? 0.44f : 0.15f;
		
		private PointF end;
		
		private float delay;
		
		private final Pushing leader;

		private Effect(Pushing leader) {
			super( 0, 0, 0, 0 );
			this.leader = leader;
			
			point( sprite.worldToCamera( from ) );
			end = sprite.worldToCamera( to );
			
			speed.set( 2 * (end.x - x) / duration, 2 * (end.y - y) / duration );
			acc.set( -speed.x / duration, -speed.y / duration );
			
			delay = 0;

			if (sprite.parent != null)
				sprite.parent.add( this );
		}
		
		@Override
		public void update() {
			super.update();
			
			if ((delay += Game.elapsed) < duration) {
				
				sprite.x = x;
				float t = delay / duration;
				sprite.y = y - 4 * arcHeight * t * (1-t);
				
			} else {
				
				sprite.point(end);
				
				killAndErase();
				if (callback != null) callback.call();
				leader.finishOne();
			}
		}
	}

}
