package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;

import java.util.Arrays;

abstract class TradeDevice extends RoomDevice {

	private boolean accepts(Hero hero, Item payment, Item offer, Generator.Category kind) {
		if (payment == null || payment.quantity() <= 0 || payment.isPainting() || !payment.isIdentified()
				|| payment.getClass() == offer.getClass() || payment instanceof ScrollOfUpgrade
				|| payment instanceof PotionOfStrength || !hero.belongings.contains(payment)
				|| !hero.belongings.backpack.contains(payment)) return false;
		int index = Arrays.asList(kind.classes).indexOf(payment.getClass());
		return index >= 0 && (kind != Generator.Category.STONE || kind.defaultProbs[index] > 0);
	}

	protected final float exchange(Hero hero, Item offer, Generator.Category kind) {
		GameScene.selectItem(new WndBag.ItemSelector() {
			@Override public String textPrompt() { return Messages.get(TradeDevice.this, "prompt", offer.trueName()); }
			@Override public boolean itemSelectable(Item item) { return accepts(hero, item, offer, kind); }

			@Override
			public void onSelect(Item payment) {
				if (!available(hero) || !accepts(hero, payment, offer, kind)) return;
				GameScene.show(new WndOptions(Messages.titleCase(name()),
						Messages.get(TradeDevice.this, "confirm", payment.name(), offer.trueName()),
						Messages.get(TradeDevice.this, "trade"), Messages.get(TradeDevice.this, "leave")) {
					@Override
					protected void onSelect(int choice) {
						if (choice != 0 || !available(hero) || !accepts(hero, payment, offer, kind)) return;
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
}
