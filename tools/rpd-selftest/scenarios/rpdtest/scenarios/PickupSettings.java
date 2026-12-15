package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndHeapSelect;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings;
import com.watabou.noosa.ui.Component;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class PickupSettings implements Scenario {
	public String describe() { return "多物品拾取确认开关与更多快捷栏布局"; }

	public void run(H h) {
		Arena.start(h);
		int cell = h.heroPos();
		h.world("准备物品堆", () -> {
			Dungeon.level.drop(new Food(), cell);
			Dungeon.level.drop(new PotionOfHealing(), cell);
		});
		h.tryTap(cell);
		h.frames(3);
		h.require(h.findWindow(WndHeapSelect.class) != null, "默认弹窗选择");
		h.closeWindows();
		h.world("从界面设置关闭多物品拾取确认", () -> {
			SPDSettings.interfaceSize(0);
			WndSettings settings = new WndSettings();
			GameScene.show(settings);
			Component ui = Reflect.get(settings, "ui");
			CheckBox pickup = Reflect.get(ui, "chkPickupPrompt");
			Component route = Reflect.get(ui, "chkDetourPrompt");
			Component stats = Reflect.get(ui, "chkGraphicStats");
			for (int width : new int[]{122, 223}) {
				ui.setSize(width, 0);
				h.check((pickup.top() >= route.bottom() || pickup.left() >= route.right())
						&& pickup.right() <= width && pickup.bottom() <= stats.top(), "拾取选项独占位置，宽度 " + width);
			}
			Reflect.call(pickup, "onClick", new Class<?>[0]);
			h.check(!SPDSettings.pickupPrompt(), "开关写入设置");
			Reflect.call(Reflect.get(ui, "btnToolbarSettings"), "onClick", new Class<?>[0]);
		});
		h.frames(4);
		Window toolbar = h.findWindow(Window.class);
		h.world("打开更多快捷栏", () -> {
			CheckBox extra = Reflect.get(toolbar, "chkMoreQuickslots");
			Component desc = Reflect.get(toolbar, "swapperDesc");
			Component flip = Reflect.get(toolbar, "chkFlipToolbar");
			h.check(extra.width() > 0 && extra.height() > 0 && extra.top() > desc.bottom()
					&& extra.bottom() < flip.top(), "更多快捷栏可点击且与相邻选项分开");
			Reflect.call(extra, "onClick", new Class<?>[0]);
			h.check(SPDSettings.moreQuickslots(), "更多快捷栏已开启");
			Object scene = com.watabou.noosa.Game.scene();
			Component bar = Reflect.get(scene, "toolbar");
			Component log = Reflect.get(scene, "log");
			Component[] slots = Reflect.get(bar, "btnQuick");
			h.check(slots[6].visible && log.top() <= slots[6].top(), "第二排快捷栏不遮住最新一行日志");
			Reflect.call(extra, "onClick", new Class<?>[0]);
			h.check(!slots[6].visible && log.top() == bar.top() - 2, "关掉第二排时日志回到原位");
		});
		h.closeWindows();
		h.waitReady();
		h.tap(cell);
		h.waitReady();
		h.check(h.findWindow(WndHeapSelect.class) == null && h.get(() -> Dungeon.level.heaps.get(cell).size() == 1),
				"关闭后每次直接捡一件");
		h.world("商品上方放普通物品", () -> {
			Heap heap = Dungeon.level.heaps.get(cell);
			heap.type = Heap.Type.FOR_SALE;
			heap.items.addFirst(new PotionOfHealing());
		});
		h.tap(cell);
		h.waitReady();
		h.check(h.get(() -> Dungeon.level.heaps.get(cell).size() == 1
				&& Dungeon.level.heaps.get(cell).forSaleItem() != null), "商品仍须购买");
	}
}
