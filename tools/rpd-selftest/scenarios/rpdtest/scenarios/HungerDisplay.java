package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.DiceMageUI;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StatusPane;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndHero;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.Gizmo;

import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class HungerDisplay implements Scenario {
	public String describe() { return "大小状态栏饱食度、动态上限和饥饿边界"; }

	private void checkBar(H h, StatusPane pane, String value, float ratio) {
		pane.update();
		BitmapText text = Reflect.get(pane, "hungerText");
		ColorBlock[] bar = Reflect.get(pane, "hungerBar");
		Image hp = Reflect.get(pane, "hp");
		boolean large = Reflect.get(pane, "large");
		String label = (large ? "大" : "小") + "状态栏 " + value;
		h.check(text.text().equals(value) && text.visible, label + " 数字");
		h.check(Math.abs(bar[0].width() - (large ? 128 : 45) * ratio) < 0.01f, label + " 条长");
		boolean gradient = true;
		for (int i = 1; i < bar.length; i++) {
			gradient &= bar[i].ga < bar[i - 1].ga && bar[i].y == bar[0].y + i;
		}
		h.check(gradient && (Dungeon.hero.buff(Hunger.class).hunger() >= Hunger.HUNGRY
				? bar[1].ga < bar[1].ra : bar[1].ga > bar[1].ra), label + " 纵向渐变及饥饿颜色");
		BitmapText health = Reflect.get(pane, "hpText");
		h.check(Math.abs(text.alpha() - health.alpha()) < 0.001f && Math.abs(text.alpha() - 0.6f) < 0.001f,
				label + " 与生命值同亮度");
		float offset = large ? 1f : (bar.length - text.baseLine() - text.scale.y) / 2f - 0.001f;
		h.check(Math.abs(text.y - PixelScene.align(bar[0].y + offset)) < 0.001f,
				label + " 垂直位置 " + (text.y - bar[0].y) + " 预期 " + offset);
		Image exp = Reflect.get(pane, "exp");
		if (large) {
			h.check(bar.length == 9 && text.scale.y == 1 && text.scale.y == health.scale.y
					&& bar[0].width() == bar[8].width() && bar[0].x == hp.x && exp.x == hp.x,
					label + " 桌面饱食槽同宽同字号，末端平直");
			h.check(hp.y + hp.height + 2 == bar[0].y && bar[0].y + bar.length + 2 == exp.y
					&& exp.y + exp.height <= pane.bottom(), label + " 三槽分隔清晰");
		} else {
			h.check(bar.length == 4 && text.scale.y == health.scale.y
					&& bar[3].width() == Math.max(0, bar[0].width() - 3), label + " 手机尺寸和斜角不变");
		}
		h.check(bar[0].y >= hp.y + hp.height && text.y + text.scale.y >= bar[0].y
				&& text.y + text.baseLine() <= bar[0].y + bar.length
				&& (!large || bar[0].y + bar.length <= exp.y), label + " 不遮挡生命或经验");
	}

	public void run(H h) {
		Arena.start(h);
		h.world("对照两种尺寸", () -> {
			Hunger hunger = Dungeon.hero.buff(Hunger.class);
			h.require(hunger != null, "初始饥饿状态");
			for (boolean large : new boolean[]{false, true}) {
				StatusPane pane = new StatusPane(large);
				pane.camera = PixelScene.uiCamera;
				pane.setRect(0, large ? 90 : 45, PixelScene.uiCamera.width, 0);
				ShatteredPixelDungeon.scene().addToFront(pane);
				Reflect.set(hunger, "level", 0f);
				checkBar(h, pane, "450/450", 1f);
				hunger.affectHunger(-300);
				checkBar(h, pane, "150/450", 1f/3);
				hunger.satisfy(100);
				checkBar(h, pane, "250/450", 250f/450);
				Reflect.set(hunger, "level", 449.5f);
				checkBar(h, pane, "1/450", 1f/450);
				Reflect.set(hunger, "level", 450f);
				checkBar(h, pane, "0/450", 0);
				Dungeon.hero.talents.get(3).put(Talent.HIGH_DIET, 4);
				checkBar(h, pane, "250/700", 250f/700);
				Reflect.set(hunger, "level", -5f);
				checkBar(h, pane, "700/700", 1);
				pane.alpha(0);
				pane.update();
				h.check(Reflect.<BitmapText>get(pane, "hungerText").alpha() == 0
						&& Reflect.<ColorBlock[]>get(pane, "hungerBar")[0].alpha() == 0, "状态栏淡出同步");
				pane.alpha(1);
				Dungeon.hero.talents.get(3).remove(Talent.HIGH_DIET);
			}
			int zoom = PixelScene.defaultZoom;
			try {
				for (int scale : new int[]{2, 3, 4, 5, 6, 7, 8}) {
					PixelScene.defaultZoom = scale;
					StatusPane sample = new StatusPane(false);
					sample.camera = PixelScene.uiCamera;
					sample.setRect(0, 0, 135, 0);
					BitmapText text = Reflect.get(sample, "hungerText");
					ColorBlock[] bar = Reflect.get(sample, "hungerBar");
					float offset = text.y - bar[0].y;
					Image hp = Reflect.get(sample, "hp");
					BitmapText health = Reflect.get(sample, "hpText");
					float top = offset + text.scale.y;
					float bottom = bar.length - offset - text.baseLine();
					h.check(Math.abs(offset - (health.y - hp.y)) < 0.001f && text.scale.y == health.scale.y,
							scale + " 倍与生命数字使用相同字高和偏移");
					h.check(top >= 0 && bottom >= 0 && Math.abs(top - bottom) <= 1f / scale + 0.001f,
							scale + " 倍数字上下留白差不超过一个屏幕像素");
					sample.destroy();
				}
			} finally {
				PixelScene.defaultZoom = zoom;
			}
			Reflect.set(hunger, "level", 125f);
		});
		h.frames(3);
		h.screenshot("satiety");
		for (boolean graphic : new boolean[]{true, false}) {
			h.input("打开英雄属性页", () -> {
				Dungeon.hero.talents.get(3).put(Talent.HIGH_DIET, 4);
				SPDSettings.graphicStats(graphic);
				GameScene.show(new WndHero());
			});
			h.frames(3);
			WndHero window = h.findWindow(WndHero.class);
			h.require(window != null, "属性页正常打开");
			h.check(h.get(() -> Reflect.<List<Gizmo>>get(Reflect.get(window, "stats"), "members").stream()
					.anyMatch(g -> g instanceof RenderedTextBlock && "575/700".equals(((RenderedTextBlock)g).text()))),
					(graphic ? "图形" : "文字") + "属性页也显示剩余饱食度和天赋上限");
			h.screenshot(graphic ? "stats-icons" : "stats-text");
			h.closeWindows();
		}
		h.world("骰子法师的离散生命和饥饿条", () -> {
			Dungeon.hero.talents.get(3).remove(Talent.HIGH_DIET);
			Dungeon.hero.subClass = HeroSubClasses.DICE_MAGE;
			Reflect.set(Dungeon.hero.buff(Hunger.class), "level", 325f);
			Dungeon.hero.HP = Dungeon.hero.HT = 250;
			for (boolean large : new boolean[]{false, true}) {
				StatusPane pane = new StatusPane(large);
				pane.camera = PixelScene.uiCamera;
				pane.setRect(0, large ? 194 : 145, PixelScene.uiCamera.width, 0);
				ShatteredPixelDungeon.scene().addToFront(pane);
				checkBar(h, pane, "125/450", 125f/450);
				h.check(!Reflect.<BitmapText>get(pane, "hpText").visible, "离散生命不显示普通血量文字");
				for (int shield : new int[]{0, 500}) {
					Buff.affect(Dungeon.hero, Barrier.class).setShield(shield);
					pane.update();
					DiceMageUI.HealthPips pips = Reflect.get(pane, "diceHp");
					ColorBlock[] bar = Reflect.get(pane, "hungerBar");
					h.check(pips.visible && pips.height() > 0 && pips.bottom() <= bar[0].y
							&& pips.width() <= (large ? 128 : 50), "多行生命格和 " + shield + " 护盾不遮挡饱食度");
				}
				Buff.detach(Dungeon.hero, Barrier.class);
			}
		});
		h.frames(3);
		h.screenshot("hungry-dice");
	}
}
