package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.journal.AlchemyPage;
import com.shatteredpixel.shatteredpixeldungeon.items.journal.GuidePage;
import com.shatteredpixel.shatteredpixeldungeon.items.journal.Guidebook;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollingGridPane;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndJournal;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndStory;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;
import java.util.ArrayList;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class JournalPickups implements Scenario {

	public String describe() { return "拾取钥匙、炼金残页及指南后手册按钮打开对应的内容"; }

	private static void pickUp(H h, Item item) {
		int pos = h.get(() -> Dungeon.hero.pos);
		h.world("放下物品", () -> Dungeon.level.drop(item, pos));
		h.tap(pos);
		h.require(h.get(() -> Dungeon.level.heaps.get(pos) == null), "物品已拾取");
	}

	private static void pressBook(H h) {
		h.world("点击手册按钮", () -> {
			Object menu = Reflect.get(Game.scene(), "menu");
			Object button = Reflect.get(menu, "btnJournal");
			Reflect.call(button, "onClick", new Class<?>[0]);
		});
		h.frames(6);
	}

	private static void checkTab(H h, String tab, String name) {
		pressBook(h);
		WndJournal journal = h.findWindow(WndJournal.class);
		h.require(journal != null, "打开手册");
		h.check(h.get(() -> {
			Component panel = Reflect.get(journal, tab);
			return panel.active && panel.visible;
		}), name + "显示对应页签");
		if (tab.equals("notesTab")) {
			h.check(h.get(() -> {
				Object grid = Reflect.get(Reflect.get(journal, tab), "grid");
				ArrayList<Component> items = Reflect.get(grid, "items");
				for (Component item : items) if (item instanceof ScrollingGridPane.GridItem) return true;
				return false;
			}), "第一层钥匙在手册网格内");
		}
		h.screenshot(name);
		h.closeWindows();
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "RPDTEST");
		IronKey key = new IronKey(h.get(() -> Dungeon.depth));
		pickUp(h, key);
		h.check(h.get(() -> Notes.keyCount(key) == 1), "钥匙记入手册");
		checkTab(h, "notesTab", "key-notes");

		pickUp(h, new Guidebook());
		pressBook(h);
		h.require(h.findWindow(WndStory.class) != null, "完整指南首次点击仍直接阅读引言");
		h.closeWindows();
		checkTab(h, "guideTab", "book-reopen");

		AlchemyPage recipe = new AlchemyPage();
		recipe.page("Exotic_Potions");
		pickUp(h, recipe);
		checkTab(h, "alchemyTab", "recipe-flash");
		h.check(h.get(() -> WndJournal.AlchemyTab.currentPageIdx == Document.ALCHEMY_GUIDE.pageIdx(recipe.page())),
				"选中刚找到的配方");
		checkTab(h, "alchemyTab", "recipe-reopen");

		GuidePage guide = new GuidePage();
		guide.page("Strength");
		pickUp(h, guide);
		pressBook(h);
		h.require(h.findWindow(WndStory.class) != null, "指南首次点击仍直接阅读");
		h.closeWindows();
		checkTab(h, "guideTab", "guide-reopen");
	}
}
