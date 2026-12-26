package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic;
import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic.Theme;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSoundtrack;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.ui.Component;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class SoundtrackMenu implements Scenario {
	public String describe() { return "配乐入口、双语分页、试听与恢复、单曲和分组设置互不覆盖"; }

	private static void click(RedButton button) {
		Reflect.call(button, "onClick", new Class<?>[0]);
	}

	private void fits(H h, Window wnd) {
		h.check(wnd.camera.width <= PixelScene.uiCamera.width && wnd.camera.height <= PixelScene.uiCamera.height,
				"窗口在屏内 " + wnd.getClass().getSimpleName());
	}

	private void fits(H h, RedButton b) {
		h.check(!b.text().contains(Messages.NO_TEXT_FOUND) && b.reqWidth() <= b.width() && b.reqHeight() <= b.height(),
				"按钮 " + b.text() + " 需要 " + b.reqWidth() + "/" + b.width());
	}

	private String track() {
		return Reflect.get(Music.INSTANCE, "lastPlayed");
	}

	private Window choice(H h) {
		Window wnd = h.findWindow(Window.class);
		h.require(wnd != null && wnd.getClass().getSimpleName().equals("Choice"), "打开选曲 " + h.windowNames());
		return wnd;
	}

	private void titles(H h, RedButton row, WndSoundtrack menu) {
		fits(h, row);
		click(row);
		java.util.List<Window> open = Reflect.call(h, "windowsNow", new Class<?>[0]);
		Window last = open.get(open.size()-1);
		h.require(last.getClass().getSimpleName().equals("Choice") && !menu.visible, "当前只显示选曲窗口");
		fits(h, last);
		RedButton[] options = Reflect.get(last, "options");
		fits(h, options[1]);
		fits(h, options[2]);
		last.onBackPressed();
		h.check(menu.visible, "返回列表");
	}

	private void show(H h, Languages lang) {
		h.world("打开声音设置", () -> {
			Messages.setup(lang);
			SPDSettings.music(true);
			SPDSettings.musicVol(6);
			WndSettings.last_index = 4;
			WndSettings wnd = new WndSettings();
			GameScene.show(wnd);
			Component audio = Reflect.get(wnd, "audio");
			RedButton sound = Reflect.get(audio, "soundtrack");
			Component sfx = Reflect.get(audio, "chkMuteSFX");
			h.check(audio.active && audio.visible && sound.top() >= sfx.bottom() && sound.bottom() <= audio.bottom(),
					"配乐按钮位于音效下方");
			fits(h, sound);
			fits(h, wnd);
		});
		h.frames(5);
		h.screenshot("audio-" + lang);
		WndSettings settings = h.findWindow(WndSettings.class);
		h.input("配乐入口", () -> click(Reflect.get(Reflect.get(settings, "audio"), "soundtrack")));
		h.frames(4);
		WndSoundtrack wnd = h.findWindow(WndSoundtrack.class);
		h.require(wnd != null, "设置入口可用");
		h.screenshot("regions-" + lang);
		h.world("单独打开区域选项", () -> {
			fits(h, wnd);
			for (RedButton row : Reflect.<RedButton[]>get(wnd,"rows")) if (row.visible) titles(h, row, wnd);
			click(Reflect.<RedButton[]>get(wnd, "rows")[0]);
		});
		h.frames(3);
		Window score = choice(h);
		h.world("试听第二首，不更改偏好", () -> {
			fits(h, score);
			int old = Theme.SEWERS.choice();
			click(Reflect.<RedButton[]>get(score, "preview")[1]);
			h.check(Theme.SEWERS.file(2).equals(track()) && Theme.SEWERS.choice() == old, "只试听");
			h.check(Math.abs(Reflect.<Float>get(Music.INSTANCE, "volume") - .36f) < .001f, "试听遵从音乐音量");
		});
		h.frames(6);
		h.screenshot("listen-" + lang);
		h.world("选曲立即应用", () -> {
			click(Reflect.<RedButton[]>get(score, "options")[1]);
			h.check(Theme.SEWERS.choice() == 1 && Theme.SEWERS.file(1).equals(track()), "试听结束恢复当前区域");
			h.check(Theme.PRISON.choice() == 0, "其余区域未改");
			click(Reflect.get(wnd, "battle"));
		});
		h.frames(3);
		h.screenshot("bosses-" + lang);
		h.world("核对所有页与标题", () -> {
			int seen = 0;
			while (true) {
				for (RedButton row : Reflect.<RedButton[]>get(wnd,"rows")) {
					if (!row.visible) continue;
					titles(h, row, wnd);
					seen++;
				}
				RedButton next = Reflect.get(wnd, "next");
				if (!next.active || seen > Theme.values().length) break;
				click(next);
			}
			h.check(seen == 17, "首领数 " + seen);
			click(Reflect.get(wnd, "all"));
		});
		h.frames(3);
		Window all = choice(h);
		h.world("统一首领曲", () -> {
			click(Reflect.<RedButton[]>get(all, "options")[2]);
			for (Theme t : Theme.values()) if (t.isBoss()) h.check(t.choice() == 2, "首领二 " + t);
			h.check(Theme.SEWERS.choice() == 1 && Theme.SEWERS.file(1).equals(track()), "首领选项不影响区域");
			click(Reflect.<RedButton[]>get(wnd, "rows")[0]);
		});
		h.frames(3);
		Window last = choice(h);
		h.world("另一场景试听", () -> {
			click(Reflect.<RedButton[]>get(last, "preview")[0]);
			h.check(!Theme.SEWERS.file(1).equals(track()), "能听到其他场景");
		});
		h.frames(3);
		h.screenshot("boss-listen-" + lang);
		h.world("返回后恢复原曲", () -> {
			last.onBackPressed();
			h.check(Theme.SEWERS.file(1).equals(track()), "取消回到探索曲");
		});
		h.closeWindows();
	}

	public void run(H h) {
		Arena.start(h);
		for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) show(h, lang);
		h.world("静音后切换", () -> {
			SPDSettings.musicVol(0);
			DungeonMusic.preview(Theme.GOO, 1);
			h.check(!DungeonMusic.previewing(Theme.GOO, 1), "零音量不启动试听");
			SPDSettings.musicVol(4);
			SPDSettings.music(false);
			Theme.SEWERS.choose(2);
			DungeonMusic.refresh();
			DungeonMusic.preview(Theme.GOO, 1);
			h.check(!Music.INSTANCE.isEnabled() && Theme.SEWERS.file(2).equals(track()), "静音时只切换记录");
			SPDSettings.music(true);
			h.check(Music.INSTANCE.isEnabled() && Theme.SEWERS.file(2).equals(track()), "解除静音按选定曲目播放");
		});
	}
}
