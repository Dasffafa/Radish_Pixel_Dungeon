package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Guard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ai.AIModifier;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

public class RollBell extends RoomDevice {
	public int guardId, post;
	{
		spriteClass = BellSprite.class;
	}

	@Override
	protected String[] choices() {
		return new String[]{Messages.get(this, "ring"), Messages.get(this, "leave")};
	}

	@Override
	protected float select(Hero hero, int index) {
		Actor actor = Actor.findById(guardId);
		if (actor instanceof Guard && Dungeon.level instanceof RegularLevel) {
			Guard guard = (Guard)actor;
			RegularLevel level = (RegularLevel)Dungeon.level;
			if (guard.isActive() && guard.pos == post && guard.canTakeBait() && guard.state != guard.HUNTING
					&& level.room(pos) != null && level.room(pos) == level.room(guard.pos)) {
				Patrol route = Buff.affect(guard, Patrol.class, 20f);
				if (guard.buff(Patrol.class) == route) {
					route.post = post;
					route.bell = pos - 2 * level.width();
					guard.beckon(-1);
					Sample.INSTANCE.play(Assets.Sounds.LARGE_BELL);
					return TICK;
				}
			}
		}
		GLog.i(Messages.get(this, "absent"));
		return 0;
	}

	@Override public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("guard", guardId);
		bundle.put("post", post);
	}

	@Override public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		guardId = bundle.getInt("guard");
		post = bundle.getInt("post");
	}

	// 仅引导游荡。发现敌人、受控和战斗仍由狱卒原本的 AI 决定。
	public static class Patrol extends FlavourBuff implements AIModifier {
		private int post, bell;
		private boolean returning;

		@Override public boolean onWander(Mob mob) {
			if (!mob.canTakeBait()) {
				detach();
				return false;
			}
			if (mob.pos == bell) returning = true;
			if (returning && mob.pos == post) {
				detach();
				mob.state = mob.SLEEPING;
				mob.aiWait(TICK);
			} else {
				// 只走上廊，堵住就等。若已被击退到路线外，交回普通 AI。
				int width = Dungeon.level.width();
				int corner = post - 2 * width;
				int here = mob.pos;
				int next;
				if (here == post || here == post - width) {
					next = here + (returning ? width : -width);
				} else if (here >= Math.min(corner, bell) && here <= Math.max(corner, bell)) {
					if (returning && here == corner) next = here + width;
					else next = here + Integer.signum((returning ? corner : bell) - here);
				} else {
					detach();
					return false;
				}
				if (!mob.aiMoveTo(next)) mob.aiWait(TICK);
			}
			return true;
		}

		@Override public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("post", post);
			bundle.put("bell", bell);
			bundle.put("returning", returning);
		}

		@Override public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			post = bundle.getInt("post");
			bell = bundle.getInt("bell");
			returning = bundle.getBoolean("returning");
		}
	}

	public static class BellSprite extends DeviceSprite {
		public BellSprite() { super(ItemSpriteSheet.BEACON); }
	}
}
