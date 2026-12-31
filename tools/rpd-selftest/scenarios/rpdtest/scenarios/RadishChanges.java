package rpdtest.scenarios;

import com.watabou.noosa.Game;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageCauseFormatter;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.WelcomeScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.ui.changelist.ChangeButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.changelist.ChangeInfo;
import com.shatteredpixel.shatteredpixeldungeon.ui.changelist.WndChanges;
import com.shatteredpixel.shatteredpixeldungeon.ui.changelist.WndChangesTabbed;
import com.shatteredpixel.shatteredpixeldungeon.ui.changelist.rapd.RA_v0_9_X_Changes;
import com.watabou.noosa.Image;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class RadishChanges implements Scenario {
	public String describe() { return "逐页检查萝卜 0.9 系列公告、双语竖屏布局和页签切换"; }

	private WndChangesTabbed sample;

	private void checkLanguage(H h, Languages language) {
		Messages.setup(language);
		String welcome = Messages.get(WelcomeScene.class, "update_msg");
		h.check(valid(Messages.get(WelcomeScene.class, "patch_changes"))
				&& " -> ".equals(Messages.get(DamageCauseFormatter.class, "join")), "手机字体可显示公告和伤害来源分隔符");
		String versionName = Game.version.split("-", 2)[0];
		h.check(welcome.contains(versionName) && Messages.get(WelcomeScene.class, "patch_changes").contains(versionName)
				&& !welcome.contains("v1.4.0") && !welcome.contains("v2.4.0"), "升级提示对应萝卜公告 " + versionName);
		h.check((int)Reflect.getStatic(WelcomeScene.class, "RADISH_0_9_0") == 2608061
				&& (int)Reflect.getStatic(WelcomeScene.class, "RANKINGS_UPDATE") == 780, "升级提示和历史排行迁移分别判断");
		ArrayList<ChangeInfo> groups = new ArrayList<>();
		RA_v0_9_X_Changes.addAllChanges(groups);
		Set<String> entries = new HashSet<>();
		int pages = 0, peak = 0;
		float halfWidth = 133 / 2f;
		String[] versions = {"v0.9.62", "v0.9.61", "v0.9.60", "v0.9.59", "v0.9.58", "v0.9.57", "v0.9.56", "v0.9.55", "v0.9.54", "v0.9.53", "v0.9.52", "v0.9.51", "v0.9.50", "v0.9.49", "v0.9.48", "v0.9.47", "v0.9.46", "v0.9.45", "v0.9.44", "v0.9.43", "v0.9.42", "v0.9.41", "v0.9.40", "v0.9.39", "v0.9.38", "v0.9.37", "v0.9.36", "v0.9.35", "v0.9.34", "v0.9.33", "v0.9.32", "v0.9.31", "v0.9.30", "v0.9.29", "v0.9.28", "v0.9.27", "v0.9.26", "v0.9.25", "v0.9.24", "v0.9.23", "v0.9.22", "v0.9.21", "v0.9.20", "v0.9.19", "v0.9.18", "v0.9.17", "v0.9.16", "v0.9.15", "v0.9.14", "v0.9.13", "v0.9.12", "v0.9.11", "v0.9.10", "v0.9.9", "v0.9.8", "v0.9.7", "v0.9.6", "v0.9.5", "v0.9.4", "v0.9.3", "v0.9.2", "v0.9.1", "v0.9.0"};
		int version = 0;
		int[] counts = {0, 4, 4, 4, 4, 0, 4, 3, 3, 4, 0, 3, 4, 4, 0, 4, 4, 4, 4, 4, 4, 0, 3, 2, 0, 4, 4, 4, 3, 0, 3, 4, 0, 4, 3, 0, 4, 4, 0, 3, 3, 3, 3, 0, 3, 3, 0, 2, 2, 0, 4, 4, 0, 4, 4, 0, 4, 0, 4, 0, 4, 4, 4, 0, 4, 0, 4, 2, 0, 3, 0, 3, 0, 2, 0, 4, 0, 3, 0, 4, 0, 3, 4, 0, 4, 0, 3, 0, 4, 0, 4, 0, 4, 0, 4, 0, 3, 0, 4, 0, 4, 0, 3, 0, 2, 0, 4, 0, 5, 0, 4, 0, 3, 0, 4, 4, 0, 3, 0, 4, 0, 2, 0, 3, 4, 0, 4, 3, 0, 4, 0, 4, 0, 4, 4, 0, 4, 0, 2, 0, 2, 0, 1, 0, 2, 0, 4, 0, 3, 0, 2, 0, 3, 3, 3, 0, 4, 0, 4, 0, 4, 1, 0, 4, 4, 4, 4, 4, 4, 4, 4};
		h.check(versions[0].equals("v" + versionName), "公告首项对应当前构建版本");
		h.require(groups.size() == counts.length, "六十三个版本、一百零八组改动");
		for (int index = 0; index < groups.size(); index++) {
			ChangeInfo group = groups.get(index);
			group.setRect(0, 0, group.major ? 2 * halfWidth : halfWidth, 0);
			RenderedTextBlock label = Reflect.get(group, "title");
			h.check(group.major == (counts[index] == 0) && (group.major
					? label.text().equals(versions[version++])
					: label.width() <= halfWidth && valid(label.text())), "分组宽度 " + label.text());
			List<ChangeButton> buttons = Reflect.get(group, "buttons");
			h.check(buttons.size() == counts[index], "图标数 " + label.text());
			for (ChangeButton button : buttons) {
				String title = Reflect.get(button, "title");
				String[] messages = Reflect.get(button, "messages");
				Image icon = new Image((Image)Reflect.get(button, "icon"));
				h.check(entries.add(title) && valid(title) && icon.width() > 0 && button.left() >= 0 &&
						button.right() <= halfWidth && button.bottom() <= group.height(), "公告图标 " + title);
				Window window;
				if (messages.length == 1) {
					window = new WndChanges(icon, title, messages[0]);
				} else {
					WndChangesTabbed tabs = new WndChangesTabbed(icon, title, messages);
					window = tabs;
					List<RenderedTextBlock> texts = Reflect.get(tabs, "texts");
					for (int i = 0; i < messages.length; i++) {
						tabs.select(i);
						for (int k = 0; k < texts.size(); k++) {
							h.check(texts.get(k).visible == (i == k), title + " 切换至第 " + (i + 1) + " 页");
						}
					}
					if (messages.length == 4 && sample == null) {
						sample = tabs;
						tabs.select(0);
					}
				}
				for (String message : messages) {
					pages++;
					h.check(valid(message) && (language != Languages.CHINESE || message.matches("(?s).*[一-龥].*")), title + " 正文");
				}
				peak = Math.max(peak, window.camera.height);
				h.check(window.camera.width <= PixelScene.uiCamera.width && window.camera.height <= PixelScene.uiCamera.height,
						title + " 窗口 " + window.camera.width + "×" + window.camera.height);
				if (window != sample) window.destroy();
			}
			group.destroy();
		}
		h.check(version == versions.length && entries.size() == 377 && pages == 525, "377个条目共525页");
		h.note(language.name() + " 最大窗口高度 " + peak + " / " + PixelScene.uiCamera.height);
		h.require(sample != null, "找到有四个页签的公告");
		GameScene.show(sample);
	}

	private boolean valid(String text) {
		return text != null && !text.trim().isEmpty() && !text.contains(Messages.NO_TEXT_FOUND)
				&& !text.contains("\u2192") && !text.contains("\uFFFD") && !text.contains("rpd09") && !text.contains("%%") && !text.startsWith("m:");
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		for (Languages language : new Languages[]{Languages.ENGLISH, Languages.CHINESE}) {
			sample = null;
			h.world("查看所有公告", () -> checkLanguage(h, language));
			h.frames(16);
			h.screenshot(language.name() + "-first");
			h.world("点最后一个页签", () -> sample.select(3));
			h.frames(16);
			h.screenshot(language.name() + "-last");
			h.closeWindows();
		}
	}
}
