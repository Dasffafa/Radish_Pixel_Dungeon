package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TrinketCatalyst;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ItemButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.List;

public class TrinketChoice implements Scenario {
	public String describe() { return "同时持有两枚魔能触媒，确认时只消耗当前选择所用的触媒"; }

	private void clickFirst(Window window, Class<?> type) {
		List<?> members = Reflect.get(window, "members");
		for (Object child : members) {
			if (type.isInstance(child)) {
				Reflect.call(child, "onClick", new Class[0]);
				return;
			}
		}
		throw new AssertionError("找不到 " + type.getSimpleName());
	}

	public void run(H h) {
		Arena.start(h);
		TrinketCatalyst spare = h.give(new TrinketCatalyst());
		TrinketCatalyst paid = h.give(new TrinketCatalyst());
		h.world("打开第二枚触媒", () -> {
			h.require(Dungeon.hero.belongings.getItem(TrinketCatalyst.class) == spare
					&& Dungeon.hero.belongings.contains(paid), "两枚独立触媒");
			GameScene.show(new TrinketCatalyst.WndTrinket(paid));
			h.check(!spare.hasRolledTrinkets() && paid.hasRolledTrinkets(), "候选归在已支付的触媒上");
			h.check(TrinketCatalyst.pending(Dungeon.hero) == paid, "恢复窗口时跳过未使用的触媒");
		});
		h.frames(10);
		Window choices = h.findWindow(TrinketCatalyst.WndTrinket.class);
		h.require(choices != null, "看到候选窗口");
		h.input("选择第一件饰物", () -> clickFirst(choices, ItemButton.class));
		h.frames(10);
		Window reward = h.findWindow(WndInfoItem.class);
		h.require(reward != null, "看到确认窗口");
		h.input("确认领取", () -> clickFirst(reward, RedButton.class));
		h.waitReady();
		h.world("领取后", () -> {
			h.check(Dungeon.hero.belongings.getItem(Trinket.class) != null, "饰物已入背包");
			h.check(Dungeon.hero.belongings.contains(spare), "保留第一枚未用触媒");
			h.check(!Dungeon.hero.belongings.contains(paid), "已付费的第二枚触媒消耗掉");
		});
		h.saveAndReload();
		h.check(h.get(() -> TrinketCatalyst.pending(Dungeon.hero) == null
				&& Dungeon.hero.belongings.getAllItems(TrinketCatalyst.class).size() == 1), "读档不重复领取");
	}
}
