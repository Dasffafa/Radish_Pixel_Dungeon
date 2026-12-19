package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.ui.changelist.ChangeButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.changelist.ChangeInfo;
import com.shatteredpixel.shatteredpixeldungeon.ui.changelist.ShatteredChanges;
import com.shatteredpixel.shatteredpixeldungeon.ui.changelist.WndChanges;
import com.shatteredpixel.shatteredpixeldungeon.ui.changelist.WndChangesTabbed;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Point;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.List;
import java.util.regex.Pattern;

public class ShatteredHistory implements Scenario {
	public String describe() { return "检查破碎历史公告七个版本页的中英文内容、图标和分页窗口"; }

	private static final int[] ENTRIES = {63, 81, 46, 55, 96, 90, 69};
	private static final int[] PAGES = {96, 95, 53, 60, 99, 90, 69};
	private static final int[] FIXES = {280, 182, 127, 77, 106, 70, 0};
	private static final Pattern CHINESE = Pattern.compile("[一-龥]");
	private WndChangesTabbed sample;

	private boolean valid(String s) {
		return s != null && !s.trim().isEmpty() && !s.contains("WARRIOR") && !s.contains("???") && !s.contains(Messages.NO_TEXT_FOUND)
				&& !s.contains("\\n") && (s.length() - s.replace("_", "").length()) % 2 == 0;
	}

	private void page(H h, int selected, boolean cn) {
		int entries = 0, pages = 0, peak = 0, fixes = 0;
		for (ChangeInfo group : ShatteredChanges.forPage(selected)) {
			float width = group.major ? 133 : 66.5f;
			group.setRect(0, 0, width, 0);
			List<ChangeButton> buttons = Reflect.get(group, "buttons");
			for (ChangeButton button : buttons) {
				String title = Reflect.get(button, "title");
				String[] text = Reflect.get(button, "messages");
				String label = selected + "/" + (++entries) + " " + title;
				Image icon = new Image((Image)Reflect.get(button, "icon"));
				h.check(valid(title) && icon.width() > 0 && button.left() >= 0 &&
						button.right() <= width && button.bottom() <= group.height(), "条目 " + label);
				for (String paragraph : text) {
					pages++;
					if (title.equals(cn ? "问题修复" : "Bug Fixes")) {
						for (String line : paragraph.split("\\n")) {
							if (line.startsWith("_-_")) fixes++;
						}
					}
					h.check(valid(paragraph) && CHINESE.matcher(paragraph).find() == cn, "正文 " + label);
				}
				if (selected == 0 && entries == 53) {
					h.check(cn ? title.equals("决斗家") : title.equals("Duelist") && text[0].contains("The Duelist is"), "v2.0 新职业");
				}
				if (selected == 0 && entries == 63 && !cn) {
					h.check(text[0].contains("Warrior's T1") && text[0].contains("with the Duelist"), "区分战士和决斗家");
				}
				if (selected == 3 && entries == 46) {
					h.check(cn ? title.equals("LibGDX 桌面版") : text[0].contains("desktop version"), "v0.8.0 电脑专属条目");
				}
				Window window;
				if (text.length == 1) {
					window = new WndChanges(icon, title, text[0]);
				} else {
					WndChangesTabbed tabs = new WndChangesTabbed(icon, title, text);
					List<RenderedTextBlock> blocks = Reflect.get(tabs, "texts");
					for (int i = 0; i < text.length; i++) {
						tabs.select(i);
						for (int k = 0; k < text.length; k++) {
							h.check(blocks.get(k).visible == (k == i), label + " 第 " + (i+1) + " 页");
						}
					}
					if (text.length == 6) sample = tabs;
					window = tabs;
				}
				peak = Math.max(peak, window.camera.height);
				h.check(window.camera.height <= PixelScene.uiCamera.height && window.camera.width <= PixelScene.uiCamera.width,
						"窗口 " + label + " " + window.camera.width + "×" + window.camera.height);
				if (window != sample) window.destroy();
			}
			group.destroy();
		}
		h.check(fixes == FIXES[selected], "逐项列出修复 " + fixes);
		h.check(entries == ENTRIES[selected] && pages == PAGES[selected], "条目和页数 " + entries + "/" + pages);
		h.note(Messages.lang().name() + " " + selected + " 最大窗口高度 " + peak + " / " + PixelScene.uiCamera.height);
	}

