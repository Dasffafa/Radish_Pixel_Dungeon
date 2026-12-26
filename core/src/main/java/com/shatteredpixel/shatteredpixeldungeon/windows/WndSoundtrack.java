package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic;
import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic.Theme;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Game;

import java.util.ArrayList;

import static com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic.CLASSIC;
import static com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic.FIRST;
import static com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic.ROTATE;
import static com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic.SECOND;

/** 选择区域或首领。分页保留足够的点击区域，长列表也不挤占底部按钮。 */
public class WndSoundtrack extends Window {

	private static final int WIDTH = 162, HEIGHT = 17, STEP = 19;

	private final Window settings;
	private final ArrayList<Theme> themes = new ArrayList<>();
	private final RedButton[] rows;
	private final RedButton explore, battle, all, back, close, next;
	private int page;
	private boolean bosses;

	public static void open(Window settings) {
		show(new WndSoundtrack(settings));
		settings.visible = false;
	}

	@Override
	public void hide() {
		settings.visible = true;
		super.hide();
	}

	private static void show(Window wnd) {
		if (Game.scene() instanceof GameScene) GameScene.show(wnd);
		else Game.scene().add(wnd);
	}

	private static String text(String key) {
		return Messages.get(WndSoundtrack.class, key);
	}

	private static String mode(int value) {
		switch (value) {
			case FIRST: return text("first");
			case SECOND: return text("second");
			case CLASSIC: return text("classic");
			default: return text("auto");
		}
	}

	private static RedButton button(Window window, String label, int size, float x, float y, float width, Runnable click) {
		RedButton b = new RedButton(label, size) {
			@Override
			protected void onClick() {
				click.run();
			}
		};
		b.setRect(x, y, width, HEIGHT);
		window.add(b);
		return b;
	}

	private static float heading(Window window, int width, String label) {
		RenderedTextBlock title = PixelScene.renderTextBlock(label, 9);
		title.maxWidth(width - 4);
		title.hardlight(TITLE_COLOR);
		title.setPos((width - title.width()) / 2, 2);
		window.add(title);
		return (float) Math.ceil(title.bottom()) + 4;
	}

	private WndSoundtrack(Window settings) {
		this.settings = settings;
		int w = Math.min(WIDTH, PixelScene.uiCamera.width - chrome.marginHor());
		float y = heading(this, w, text("title"));
		int count = (int) ((PixelScene.uiCamera.height - chrome.marginVer() - y - 8) / STEP) - 3;
		rows = new RedButton[Math.max(1, Math.min(5, count))];
		explore = button(this, text("explore"), 8, 0, y, w/2f-1, () -> list(false));
		battle = button(this, text("battle"), 8, w/2f+1, y, w/2f-1, () -> list(true));
		y += STEP;
		all = button(this, "", 7, 0, y, w, () -> show(new Choice(null)));
		y += STEP + 3;
		for (int i = 0; i < rows.length; i++) {
			int row = i;
			rows[i] = button(this, "", 7, 0, y, w, () -> show(new Choice(themes.get(page * rows.length + row))));
			y += STEP;
		}
		y += 2;
		back = button(this, "<", 9, 0, y, 30, () -> changePage(-1));
		close = button(this, "", 7, 32, y, w-64, this::hide);
		next = button(this, ">", 9, w-30, y, 30, () -> changePage(1));
		resize(w, (int) y + HEIGHT);
		Theme current = DungeonMusic.current();
		list(current != null && current.isBoss());
		if (current != null) {
			page = themes.indexOf(current) / rows.length;
			refresh();
		}
	}

	private void list(boolean bosses) {
		this.bosses = bosses;
		page = 0;
		themes.clear();
		for (Theme t : Theme.values()) if (t.isBoss() == bosses) themes.add(t);
		refresh();
	}

	private void changePage(int shift) {
		int target = page + shift;
		if (target < 0 || target * rows.length >= themes.size()) return;
		page = target;
		refresh();
	}

	private void refresh() {
		explore.textColor(bosses ? WHITE : TITLE_COLOR);
		battle.textColor(bosses ? TITLE_COLOR : WHITE);
		all.text(text(bosses ? "all_bosses" : "all_regions"));
		for (int i = 0; i < rows.length; i++) {
			int n = page * rows.length + i;
			RedButton row = rows[i];
			row.active = row.visible = n < themes.size();
			if (row.visible) {
				Theme theme = themes.get(n);
				row.text(theme.label() + "   " + mode(theme.choice()));
				row.textColor(theme == DungeonMusic.current() ? TITLE_COLOR : WHITE);
			}
		}
		int pages = (themes.size() + rows.length - 1) / rows.length;
		back.enable(page > 0);
		next.enable(page + 1 < pages);
		close.text(text("close") + (pages > 1 ? "  " + (page+1) + "/" + pages : ""));
	}

	private class Choice extends Window {
		private final Theme theme;
		private final RedButton[] options = new RedButton[4];
		private final RedButton[] preview = new RedButton[2];

		Choice(Theme theme) {
			this.theme = theme;
			WndSoundtrack.this.visible = false;
			int w = Math.min(WIDTH, PixelScene.uiCamera.width - chrome.marginHor());
			float y = heading(this, w, theme != null ? theme.label() : all.text());
			for (int i = FIRST; i <= SECOND; i++) {
				int track = i;
				String label = mode(i);
				if (theme != null) {
					label = Messages.get(WndSoundtrack.class, i == FIRST ? "title_first" : "title_second", theme.title(i));
					preview[i-1] = button(this, text("listen"), 7, w-36, y, 36, () -> {
						DungeonMusic.preview(theme, track);
						updateLabels();
					});
					preview[i-1].enable(SPDSettings.music() && SPDSettings.musicVol() > 0);
				}
				options[i] = button(this, label, 7, 0, y, theme == null ? w : w-38, () -> choose(track));
				y += STEP;
			}
			options[ROTATE] = button(this, mode(ROTATE), 7, 0, y, w/2f-1, () -> choose(ROTATE));
			options[CLASSIC] = button(this, mode(CLASSIC), 7, w/2f+1, y, w/2f-1, () -> choose(CLASSIC));
			y += STEP + 2;
			RenderedTextBlock note = PixelScene.renderTextBlock(text(theme == null ? "apply" : "hint"), 6);
			note.maxWidth(w-4);
			note.setPos(2, y);
			add(note);
			y = (float) Math.ceil(note.bottom()) + 4;
			button(this, text("close"), 8, 0, y, w, this::hide);
			resize(w, (int) y + HEIGHT);
			updateLabels();
		}

		private void updateLabels() {
			if (theme == null) return;
			for (int i = 0; i < options.length; i++) options[i].textColor(theme.choice() == i ? TITLE_COLOR : WHITE);
			for (int i = FIRST; i <= SECOND; i++) {
				preview[i-1].text(text(DungeonMusic.previewing(theme, i) ? "stop" : "listen"));
			}
		}

		private void choose(int mode) {
			if (theme == null) {
				for (Theme t : themes) t.choose(mode);
			} else {
				theme.choose(mode);
			}
			if (theme == null ? themes.contains(DungeonMusic.current()) : theme == DungeonMusic.current()) {
				DungeonMusic.refresh();
			}
			refresh();
			hide();
		}

		@Override
		public void hide() {
			WndSoundtrack.this.visible = true;
			DungeonMusic.endPreview();
			super.hide();
		}
	}
}
