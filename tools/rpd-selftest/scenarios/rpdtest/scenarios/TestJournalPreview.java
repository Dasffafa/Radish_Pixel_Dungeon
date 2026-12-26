package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector.Belief;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.custom.buffs.AbsoluteBlindness;
import com.shatteredpixel.shatteredpixeldungeon.custom.buffs.ConsistBleeding;
import com.shatteredpixel.shatteredpixeldungeon.custom.buffs.DeathCounter;
import com.shatteredpixel.shatteredpixeldungeon.custom.buffs.IgnoreArmor;
import com.shatteredpixel.shatteredpixeldungeon.custom.buffs.PositiveBuffProhibition;
import com.shatteredpixel.shatteredpixeldungeon.custom.buffs.ThornsShield;
import com.shatteredpixel.shatteredpixeldungeon.custom.buffs.ZeroAttack;
import com.shatteredpixel.shatteredpixeldungeon.custom.buffs.ZeroDefense;
import com.shatteredpixel.shatteredpixeldungeon.custom.utils.BuffScanner;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.journal.MobBestiary;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.JournalScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollingGridPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollingListPane;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndJournal;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndStory;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class TestJournalPreview implements Scenario {

	public String describe() {
		return "测试档全图鉴开关、预览隔离、配方回锁与存档恢复";
	}

	private String journal() {
		Bundle state = new Bundle();
		Catalog.store(state);
		MobBestiary.store(state);
		Document.store(state);
		return state.toString();
	}

	private WndJournal open(H h, boolean testing) {
		h.input("打开图鉴", () -> {
			WndJournal.last_index = WndJournal.TAB_CATALOG;
			WndJournal.CatalogTab.currentItemIdx = Reflect.getStatic(WndJournal.CatalogTab.class, "LORE_IDX");
			GameScene.show(new WndJournal());
		});
		h.frames(5);
		WndJournal book = h.findWindow(WndJournal.class);
		h.require(book != null, "打开手册");
		h.check(h.get(() -> (button(book) != null) == testing), "全图鉴按钮只在测试模式出现");
		return book;
	}

	private RedButton button(WndJournal book) {
		return Reflect.get(Reflect.get(book, "catalogTab"), "previewButton");
	}

	private void tap(H h, Component c) {
		Feedback_ChallengeTouch.tap(h, h.get(() -> c.camera().cameraToScreen(c.centerX(), c.centerY())));
		h.frames(3);
	}

	private void flip(H h, WndJournal book, boolean enabled) {
		RedButton b = button(book);
		ScrollingGridPane grid = Reflect.get(Reflect.get(book, "catalogTab"), "grid");
		h.check(h.get(() -> b.active && b.visible && b.reqWidth() <= b.width()
				&& b.bottom() < grid.top() && grid.bottom() <= ((Component) Reflect.get(book, "catalogTab")).bottom()), "按钮与可滚动区域互不遮挡");
		tap(h, b);
		h.checkFatal(h.get(Dungeon::previewJournal) == enabled, "实际触摸切换全图鉴 " + enabled);
		h.check(h.get(() -> b.reqWidth() <= b.width() && b.text().equals(Messages.get(WndJournal.CatalogTab.class,
				enabled ? "preview_off" : "preview_on"))), "按钮显示下一步操作");
	}

	private RedButton[] recipes(WndJournal book) {
		return Reflect.get(Reflect.get(book, "alchemyTab"), "pageButtons");
	}

	private boolean allRecipes(WndJournal book) {
		RedButton[] pages = recipes(book);
		for (RedButton b : pages) if (!b.active) return false;
		return pages.length == Document.ALCHEMY_GUIDE.pageNames().size();
	}

	private void browse(H h, WndJournal book, String name) {
		WndJournal.CatalogTab tab = Reflect.get(book, "catalogTab");
		RedButton[] categories = Reflect.get(tab, "itemButtons");
		ScrollingGridPane grid = Reflect.get(tab, "grid");
		int bestiary = Reflect.getStatic(WndJournal.CatalogTab.class, "BESTIARY_IDX");
		int lore = Reflect.getStatic(WndJournal.CatalogTab.class, "LORE_IDX");
		int buffs = Reflect.getStatic(WndJournal.CatalogTab.class, "BUFFS_IDX");
		for (int i = 0; i < categories.length; i++) {
			tap(h, categories[i]);
			int selected = i;
			h.check(h.get(() -> WndJournal.CatalogTab.currentItemIdx == selected && grid.content().height() > 0
					&& grid.top() > button(book).bottom()), "预览时可切换分类 " + i);
			if (i == buffs) {
				List<Class<?>> visible = h.get(() -> {
					List<Class<?>> shown = new ArrayList<>(WndJournal.CatalogTab.neutralBuffs);
					shown.addAll(WndJournal.CatalogTab.positiveBuffs);
					shown.addAll(WndJournal.CatalogTab.negativeBuffs);
					return shown;
				});
				h.check(h.get(() -> {
					List<Component> entries = Reflect.get(grid, "items");
					int cells = 0;
					for (Component item : entries) if (item instanceof ScrollingGridPane.GridItem) cells++;
					List<Class<?>> missing = new ArrayList<>(WndJournal.CatalogTab.buffClasses);
					missing.removeAll(visible);
					if (!missing.isEmpty()) h.note(name + " 未显示的状态 " + missing);
					return cells == WndJournal.CatalogTab.buffClasses.size() && missing.isEmpty();
				}), name + " 每个收录的状态均有图标和说明");
				for (Class<?> effect : new Class<?>[]{
						AbsoluteBlindness.class, ConsistBleeding.class, DeathCounter.class, IgnoreArmor.class,
						PositiveBuffProhibition.class, ThornsShield.class, ZeroAttack.class, ZeroDefense.class,
						DwarfMech.LockOn.class}) {
					h.check(visible.contains(effect), name + " 效果百科包含 " + effect.getSimpleName());
				}
				h.screenshot(name + "-buffs");
			}
			if (i == bestiary) {
				h.check(h.get(() -> {
					int total = 0;
					for (MobBestiary b : MobBestiary.values()) total += b.totalEntities();
					List<Component> entries = Reflect.get(grid, "items");
					RenderedTextBlock label = Reflect.get(entries.get(0), "text");
					return label.text().contains(total + "/" + total);
				}), "生物图鉴总数随预览显示");
				h.screenshot(name + "-bestiary");
			}
		}
		tap(h, categories[lore]);
	}

	private void read(H h, WndJournal book) {
		ScrollingGridPane grid = Reflect.get(Reflect.get(book, "catalogTab"), "grid");
		List<Component> items = Reflect.get(grid, "items");
		int n = 0;
		for (Document d : Document.values()) if (d.isLoreDoc()) n += d.pageNames().size();
		String count = n + "/" + n;
		h.check(h.get(() -> ((RenderedTextBlock) Reflect.get(items.get(0), "text")).text().contains(count)), "背景故事显示全部页数");
		tap(h, items.get(2 + Document.INTROS.pageIdx("Sewers")));
		WndStory lore = h.findWindow(WndStory.class);
		h.require(lore != null, "未发现的背景故事可以打开");
		h.screenshot("lore");
		h.input("关闭背景故事", lore::hide);
		h.input("查看冒险指南", () -> book.select(WndJournal.TAB_GUIDE));
		h.frames(3);
		ScrollingListPane guide = Reflect.get(Reflect.get(book, "guideTab"), "list");
		List<Component> list = Reflect.get(guide, "items");
		h.check(list.size() == Document.ADVENTURERS_GUIDE.pageNames().size()+1, "指南没有重复页");
		tap(h, list.get(1 + Document.ADVENTURERS_GUIDE.pageIdx(Document.GUIDE_INTRO)));
		WndStory intro = h.findWindow(WndStory.class);
		h.require(intro != null, "未发现的指南可以打开");
		h.input("关闭指南页", intro::hide);
		h.input("查看配方", () -> book.select(WndJournal.TAB_ALCHEMY));
		h.frames(3);
		h.check(h.get(() -> allRecipes(book)), "九页配方均可用");
		tap(h, recipes(book)[8]);
		h.check(h.get(() -> WndJournal.AlchemyTab.currentPageIdx == 8), "打开未发现的最后一页配方");
		h.screenshot("recipes");
		h.input("回到图鉴", () -> book.select(WndJournal.TAB_CATALOG));
		h.frames(3);
	}

	private void menuEffects(H h, Languages lang) {
		h.get(() -> {
			Messages.setup(lang);
			Reflect.setStatic(JournalScene.class, "lastIDX", 1);
			WndJournal.CatalogTab.currentItemIdx = Reflect.getStatic(WndJournal.CatalogTab.class, "BUFFS_IDX");
			ShatteredPixelDungeon.switchNoFade(JournalScene.class);
			return null;
		});
		h.frames(20);
		h.check(h.get(() -> {
			if (Dungeon.hero != null || Dungeon.previewJournal()) return false;
			// 首次从主菜单打开百科时没有英雄，收录清单仍须与局内一致。
			Reflect.setStatic(BuffScanner.class, "cachedBuffClasses", null);
			List<Class<?>> visible = new ArrayList<>(WndJournal.CatalogTab.positiveBuffs);
			visible.addAll(WndJournal.CatalogTab.negativeBuffs);
			visible.addAll(WndJournal.CatalogTab.neutralBuffs);
			return BuffScanner.getAllBuffClasses().equals(WndJournal.CatalogTab.buffClasses)
					&& visible.size() == WndJournal.CatalogTab.buffClasses.size()
					&& visible.containsAll(WndJournal.CatalogTab.buffClasses)
					&& visible.contains(Belief.class) && visible.contains(Talent.SeerShotCooldown.class)
					&& visible.contains(DwarfMech.LockOn.class) && new DwarfMech.LockOn().desc().contains("20%");
		}), lang.name() + " 主菜单和局内显示相同的效果，包含信仰、探地之矢冷却和机甲校准");
		h.screenshot(lang.name() + "-menu-effects");
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "BOOKMODE");
		h.world("设置普通档和未收集页", () -> {
			Dungeon.challenges &= ~Challenges.TEST_MODE;
			Document.INTROS.deletePage("Sewers");
			Document.ADVENTURERS_GUIDE.deletePage(Document.GUIDE_INTRO);
			Document.ALCHEMY_GUIDE.deletePage("Spells");
			WndJournal.AlchemyTab.currentPageIdx = 8;
			Dungeon.toggleJournalPreview();
		});
		WndJournal normal = open(h, false);
		h.check(h.get(() -> !Dungeon.previewJournal() && !recipes(normal)[8].active), "普通模式不能开启全览");
		h.screenshot("normal");
		h.closeWindows();

		h.world("进入测试模式", () -> Dungeon.challenges |= Challenges.TEST_MODE);
		for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
			h.world("切换语言", () -> Messages.setup(lang));
			String initial = h.get(this::journal);
			Set<Badges.Badge> badges = h.get(Badges::allUnlocked);
			WndJournal book = open(h, true);
			h.check(!h.get(Dungeon::previewJournal), "开关默认关闭");
			flip(h, book, true);
			h.screenshot(lang.name()+"-preview");
			browse(h, book, lang.name());
			read(h, book);
			h.check(h.get(() -> initial.equals(journal()) && badges.equals(Badges.allUnlocked())), "阅读预览不写入全局图鉴和徽章");
			flip(h, book, false);
			h.check(h.get(() -> {
				ScrollPane pane = Reflect.get(Reflect.get(book, "alchemyTab"), "list");
				return !recipes(book)[8].active && WndJournal.AlchemyTab.currentPageIdx == -1 && pane.content().height()==0;
			}), "关闭后撤掉未收集的配方和旧内容");
			h.screenshot(lang.name()+"-off");
			flip(h, book, true);
			h.check(h.get(() -> allRecipes(book) && initial.equals(journal())), "重新开启后没有改变发现记录");
			h.closeWindows();
			h.saveAndReload();
			WndJournal resumed = open(h, true);
			h.check(h.get(() -> Dungeon.previewJournal() && allRecipes(resumed)), "测试档重载后保持全览");
			h.world("暂离测试", () -> Dungeon.challenges &= ~Challenges.TEST_MODE);
			h.check(!h.get(Dungeon::previewJournal), "普通模式不采用测试档的全览状态");
			h.world("恢复测试", () -> Dungeon.challenges |= Challenges.TEST_MODE);
			flip(h, resumed, false);
			h.closeWindows();
			h.saveAndReload();
			h.check(!h.get(Dungeon::previewJournal), "缺少开启标记时恢复为关闭");
		}
		menuEffects(h, Languages.CHINESE);
		menuEffects(h, Languages.ENGLISH);
	}
}
