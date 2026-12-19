package com.shatteredpixel.shatteredpixeldungeon.ui.changelist;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.I18NBundle;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.DeviceCompat;

import java.util.ArrayList;
import java.util.Locale;

public class ShatteredChanges {

	public static ArrayList<ChangeInfo> forPage(int page) {
		ArrayList<ChangeInfo> changeInfos = new ArrayList<>();
		switch (page) {
			case 0: default:
				v2_X_Changes.addAllChanges(changeInfos);
				break;
			case 1:
				v1_X_Changes.addAllChanges(changeInfos);
				break;
			case 2:
				v0_9_X_Changes.addAllChanges(changeInfos);
				break;
			case 3:
				v0_8_X_Changes.addAllChanges(changeInfos);
				break;
			case 4:
				v0_7_X_Changes.addAllChanges(changeInfos);
				break;
			case 5:
				v0_6_X_Changes.addAllChanges(changeInfos);
				break;
			case 6:
				v0_5_X_Changes.addAllChanges(changeInfos);
				v0_4_X_Changes.addAllChanges(changeInfos);
				v0_3_X_Changes.addAllChanges(changeInfos);
				v0_2_X_Changes.addAllChanges(changeInfos);
				v0_1_X_Changes.addAllChanges(changeInfos);
				break;
		}

		String version = "";
		int section = 0;
		for (ChangeInfo group : changeInfos) {
			if (group.major) {
				version = group.heading();
				section = 0;
			} else {
				section++;
			}
			int entry = 0;
			for (ChangeButton button : group.entries()) {
				String key = version + ".g" + section + ".b" + (++entry);
				prepareEntry(button, key);
			}
		}
		return changeInfos;
	}

	// 先校正移植过来的原文，以免缺少任一页译文时又显示旧称。
	private static void prepareEntry(ChangeButton button, String key) {
		if (key.startsWith("v2.")) {
			fixDuelist(button, key);
		} else if (key.equals("v1.4.g2.b5")) {
			for (int i = 0; i < button.messages.length; i++) {
				button.messages[i] = button.messages[i].replace("lullaby_-_", "lullaby\n_-_");
			}
		} else if (key.equals("v0.8.1.g2.b1") && button.title.equals("Item Droprate and Inventory Managment")) {
			button.title = "Item Drop Rates and Inventory Management";
		}
		if (Messages.lang() == Languages.CHINESE) translateEntry(button, key);
	}

	// 仅打开中文版破碎公告时加载，英文原文仍由历史版本文件提供。
	private static class ChineseHistory {
		private static final I18NBundle TEXT = I18NBundle.createBundle(
				Gdx.files.internal(Assets.Messages.SHATTERED_CHANGES), Locale.CHINESE);
	}

	private static boolean missing(String value) {
		return value == null || value.trim().isEmpty() || value.startsWith("???");
	}

	private static void translateEntry(ChangeButton button, String key) {
		// 同一个图标位在电脑上介绍键鼠操作，在手机上介绍更新提醒。
		if (!DeviceCompat.isDesktop() && key.equals("v0.8.0.g2.b4")) key += ".mobile";
		I18NBundle text = ChineseHistory.TEXT;
		String title = text.get(key + ".title");
		if (missing(title)) return;
		String[] pages = new String[button.messages.length];
		for (int i = 0; i < pages.length; i++) {
			pages[i] = text.get(key + "." + (i + 1));
			if (missing(pages[i])) return;
		}
		button.title = title;
		button.messages = pages;
	}

	// 旧移植把决斗家替换成了全大写的 WARRIOR。保留原本指向战士的 Warrior。
	private static void fixDuelist(ChangeButton button, String key) {
		button.title = key.equals("v2.0.g1.b2") ? "Duelist" : button.title.replace("WARRIOR", "Duelist");
		for (int i = 0; i < button.messages.length; i++) {
			button.messages[i] = button.messages[i].replace("WARRIOR", "Duelist");
		}

		int tier;
		switch (key) {
			case "v2.0.g1.b2": tier = 1; break;
			case "v2.1.g3.b3": tier = 2; break;
			case "v2.0.g1.b3":
			case "v2.1.g4.b1": tier = 4; break;
			case "v2.0.g1.b4":
			case "v2.1.g3.b4":
			case "v2.4.g4.b1": tier = 6; break;
			default: return;
		}
		button.icon.texture(Assets.Sprites.DUELIST);
		button.icon.frame(1, tier * 15, 11, 15);
		button.layout();
	}
}
