package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PeddlerCatalog;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.SilverScaleArmor;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTradeItem;
import rpdtest.Reflect;

import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_SilverScaleTrade implements Scenario {

	@Override
	public String describe() {
		return "银鳞胸甲无论等级和楼层均为五金，卖出和回购价格一致";
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		Shopkeeper shop = h.spawn(new Shopkeeper(), Arena.c(11, 10));
		SilverScaleArmor armor = h.give(new SilverScaleArmor());
		h.world("检查装备、楼层与纹章", () -> {
			int depth = Dungeon.depth;
			try {
				armor.identify().upgrade(3);
				for (int floor : new int[]{1, 11, 24}) {
					Dungeon.depth = floor;
					h.check(Shopkeeper.sellPrice(armor) == 5 && PeddlerCatalog.price(armor) == 5,
							"第 " + floor + " 层的商店和游商都标价五金");
				}
				armor.cursed = true;
				h.check(Shopkeeper.sellPrice(armor) == 5, "诅咒不打折");
				armor.cursed = false;
				SilverScaleArmor sealed = new SilverScaleArmor();
				sealed.affixSeal(new BrokenSeal());
				h.check(!Shopkeeper.canSell(sealed), "有纹章的装备仍不可出售");
				h.check(Shopkeeper.sellPrice(new LeatherArmor()) == 1000, "普通二阶护甲仍按楼层计价");
			} finally {
				Dungeon.depth = depth;
			}
			Dungeon.gold = 0;
			WndTradeItem.sell(armor, shop);
		});
		h.waitReady();
		h.check(h.get(() -> Dungeon.gold == 5 && shop.buybackItems.contains(armor)), "卖出收到五金并留下回购记录");
		int goldCollected = h.get(() -> Statistics.goldCollected);
		h.world("用五金回购原件", () -> {
			Dungeon.gold = 5;
			shop.interact(Dungeon.hero);
		});
		h.frames(8);
		WndOptions menu = h.findWindow(WndOptions.class);
		h.require(menu != null, "打开商人回购菜单");
		h.world("检查回购门槛与结算", () -> {
			Class<?>[] types = {int.class};
			boolean enough = Reflect.call(menu, "enabled", types, 2);
			Dungeon.gold = 4;
			boolean shortByOne = Reflect.call(menu, "enabled", types, 2);
			h.check(enough && !shortByOne, "五金可回购，四金不可");
			Dungeon.gold = 5;
			menu.hide();
			Reflect.call(menu, "onSelect", types, 2);
		});
		h.waitReady();
		h.check(h.get(() -> Dungeon.gold == 0 && Statistics.goldCollected == goldCollected - 5
				&& shop.buybackItems.isEmpty() && Dungeon.hero.belongings.contains(armor)), "回购扣五金并归还原件");
	}
}
