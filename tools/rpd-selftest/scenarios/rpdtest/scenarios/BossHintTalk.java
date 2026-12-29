package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.journal.BossHint;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollingGridPane;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndJournal;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndJournalItem;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;
import com.watabou.noosa.ui.Component;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class BossHintTalk implements Scenario {
	public String describe() { return "向店主打听、同区去重、探险手册与读档"; }

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "TAVERN");
		h.gotoLevel(7, null);
		Shopkeeper shop = h.get(() -> {
			for (Mob m : Dungeon.level.mobs) if (m instanceof Shopkeeper) return (Shopkeeper) m;
			return null;
		});
		h.require(shop != null, "监狱首层的商店");
		h.world("先检查交谈入口", () -> {
			h.check(Notes.getRecords(BossHint.class).isEmpty(), "刚进商店不提前揭晓");
			shop.interact(Dungeon.hero);
		});
		h.frames(5);
		WndOptions menu = h.findWindow(WndOptions.class);
		h.checkFatal(menu != null, "打开店主菜单");
		int gold = h.get(() -> Dungeon.gold);
		h.world("点击交谈", () -> {
			menu.hide();
			Reflect.call(menu, "onSelect", new Class<?>[]{int.class}, 1);
		});
		h.frames(4);
		WndTitledMessage window = h.findWindow(WndTitledMessage.class);
		h.checkFatal(window != null, "打开交谈");
		h.world("检查内容", () -> {
			h.require(Notes.getRecords(BossHint.class).size() == 1, "加入一条传闻");
			BossHint record = Notes.getRecords(BossHint.class).get(0);
			String text = Reflect.<RenderedTextBlock>get(window, "messageBody").text();
			h.check(text.contains(record.desc()) && !text.contains(Messages.NO_TEXT_FOUND), "对话与手册一致");
			h.check(record.depth() == 7 && record.title().contains("12"), "7 层打听 12 层");
			h.check(Dungeon.gold == gold, "对话不收费");
			String again = BossHint.shopTalk("test");
			h.check(again.contains(record.desc()) && Notes.getRecords(BossHint.class).size() == 1, "重复询问不新增");
		});
		h.screenshot("shop");
		h.closeWindows();
		h.saveAndReload();
		h.world("探险手册", () -> {
			h.require(Notes.getRecords(BossHint.class).size() == 1, "读档不丢失");
			WndJournal.last_index = 0;
			GameScene.show(new WndJournal());
		});
		h.frames(5);
		h.screenshot("journal");
		WndJournal journal = h.findWindow(WndJournal.class);
		h.world("查看传闻", () -> {
			BossHint record = Notes.getRecords(BossHint.class).get(0);
			h.check(Notes.getRecords(Branches.MAIN, 7).contains(record), "主线记录归档在对话层");
			h.check(!Notes.getRecords(Branches.MOSS, 7).contains(record), "不出现在同层支线");
			ScrollingGridPane grid = Reflect.get(Reflect.get(journal, "notesTab"), "grid");
			for (Component item : Reflect.<List<Component>>get(grid, "items")) {
				if (item instanceof ScrollingGridPane.GridItem) {
					((ScrollingGridPane.GridItem) item).onClick(item.left() + 1, item.top() + 1);
					break;
				}
			}
		});
		h.frames(4);
		WndJournalItem detail = h.findWindow(WndJournalItem.class);
		h.checkFatal(detail != null, "点击骷髅图标打开传闻");
		h.check(h.get(() -> Reflect.<RenderedTextBlock>get(detail, "messageBody").text()
				.contains(Notes.getRecords(BossHint.class).get(0).desc())), "详情与原对话一致");
		h.screenshot("clue");
		h.closeWindows();
	}
}
