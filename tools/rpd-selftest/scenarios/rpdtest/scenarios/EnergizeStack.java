package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.Alchemize;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndEnergizeItem;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class EnergizeStack implements Scenario {
	public String describe() { return "炼金菱晶不能单独提炼出零能量，整叠仍可提炼"; }

	public void run(H h) {
		Arena.start(h);
		Alchemize pair = h.give(new Alchemize());
		h.world("提炼两枚菱晶", () -> {
			pair.quantity(2);
			Dungeon.energy = 0;
			h.require(WndEnergizeItem.selector.itemSelectable(pair), "可选整叠");
			WndEnergizeItem win = new WndEnergizeItem(pair, null);
			GameScene.show(win);
			int buttons = 0;
			for (Object child : Reflect.<List<?>>get(win, "members")) {
				if (!(child instanceof RedButton)) continue;
				RedButton button = (RedButton)child;
				if (button.text().equalsIgnoreCase(Messages.get(win, "energize_1", 0))) {
					h.check(!button.active, "单件无收益时不可点");
					buttons++;
				} else if (button.text().equalsIgnoreCase(Messages.get(win, "energize_all", 1))) {
					h.check(button.active, "整叠仍可提炼");
					buttons++;
				}
			}
			h.check(buttons == 2, "检查到两种选项");
		});
		h.frames(4);
		h.screenshot("stack");
		h.closeWindows();
		h.world("先尝试单件，再提炼整叠", () -> {
			WndEnergizeItem.energizeOne(pair);
			h.check(pair.quantity() == 2 && Dungeon.energy == 0, "无收益不消耗");
			if (pair.quantity() == 2) {
				WndEnergizeItem.energizeAll(pair);
				h.check(!Dungeon.hero.belongings.contains(pair) && Dungeon.energy == 1, "整叠获得一点能量");
			}
		});
	}
}
