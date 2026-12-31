package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DimSight;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class DimAltar extends RoomDevice {
	{
		spriteClass = AltarSprite.class;
	}

	@Override
	protected String[] choices() {
		return new String[]{Messages.get(this, "take"), Messages.get(this, "leave")};
	}

	@Override
	protected float select(Hero hero, int index) {
		float cost = take(hero, new SmallRation());
		if (cost > 0) {
			Buff.prolong(hero, DimSight.class, DimSight.DURATION);
			Dungeon.observe();
		}
		return cost;
	}

	public static class AltarSprite extends DeviceSprite {
		public AltarSprite() { super(ItemSpriteSheet.EBONY_CHEST); }
	}
}
