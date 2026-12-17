package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.StartScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.SaveBackup;
import com.watabou.noosa.Game;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class WndSaveBackup extends Window {

	public interface Picker {
		void openBackup();
		void createBackup(int slot, String name);
	}

	public interface Source {
		InputStream open() throws IOException;
	}

	public interface Destination {
		OutputStream open() throws IOException;
	}

	public static boolean available() {
		return Game.platform instanceof Picker;
	}

	public static String text(String key) {
		return Messages.get(WndSaveBackup.class, key);
	}

	public static void chooseImport() {
		if (SaveBackup.firstEmpty() < 1) {
			Game.scene().add(new WndMessage(text("full")));
			return;
		}
		Game.scene().add(new WndOptions(text("import"), text("hint"), text("choose"), text("cancel")) {
			@Override
			protected void onSelect(int index) {
				if (index == 0) ((Picker)Game.platform).openBackup();
			}
		});
	}

	public static void chooseExport(int slot) {
		String date = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date());
		((Picker)Game.platform).createBackup(slot, "Radish-" + slot + "-" + date + ".zip");
	}

	public static void failed() {
		Game.runOnRenderThread(() -> Game.scene().add(new WndMessage(text("failed"))));
	}

	public static void importFrom(Source source) {
		Game.runOnRenderThread(() -> Game.scene().add(new WndSaveBackup(0, source, null)));
	}

	public static void exportTo(int slot, Destination destination) {
		Game.runOnRenderThread(() -> Game.scene().add(new WndSaveBackup(slot, null, destination)));
	}

	private WndSaveBackup(int slot, Source source, Destination destination) {
		RenderedTextBlock label = PixelScene.renderTextBlock(text("working"), 7);
		label.setPos(4, 4);
		add(label);
		resize((int)Math.ceil(label.width()) + 8, (int)Math.ceil(label.height()) + 8);

		// 系统文件选择器可能返回云端文件，读写不能阻塞游戏线程。
		new Thread(() -> {
			try {
				if (source != null) {
					int restored;
					try (InputStream in = source.open()) {
						if (in == null) throw new IOException();
						restored = SaveBackup.restore(in);
					}
					Game.runOnRenderThread(() -> imported(restored));
				} else {
					try (OutputStream out = destination.open()) {
						if (out == null) throw new IOException();
						SaveBackup.write(slot, out);
					}
					Game.runOnRenderThread(() -> notifyResult("exported"));
				}
			} catch (IOException | RuntimeException e) {
				Game.runOnRenderThread(() -> notifyResult(source != null ? "import_failed" : "export_failed"));
			}
		}, "RadishSaveBackup").start();
	}

	@Override
	public void onBackPressed() {
	}

	private void notifyResult(String key) {
		if (parent == null) return;
		hide();
		Game.scene().add(new WndMessage(text(key)));
	}

	private void imported(int slot) {
		GamesInProgress.setUnknown(slot);
		if (parent == null) return;
		hide();
		ShatteredPixelDungeon.switchNoFade(StartScene.class, new Game.SceneChangeCallback() {
			@Override public void beforeCreate() {}
			@Override public void afterCreate() {
				Game.scene().add(new WndMessage(Messages.get(WndSaveBackup.class, "imported", slot)));
			}
		});
	}
}
