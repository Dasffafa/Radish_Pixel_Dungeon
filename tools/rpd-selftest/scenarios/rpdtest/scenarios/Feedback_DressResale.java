package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.LiquidMetal;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.CountessDress;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.SilverScaleArmor;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTradeItem;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class Feedback_DressResale implements Scenario {

	public String describe() { return "伯爵礼服首次卖出回血，赎回并转卖原件或堆叠物不重复回血"; }

	private void sell(H h, Item item, boolean one, boolean heal) {
		h.world("出售物品", () -> {
			Hero hero = Dungeon.hero;
			Shopkeeper shop = (Shopkeeper) Actor.findChar(Arena.c(11, 10));
			hero.HP = 10;
			int before = Dungeon.gold;
			if (one) WndTradeItem.sellOne(item, shop);
			else WndTradeItem.sell(item, shop);
			h.check(Dungeon.gold > before && hero.HP == (heal ? 11 : 10),
					"卖出 " + item.getClass().getSimpleName() + "，生命值 " + hero.HP + "，预期回血 " + heal);
		});
		h.waitReady();
	}

	private void redeem(H h) {
		Shopkeeper shop = h.get(() -> (Shopkeeper) Actor.findChar(Arena.c(11, 10)));
		h.world("打开赎回菜单", () -> shop.interact(Dungeon.hero));
		h.frames(8);
		WndOptions menu = h.findWindow(WndOptions.class);
		h.require(menu != null, "可打开商人菜单");
		h.world("赎回最后出售的物品", () -> {
			Dungeon.hero.HP = 10;
			int index = shop.buybackItems.size() + 1;
			menu.hide();
			Reflect.call(menu, "onSelect", new Class<?>[]{int.class}, index);
			h.check(Dungeon.hero.HP == 10, "赎回时不会回血");
		});
		h.waitReady();
	}

	public void run(H h) {
		Arena.start(h);
		h.spawn(new Shopkeeper(), Arena.c(11, 10));
		h.world("穿戴伯爵礼服", () -> {
			Dungeon.hero.belongings.armor = new CountessDress();
			Dungeon.gold = 100;
		});
		SilverScaleArmor armor = h.give(new SilverScaleArmor());
		sell(h, armor, false, true);
		redeem(h);
		h.saveAndReload();
		sell(h, h.get(() -> Dungeon.hero.belongings.getItem(SilverScaleArmor.class)), false, false);
		LiquidMetal metal = h.give(new LiquidMetal());
		h.world("准备三滴液金", () -> metal.quantity(3));
		sell(h, metal, true, true);
		redeem(h);
		h.check(h.get(() -> metal.quantity() == 3), "赎回的一滴并回原堆");
		sell(h, metal, true, false);
		sell(h, metal, false, true);
		redeem(h);
		sell(h, h.get(() -> Dungeon.hero.belongings.getItem(LiquidMetal.class)), false, false);
		h.world("正常拾取金币", () -> {
			Dungeon.hero.HP = 10;
			new Gold(1).doPickUp(Dungeon.hero);
			h.check(Dungeon.hero.HP == 11, "普通拾金仍能回血");
		});
		h.waitReady();
		h.world("强化礼服的回复和面板遵守伤痛难愈", () -> {
			Hero hero = Dungeon.hero;
			CountessDress dress = (CountessDress) hero.belongings.armor();
			dress.identify();
			for (boolean restricted : new boolean[]{false, true}) {
				if (restricted) Dungeon.challenges |= Challenges.DAMAGE_NO;
				for (int level : new int[]{0, 1, 6}) {
					dress.level(level);
					hero.HP = 10;
					CountessDress.onGoldChanged();
					int amount = restricted ? 1 : Math.round(1 + 0.5f * level);
					h.check(hero.HP == 10 + amount && dress.statsInfo().contains("_" + amount + "_"),
							"挑战 " + restricted + " 礼服 +" + level + " 实际回复 " + (hero.HP - 10) + " / " + amount);
				}
			}
		});
	}
}
