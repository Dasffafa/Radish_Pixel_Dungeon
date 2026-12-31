package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;


public class LostProperty extends TradeDevice {
	{
		spriteClass = CounterSprite.class;
	}

	private Item potion, scroll;

	public void fill() {
		Random.pushGenerator(Dungeon.seed + 0x434F554EL);
		try {
			potion = Generator.randomUsingDefaults(Generator.Category.POTION);
			scroll = Generator.randomUsingDefaults(Generator.Category.SCROLL);
		} finally {
			Random.popGenerator();
		}
	}

	@Override
	public String description() {
		return Messages.get(this, "desc", potion.trueName(), scroll.trueName());
	}

	@Override
	protected String[] choices() {
		return new String[]{Messages.get(this, "potion"), Messages.get(this, "scroll"), Messages.get(this, "leave")};
	}

	@Override
	protected float select(Hero hero, int index) {
		return index == 0 ? exchange(hero, potion, Generator.Category.POTION)
				: exchange(hero, scroll, Generator.Category.SCROLL);
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("potion", potion);
		bundle.put("scroll", scroll);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		potion = (Item)bundle.get("potion");
		scroll = (Item)bundle.get("scroll");
	}

	public static class CounterSprite extends DeviceSprite {
		public CounterSprite() { super(ItemSpriteSheet.BACKPACK); }
	}
}
