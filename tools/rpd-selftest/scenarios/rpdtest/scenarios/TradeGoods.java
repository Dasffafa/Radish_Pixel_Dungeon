package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.AlchemyMaterial;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.SecondaryArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.Greaves;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndEnergizeItem;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTradeItem;
import com.watabou.utils.Reflection;
import rpdtest.H;
import rpdtest.Scenario;

public class TradeGoods implements Scenario {
	public String describe() { return "六种炼金材料的提炼、拆卖和次要护甲估价"; }

	public void run(H h) {
		Arena.start(h);
		h.world("六种材料均可提炼或出售", () -> {
			for (AlchemyMaterial item : new AlchemyMaterial[]{
					new AlchemyMaterial.LifeDew(), new AlchemyMaterial.SoulThread(),
					new AlchemyMaterial.ChargedCoil(), new AlchemyMaterial.StoneMarrow(),
					new AlchemyMaterial.DragonBlood(), new AlchemyMaterial.EmberHeart()}) {
				h.check(Shopkeeper.canSell(item) && WndEnergizeItem.selector.itemSelectable(item),
						item.name() + " 在两个选择器里都可选");
				item.quantity(3);
				h.check(item.energyVal() == 9 && item.value() == 45
						&& Shopkeeper.singleBuybackPrice(item) == 30, item.name() + " 单件与整叠估价");
			}

			for (Class<?> type : Generator.secondaryArmorClasses()) {
				SecondaryArmor armor = (SecondaryArmor) Reflection.newInstance(type);
				int base = 20 * armor.tier;
				h.check(Shopkeeper.canSell(armor) && armor.value() == base
						&& !WndEnergizeItem.selector.itemSelectable(armor), armor.name() + " 根据阶数定价，不能提炼");
				armor.level(2);
				armor.cursed = true;
				armor.cursedKnown = false;
				h.check(armor.value() == base, "售价不泄露未知强化和诅咒");
				armor.cursedKnown = true;
				h.check(armor.value() == base / 2, "已知诅咒折半，未鉴定等级仍隐藏");
				armor.identify(false);
				h.check(armor.value() == 3 * base / 2, "鉴定后计入固有强化");
			}
			Dungeon.gold = Dungeon.energy = 0;
		});
		AlchemyMaterial.LifeDew dew = h.give(new AlchemyMaterial.LifeDew());
		h.world("生机凝露提炼窗口", () -> {
			dew.quantity(4);
			if (WndEnergizeItem.selector.itemSelectable(dew)) GameScene.show(new WndEnergizeItem(dew, null));
		});
		h.frames(5);
		h.screenshot("dew");
		h.closeWindows();
		h.world("拆卖", () -> {
			WndTradeItem.sellOne(dew);
			h.check(Dungeon.gold == 30 && dew.quantity() == 3, "出售一件按商店实际回收价给金");
		});
		h.waitReady();
		h.world("单件提炼", () -> {
			WndEnergizeItem.energizeOne(dew);
			h.check(Dungeon.energy == 3 && dew.quantity() == 2, "单件提炼扣一件");
		});
		h.waitReady();
		h.world("提炼余量", () -> {
			WndEnergizeItem.energizeAll(dew);
			h.check(Dungeon.energy == 9 && !Dungeon.hero.belongings.contains(dew), "其余两件提炼六点");
		});
		h.waitReady();
		Greaves armor = h.give(new Greaves());
		h.world("出售已强化的五阶次要护甲", () -> {
			armor.level(1);
			int gold = Dungeon.gold;
			WndTradeItem.sell(armor);
			h.check(!Dungeon.hero.belongings.contains(armor) && Dungeon.gold == gold + 400,
					"回收价包含固有强化，不受临时加成影响");
		});
		h.waitReady();
	}
}
