package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class SeedSluice extends RoomDevice {

	{
		spriteClass = SluiceSprite.class;
	}

	private Item upper, lower;

	public void fill() {
		Random.pushGenerator(Dungeon.seed + 0x53454544L);
		try {
			upper = Generator.randomUsingDefaults(Generator.Category.SEED);
			do {
				lower = Generator.randomUsingDefaults(Generator.Category.SEED);
			} while (lower.getClass() == upper.getClass());
		} finally {
			Random.popGenerator();
		}
	}

	@Override
	protected String[] choices() {
		return new String[]{upper.name(), lower.name(), Messages.get(this, "leave")};
	}

	@Override
	protected float select(Hero hero, int index) {
		return take(hero, index == 0 ? upper : lower);
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("upper", upper);
		bundle.put("lower", lower);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		upper = (Item)bundle.get("upper");
		lower = (Item)bundle.get("lower");
	}

	public static class SluiceSprite extends DeviceSprite {
		public SluiceSprite() { super(ItemSpriteSheet.PETRIFIED_SEED); }
	}
}
