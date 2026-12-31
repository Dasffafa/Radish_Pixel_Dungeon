package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.Arrays;

public class LostProperty extends RoomDevice {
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

	private boolean accepts(Hero hero, Item payment, Item offer) {
		if (payment == null || payment.quantity() <= 0 || payment.isPainting() || !payment.isIdentified()
				|| payment.getClass() == offer.getClass() || payment instanceof ScrollOfUpgrade
				|| payment instanceof PotionOfStrength || !hero.belongings.contains(payment)
				|| !hero.belongings.backpack.contains(payment)) return false;
		Generator.Category kind = offer == potion ? Generator.Category.POTION : Generator.Category.SCROLL;
		return Arrays.asList(kind.classes).contains(payment.getClass());
	}

	@Override
	protected float select(Hero hero, int index) {
		Item offer = index == 0 ? potion : scroll;
		GameScene.selectItem(new WndBag.ItemSelector() {
			@Override public String textPrompt() { return Messages.get(LostProperty.class, "prompt", offer.trueName()); }
			@Override public boolean itemSelectable(Item item) { return accepts(hero, item, offer); }

			@Override
			public void onSelect(Item payment) {
				if (!available(hero) || !accepts(hero, payment, offer)) return;
				GameScene.show(new WndOptions(Messages.titleCase(name()),
						Messages.get(LostProperty.class, "confirm", payment.name(), offer.trueName()),
						Messages.get(LostProperty.class, "trade"), Messages.get(LostProperty.class, "leave")) {
					@Override
					protected void onSelect(int choice) {
						if (choice != 0 || !available(hero) || !accepts(hero, payment, offer)) return;
						if (payment.detach(hero.belongings.backpack) == null) return;
						offer.identify(false);
						if (!offer.doPickUpInstantly(hero, pos)) Dungeon.level.drop(offer, pos).sprite.drop();
						finish(hero, TICK);
					}
				});
			}
		});
		return 0;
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
