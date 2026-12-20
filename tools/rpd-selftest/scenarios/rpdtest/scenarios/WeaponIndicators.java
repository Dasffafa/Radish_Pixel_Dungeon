package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Preparation;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Slime;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Gloves;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;
import com.watabou.noosa.Image;
import com.watabou.utils.Random;
import com.watabou.utils.SparseArray;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.ArrayList;

public class WeaponIndicators implements Scenario {
	public String describe() { return "实战伤害极值与克制提示"; }

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		h.timeScale(1f);
		if (h.get(() -> Game.width >= 720 && Game.width < Game.height)) {
			h.world("竖屏同时启用模式与缩放滑块", () -> {
				Game.density = 1f;
				SPDSettings.interfaceSize(0);
				SPDSettings.scale((int)Math.min(Game.width / PixelScene.MIN_WIDTH_P, Game.height / PixelScene.MIN_HEIGHT_P));
				ShatteredPixelDungeon.seamlessResetScene();
			});
			h.frames(10);
			h.waitReady();
			h.check(h.get(() -> PixelScene.defaultZoom == PixelScene.maxDefaultZoom), "最大界面缩放");
		}
		Slime slime = h.spawn(new Slime(), Arena.c(10, 9));
		h.world("拳套攻击史莱姆", () -> {
			slime.HP = slime.HT = 1000;
			slime.state = slime.PASSIVE;
			Dungeon.hero.STR = 10;
			Dungeon.hero.belongings.setWeapon(new Gloves());
			Reflect.set(Dungeon.hero, "critSkill", 0f);
		});
		h.frames(4);
		hit(h, slime, 5, true);
		hit(h, slime, 1, true);
		toggle(h, true);
		hit(h, slime, 5, false);
		toggle(h, false);
		h.world("刺客准备取三次的最高值", () ->
				Reflect.set(Buff.affect(Dungeon.hero, Preparation.class), "turnsInvis", 9));
		// 拳套掷出 5，准备加成后为 8，史莱姆减伤后为 6。
		hit(h, slime, 6, true);
	}

	private void toggle(H h, boolean initial) {
		h.world("打开界面设置", () -> {
			Messages.setup(initial ? Languages.CHINESE : Languages.ENGLISH);
			WndSettings settings = new WndSettings();
			GameScene.show(settings);
			settings.select(1);
			Component ui = Reflect.get(settings, "ui");
			if (Game.width >= 720 && Game.width < Game.height) {
				h.check(Reflect.get(ui, "optUIMode") != null && Reflect.get(ui, "optUIScale") != null,
						"两个缩放控件都可见");
			}
			CheckBox stats = Reflect.get(ui, "chkGraphicStats");
			CheckBox pickup = Reflect.get(ui, "chkPickupPrompt");
			RenderedTextBlock pickupLabel = Reflect.get(pickup, "text");
			h.check(pickupLabel.right() < pickup.icon().x, "拾取确认文字不遮挡复选框");
			CheckBox hints = Reflect.get(ui, "chkWeaponIndicators");
			CheckBox detour = Reflect.get(ui, "chkDetourPrompt");
			RenderedTextBlock routeLabel = Reflect.get(detour, "text");
			h.check(routeLabel.right() < detour.icon().x, "绕远确认文字不遮挡复选框");
			RenderedTextBlock label = Reflect.get(hints, "text");
			h.check(hints.checked() == initial && SPDSettings.weaponIndicators() == initial, "开关与保存的值一致");
			h.check((hints.top() >= stats.bottom() || hints.left() >= stats.right())
					&& hints.right() <= ui.width() && hints.bottom() <= ui.height()
					&& !hints.text().contains("!!!") && label.right() < hints.icon().x, "独立位置，标签不盖住复选框");
			h.check(settings.camera.y >= 0 && settings.camera.y + settings.camera.height * settings.camera.zoom <= Game.height,
					"界面设置能完整显示 " + settings.camera.height + " / " + PixelScene.uiCamera.height);
			boolean old = SPDSettings.graphicStats();
			Reflect.call(hints, "onClick", new Class<?>[0]);
			h.check(hints.checked() != initial && SPDSettings.weaponIndicators() != initial
					&& SPDSettings.graphicStats() == old, "切换跳字不影响图形化属性栏");
		});
		h.frames(3);
		h.screenshot(initial ? "settings-off" : "settings-on");
		h.closeWindows();
	}

	private void hit(H h, Slime slime, int expected, boolean enabled) {
		h.world("实战打出 " + expected, () -> {
			Random.pushGenerator(765 + expected);
			try {
				for (int i = 0; i < 80; i++) {
					int hp = slime.HP;
					Dungeon.hero.attack(slime, 1, 0, Char.INFINITE_ACCURACY);
					if (hp - slime.HP == expected) return;
				}
				h.require(false, "在限定次数内打出预期伤害 " + expected);
			} finally {
				Random.popGenerator();
			}
		});
		h.frames(2);
		h.world("检查实际跳字", () -> {
			ArrayList<Image> icons = iconsOf(slime);
			if (!enabled) {
				h.check(icons.size() == 1 && icon(icons.get(0), Assets.Effects.WEAPON_MATCHUP, 8, 0),
						"关掉提示仍显示打击图标");
				return;
			}
			h.check(icons.size() == 3 && icon(icons.get(0), Assets.Effects.WEAPON_ARROWS, expected == 1 ? 8 : 0, 0)
					&& icon(icons.get(1), Assets.Effects.WEAPON_MATCHUP, 16, 9)
					&& icon(icons.get(2), Assets.Effects.WEAPON_MATCHUP, 8, 0),
					"极值 " + expected + " 的箭头、普通、打击图标齐全，实际图标数 " + icons.size());
		});
		h.screenshot("slime-" + expected + (enabled ? "-on" : "-off"));
	}

	private ArrayList<Image> iconsOf(Char target) {
		SparseArray<ArrayList<FloatingText>> stacks = Reflect.getStatic(FloatingText.class, "stacks");
		ArrayList<FloatingText> texts = stacks.get(target.pos);
		if (texts == null || texts.isEmpty()) return new ArrayList<>();
		return Reflect.get(texts.get(texts.size() - 1), "icons");
	}

	private boolean icon(Image image, String sheet, int x, int y) {
		return image.texture == TextureCache.get(sheet)
				&& Math.round(image.frame().left * image.texture.width) == x
				&& Math.round(image.frame().top * image.texture.height) == y;
	}
}