	private void dragUp(H h, Window window, ScrollPane pane) {
		Point start = h.get(() -> window.camera().cameraToScreen(40, pane.bottom() - 4));
		Point mid = h.get(() -> window.camera().cameraToScreen(40, pane.bottom() - 16));
		Point end = h.get(() -> window.camera().cameraToScreen(40, pane.top() + 4));
		Feedback_ChallengeTouch.input(h, start, true);
		Feedback_ChallengeTouch.input(h, mid, true);
		Feedback_ChallengeTouch.input(h, end, true);
		Feedback_ChallengeTouch.input(h, end, false);
	}

	private void verifyScroll(H h, Window window) {
		h.frames(5);
		ScrollPane pane = h.get(() -> {
			List<Gizmo> children = Reflect.get(window, "members");
			for (Gizmo child : children) if (child instanceof ScrollPane) return (ScrollPane) child;
			return null;
		});
		h.require(pane != null, "长公告有正文滚动区");
		dragUp(h, window, pane);
		h.check(h.get(() -> pane.content().camera.scroll.y > 0 && window.parent != null), "向上拖动时保留窗口");
		for (int i = 0; i < 8 && h.get(() -> window.parent != null && pane.content().camera.scroll.y + pane.height() < pane.content().height()); i++) {
			dragUp(h, window, pane);
		}
		h.require(h.get(() -> window.parent != null), "滑动手势没有关窗");
		h.check(h.get(() -> pane.content().camera.scroll.y + pane.height() == pane.content().height()), "能读到最后一行");
		h.screenshot(window instanceof WndChangesTabbed ? "tabs-bottom" : "one-bottom");
		if (window instanceof WndChangesTabbed) {
			Point last = h.get(() -> {
				List<Component> tabs = Reflect.get(window, "tabs");
				Component tab = tabs.get(1);
				return window.camera().cameraToScreen(tab.left()+5, tab.top()+5);
			});
			Feedback_ChallengeTouch.tap(h, last);
			h.check(h.get(() -> pane.content().camera.scroll.y == 0 && pane.content().height() < pane.height()),
					"切到短页后回到顶部，不能多滚一屏");
			h.screenshot("short-page");
			h.get(() -> { ((WndChangesTabbed) window).select(0); return null; });
			h.check(h.get(() -> pane.content().camera.scroll.y == 0 && pane.content().height() > pane.height()),
					"切回长页从头开始");
		}
		Feedback_ChallengeTouch.tap(h, h.get(() -> window.camera().cameraToScreen(40, pane.top() + 4)));
		h.check(h.get(() -> window.parent == null), "轻点正文可以关闭");
		h.closeWindows();
	}

	private void incomplete(H h) {
		Messages.setup(Languages.CHINESE);
		ChangeButton button = new ChangeButton(Icons.get(Icons.CHANGES), "战士", "The WARRIOR", "Warrior");
		try {
			Reflect.method(ShatteredChanges.class, "prepareEntry", ChangeButton.class, String.class)
					.invoke(null, button, "v2.0.g1.b2");
			String[] pages = Reflect.get(button, "messages");
			h.check("Duelist".equals(Reflect.get(button, "title")) && pages.length == 2 &&
					"The Duelist".equals(pages[0]) && "Warrior".equals(pages[1]), "新增页缺译时整条回退并保留原职业");
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		} finally {
			button.destroy();
		}
	}

	private void longPages(H h) {
		StringBuilder message = new StringBuilder();
		for (int i = 1; i <= 90; i++) message.append("第").append(i).append("行\n");
		message.append("_最后一行_");
		h.world("打开长单页", () -> {
			Messages.setup(Languages.CHINESE);
			GameScene.show(new WndChanges(Icons.get(Icons.CHANGES), "历史记录", message.toString()));
		});
		verifyScroll(h, h.findWindow(WndChanges.class));
		h.world("打开长短两页", () -> GameScene.show(new WndChangesTabbed(
				Icons.get(Icons.CHANGES), "历史记录", message.toString(), "第二页")));
		verifyScroll(h, h.findWindow(WndChangesTabbed.class));
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
			h.world("切换语言", () -> Messages.setup(lang));
			sample = null;
			for (int p = 0; p < ENTRIES.length; p++) {
				final int selected = p;
				h.world("检查版本页 " + selected, () -> page(h, selected, lang == Languages.CHINESE));
			}
			h.require(sample != null, "v2.0 问题修复六页");
			h.world("打开第六页", () -> GameScene.show(sample));
			h.frames(8);
			h.screenshot(lang.name() + "-last");
			h.closeWindows();
		}
		h.world("模拟缺失最后一页译文", () -> incomplete(h));
		longPages(h);
	}
}
