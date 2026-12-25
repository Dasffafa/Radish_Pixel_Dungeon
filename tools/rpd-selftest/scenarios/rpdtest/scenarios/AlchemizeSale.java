package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.Alchemize;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.Alchemize.WndAlchemizeItem;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class AlchemizeSale implements Scenario {
	public String describe() { return "炼金菱晶的单卖、整组出售报价及同层回购"; }

	private RedButton find(WndAlchemizeItem win, String key, int price) {
		String expected = Messages.get(win, key, price);
		for (Object child : Reflect.<List<?>>get(win, "members")) {
			if (child instanceof RedButton && expected.equalsIgnoreCase(((RedButton) child).text())) return (RedButton)child;
		}
		return null;
	}

	public void run(H h) {
		Arena.start(h);
		Shopkeeper shop = h.spawn(new Shopkeeper(), Arena.c(11,10));
		Alchemize spell = h.give(new Alchemize());
		PotionOfHealing potion = h.give(new PotionOfHealing());
		h.world("店主在场，瓶装药剂", () -> {
			Dungeon.gold = 0;
			Item pair = new Alchemize().quantity(2);
			h.check(Shopkeeper.buybackPrice(pair) == 10 && Shopkeeper.singleBuybackPrice(pair) == 4
					&& pair.quantity() == 2, "两枚菱晶整叠10金，拆一枚4金，询价不改变数量");
			Item.curUser = Dungeon.hero;
			Item.curItem = spell;
			potion.identify().quantity(3);
			WndAlchemizeItem win = new WndAlchemizeItem(potion, null);
			GameScene.show(win);
			int price = Shopkeeper.buybackPrice(potion);
			h.check(find(win, "sell_1", price / 3) != null, "单件报价 " + price / 3);
			h.check(find(win, "sell_all", price) != null, "整叠报价 " + price);
		});
		h.frames(5);
		h.screenshot("alchemize");
		WndAlchemizeItem win = h.findWindow(WndAlchemizeItem.class);
		h.world("只卖一瓶", () -> {
			int price = Shopkeeper.buybackPrice(potion) / 3;
			RedButton sell = find(win, "sell_1", price);
			h.require(sell != null, "存在单卖按钮");
			Reflect.call(sell, "onClick", new Class<?>[0]);
			h.check(Dungeon.gold == price && potion.quantity() == 2, "到账 " + Dungeon.gold + "，留下两瓶");
			h.check(shop.buybackItems.size() == 1 && shop.buybackItems.get(0) instanceof PotionOfHealing
					&& shop.buybackItems.get(0).quantity() == 1, "回购栏中有一瓶");
			h.check(!Dungeon.hero.belongings.contains(spell), "消耗一枚菱晶");
		});
		h.waitReady();
		Alchemize second = h.give(new Alchemize());
		h.world("取消和整叠出售", () -> {
			Item.curUser = Dungeon.hero;
			Item.curItem = second;
			int before = Dungeon.gold;
			WndAlchemizeItem cancel = new WndAlchemizeItem(potion, null);
			GameScene.show(cancel);
			cancel.hide();
			h.check(Dungeon.gold == before && potion.quantity() == 2 && Dungeon.hero.belongings.contains(second), "取消不消耗");
			WndAlchemizeItem all = new WndAlchemizeItem(potion, null);
			GameScene.show(all);
			int price = Shopkeeper.buybackPrice(potion);
			RedButton sell = find(all, "sell_all", price);
			h.require(sell != null, "存在整卖按钮");
			Reflect.call(sell, "onClick", new Class<?>[0]);
			h.check(Dungeon.gold == before + price && !Dungeon.hero.belongings.contains(potion), "整叠到账并离开背包");
			h.check(shop.buybackItems.size() == 2 && shop.buybackItems.get(1) == potion, "两瓶另列一组回购");
		});
	}
}
