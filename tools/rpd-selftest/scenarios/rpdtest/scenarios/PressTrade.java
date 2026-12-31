package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.StonePress;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.*;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.StonePressRoom;
import com.watabou.utils.Reflection;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class PressTrade implements Scenario {
	public String describe() { return "铸印工坊选项、确认、满包、限次与存档"; }

	private StonePress counter() {
		for (Mob m : Dungeon.level.mobs) if (m instanceof StonePress) return (StonePress)m;
		return null;
	}

	private WndBag open(H h, int index) {
		h.input("点击铸印工坊", () -> GameScene.handleCell(counter().pos));
		h.frames(10);
		h.require(h.findWindow(WndOptions.class) != null, "可选择重铸");
		h.screenshot("display");
		h.chooseOption(index);
		h.frames(4);
		WndBag bag = h.findWindow(WndBag.class);
		h.require(bag != null, "可选择物品");
		return bag;
	}

	private void choose(H h, WndBag bag, Item item) {
		h.world("选取物品", () -> {
			WndBag.ItemSelector selector = Reflect.get(bag, "selector");
			h.require(selector.itemSelectable(item), "可支付");
			bag.hide();
			selector.onSelect(item);
		});
		h.frames(5);
		h.require(h.findWindow(WndOptions.class) != null, "确认交换");
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, Arena.SEED);
		h.setHeroHP(400, 400);
		for (int i = 2; i < Dungeon.layout.stride; i++) {
			h.gotoLevel(3 * Dungeon.layout.stride + i, null);
			if (h.get(() -> counter() != null)) break;
		}
		h.require(h.get(() -> counter() != null), "生成铸印工坊");
		int pos = h.get(() -> counter().pos);
		h.placeHero(pos - 1);
		h.world("观察", Dungeon::observe);
		Item original = h.get(() -> Reflect.get(counter(), "output"));
		h.saveAndReload();
		h.frames(35);
		h.screenshot("room");
		Item offer = h.get(() -> Reflect.get(counter(), "output"));
		h.check(offer.getClass() == original.getClass() && !(offer instanceof StoneOfEnchantment) && !(offer instanceof StoneOfAugmentation), "重载不重抽");
		Heap gift = h.get(() -> {
			RegularLevel level = (RegularLevel) Dungeon.level;
			StonePressRoom room = (StonePressRoom) level.room(pos);
			int door = level.pointToCell(room.entrance());
			for (Heap heap : level.heaps.valueList()) {
				if (level.room(heap.pos) == room && level.distance(door, heap.pos) == 1
						&& heap.peek() instanceof Runestone) return heap;
			}
			return null;
		});
		h.require(gift != null, "入口处有一枚赠石");
		Item payment = gift.peek();
		h.check(payment.quantity() == 1 && payment.getClass() != offer.getClass()
				&& !(payment instanceof StoneOfEnchantment) && !(payment instanceof StoneOfAugmentation),
				"赠石为不同款普通符石");
		Item same = Reflection.newInstance(offer.getClass());
		Item rare = new StoneOfEnchantment();
		Item shop = new StoneOfAugmentation();
		h.world("准备符石", () -> {
			h.require(gift.pickUp() == payment && payment.quantity(2).collect() && same.collect() && rare.collect() && shop.collect(), "物资");
		});
		WndBag bag = open(h, 0);
		h.world("排除同款和特殊符石", () -> {
			WndBag.ItemSelector selector = Reflect.get(bag, "selector");
			h.check(!selector.itemSelectable(same) && !selector.itemSelectable(rare)
					&& !selector.itemSelectable(shop), "拒绝同款、附魔和强化符石");
		});
		choose(h, bag, payment);
		h.screenshot("confirm");
		h.chooseOption(1);
		h.frames(5);
		h.check(h.get(() -> counter() != null && payment.quantity() == 2), "取消不消耗");
		choose(h, open(h, 0), payment);
		h.chooseOption(0);
		h.waitReady();
		h.check(h.get(() -> counter() == null && payment.quantity() == 1 && same.quantity() == 2), "消耗一枚并与成品合堆");
		h.saveAndReload();
		h.check(h.get(() -> counter() == null), "读档不再出现");
	}
}
