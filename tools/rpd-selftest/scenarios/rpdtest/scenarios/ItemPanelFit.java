package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.CrabArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.HolyLight;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.SkyWalker;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTradeItem;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUseItem;
import com.watabou.noosa.Gizmo;
import java.util.List;
import java.util.function.Supplier;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ItemPanelFit implements Scenario {
	public String describe() { return "长按、地面、背包与交易的长物品说明，滚到底后操作按钮仍在窗口内"; }

	private void inspect(H h, String label, Supplier<WndInfoItem> create, boolean actions) {
		h.input(label, () -> {
			WndInfoItem win = create.get();
			GameScene.show(win);
			h.check(win.camera.height <= PixelScene.uiCamera.height && win.camera.width <= PixelScene.uiCamera.width,
					label + " 含边框的窗口不越界 " + win.camera.width + "×" + win.camera.height);
			ScrollPane pane = Reflect.get(win, "scroll");
			int buttons = 0;
			int panes = 0;
			int height = Reflect.get(win, "height");
			for (Gizmo child : Reflect.<List<Gizmo>>get(win, "members")) {
				if (child instanceof ScrollPane) panes++;
				if (child instanceof RedButton) {
					buttons++;
					RedButton btn = (RedButton)child;
					h.check(btn.bottom() <= height && (pane == null || btn.top() >= pane.bottom()), label + " 操作不遮挡正文");
				}
			}
			h.check(actions == (buttons > 0) && panes <= 1, label + " 按钮 " + buttons + " 滚动区 " + panes);
			if (pane != null) {
				pane.scrollTo(0, 10000);
				h.check(pane.content().camera.scroll.y > 0
						&& pane.content().camera.scroll.y + pane.height() >= pane.content().height(), label + " 可滚到最后一行");
			}
		});
		h.frames(6);
		h.screenshot(label);
		h.closeWindows();
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		CrabArmor crab = new CrabArmor();
		Heap heap = new Heap();
		h.world("准备双刻印护甲", () -> {
			Messages.setup(Languages.ENGLISH);
			Dungeon.hero.talents.get(1).put(Talent.RUNIC_TRANSFERENCE, 1);
			crab.identify();
			crab.inscribe(new HolyLight());
			BrokenSeal seal = new BrokenSeal();
			crab.affixSeal(seal);
			seal.setGlyph(new SkyWalker());
			crab.level(2);
			crab.cursed = true;
			crab.collect();
			String info = crab.info();
			String shield = Messages.get(Armor.class, "seal_attached", 4);
			String sealGlyph = Messages.capitalize(Messages.get(BrokenSeal.class, "inscribed", seal.getGlyph().name()));
			h.check(info.contains(Messages.get(Armor.class, "cursed")) && info.contains(shield) && info.contains(sealGlyph)
					&& info.contains(Messages.capitalize(Messages.get(Armor.class, "inscribed", crab.glyph.name()))),
					"绑定警告与护甲刻印、纹章护盾和刻印同时显示");
			crab.levelKnown = false;
			h.check(!crab.info().contains(shield), "未知护甲等级时不泄露护盾上限");
			crab.levelKnown = true;
			heap.items.add(crab);
		});
		inspect(h, "info", () -> new WndInfoItem(crab), false);
		inspect(h, "heap", () -> new WndInfoItem(heap), false);
		inspect(h, "use", () -> new WndUseItem(null, crab), true);
		inspect(h, "trade", () -> new WndTradeItem(crab, null), true);
		inspect(h, "food", () -> new WndInfoItem(new Food()), false);
		h.world("骰子法师主题", () -> Dungeon.hero.subClass = HeroSubClasses.DICE_MAGE);
		inspect(h, "dice", () -> new WndUseItem(null, crab), true);
	}
}
