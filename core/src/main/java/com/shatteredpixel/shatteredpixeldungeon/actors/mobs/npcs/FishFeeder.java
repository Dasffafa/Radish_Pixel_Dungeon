package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Piranha;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

public class FishFeeder extends RoomDevice {

	public int bait, fishId;

	{
		spriteClass = FeederSprite.class;
	}

	@Override
	protected String[] choices() {
		return new String[]{Messages.get(this, "feed"), Messages.get(this, "leave")};
	}

	@Override
	protected float select(Hero hero, int index) {
		if (Dungeon.level instanceof RegularLevel && Dungeon.level.water[bait]) {
			RegularLevel level = (RegularLevel) Dungeon.level;
			Room room = level.room(pos);
			Actor actor = Actor.findById(fishId);
			if (room != null && actor instanceof Piranha) {
				Piranha fish = (Piranha)actor;
				if (fish.isActive() && level.room(fish.pos) == room && level.water[fish.pos]
						&& fish.canTakeBait() && fish.lureTo(bait)) return TICK;
			}
		}
		GLog.i(Messages.get(this, "empty"));
		return 0;
	}

	@Override public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("bait", bait);
		bundle.put("fish", fishId);
	}

	@Override public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		bait = bundle.getInt("bait");
		fishId = bundle.getInt("fish");
	}

	public static class FeederSprite extends DeviceSprite {
		public FeederSprite() { super(ItemSpriteSheet.FISH_LEFTOVER); }
	}
}
