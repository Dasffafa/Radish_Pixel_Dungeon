package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoBuff;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import java.util.List;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoMob;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Point;
import java.util.Map;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class BuffNumberLayout implements Scenario {
	public String describe() { return "英雄、首领、怪物详情状态数字居中且不遮挡，点击仍打开状态说明"; }

	private void counts(Char ch) {
		Buff.affect(ch, Bless.class, 7f);
		Buff.affect(ch, Roots.class, 12f);
		Buff.affect(ch, Weakness.class, 99f);
		Buff.affect(ch, Barrier.class).setShield(138);
		Buff.affect(ch, Haste.class, 1f);
		Buff.affect(ch, Blindness.class, 10f);
	}

	private Component verify(H h, BuffIndicator bar, String header, int expected) {
		Map<Buff, Component> buttons = Reflect.get(bar, "buffButtons");
		h.require(buttons.size() >= 6, "有完整状态行");
		int seen = 0;
		float right = -Float.MAX_VALUE;
		Component chosen = null;
		for (Map.Entry<Buff, Component> e : buttons.entrySet()) {
			Component button = e.getValue();
			BitmapText count = Reflect.get(button, "text");
			Image icon = Reflect.get(button, "icon");
			if (!count.visible || !button.visible) continue;
			float px = 1f / button.camera().zoom;
			String label = header + " " + e.getKey().iconTextDisplay();
			h.check(Math.abs(count.x + count.width()/2 - icon.x - icon.width()/2) <= px/2 + .001f,
					label + " 与图标中心最多相差半个屏幕像素");
			h.check(count.x >= button.left() - .001f && count.x + count.width() <= button.right() + .001f
							&& count.y + count.height() <= button.bottom() + .001f,
					label + " 描边在按钮内");
			h.check(count.y >= icon.y + icon.height()/2 - .001f, label + " 图案中部可见");
			h.check(count.x >= right - .001f, label + " 与左侧数字分离");
			right = count.x + count.width();
			seen++;
			if (e.getKey() instanceof Weakness) chosen = button;
		}
		h.require(chosen != null && seen >= expected, header + " 看到 " + seen + " 组长短数字");
		return chosen;
	}

	private void checkTap(H h, Component target, Rat rat) {
		h.input("轻触首领虚弱图标下方的数字", () -> {
			BitmapText label = Reflect.get(target, "text");
			Point p = target.camera().cameraToScreen(target.centerX(), label.y + label.height()/2);
			for (PointerEvent.Type type : new PointerEvent.Type[]{PointerEvent.Type.DOWN, PointerEvent.Type.UP}) {
				PointerEvent.addPointerEvent(new PointerEvent(p.x, p.y, 0, type, PointerEvent.LEFT));
			}
			PointerEvent.processPointerEvents();
		});
		h.frames(8);
		WndInfoBuff window = h.findWindow(WndInfoBuff.class);
		h.check(window != null && h.get(() -> {
			String expected = Messages.titleCase(rat.buff(Weakness.class).name());
			for (Gizmo child : Reflect.<List<Gizmo>>get(window, "members")) {
				if (child instanceof IconTitle) {
					return expected.equals(Reflect.<RenderedTextBlock>get(child, "tfLabel").text());
				}
			}
			return false;
		}), "打开虚弱而非相邻状态的说明");
		h.closeWindows();
	}

	public void run(H h) {
		Arena.start(h);
		String previousVersion = Game.version;
		h.get(() -> Game.version = "0.9.58-base2.4.2 Build 2026-12-30_09-39-46");
		try {
			h.saveAndReload();
		} finally {
			h.get(() -> Game.version = previousVersion);
		}
		Rat rat = Arena.dummy(h, Arena.c(9, 10));
		h.world("同一组状态", () -> {
			counts(Dungeon.hero);
			counts(rat);
			BossHealthBar.assignBoss(rat);
			BuffIndicator.refreshHero();
		});
		h.frames(10);
		h.screenshot("rows");
		Component target = h.get(() -> {
			Component hero = verify(h, Reflect.getStatic(BuffIndicator.class, "heroInstance"), "英雄", 6);
			BossHealthBar boss = Reflect.getStatic(BossHealthBar.class, "instance");
			h.check(hero.bottom() <= boss.top() || hero.top() >= boss.bottom(), "首领栏避开英雄状态行");
			return verify(h, BuffIndicator.getBossInstance(0), "首领", 6);
		});
		checkTap(h, target, rat);
		h.examine(rat.pos);
		h.frames(8);
		h.screenshot("mob");
		WndInfoMob window = h.findWindow(WndInfoMob.class);
		h.world("检查详情行", () -> verify(h, AttributeViewerBuffs.indicator(window), "查看", 6));
		h.closeWindows();
		h.world("压缩至十个状态", () -> {
			for (Char ch : new Char[]{rat, Dungeon.hero}) {
				Buff.affect(ch, Hex.class, 17f);
				Buff.affect(ch, Recharging.class, 21f);
				Buff.affect(ch, Adrenaline.class, 89f);
				Buff.affect(ch, Vulnerable.class, 99f);
			}
			BuffIndicator.refreshHero();
			BuffIndicator.refreshAllBosses();
		});
		h.frames(8);
		h.screenshot("dense");
		h.world("检查紧邻三位数", () -> {
			BuffIndicator bar = Reflect.getStatic(BuffIndicator.class, "heroInstance");
			verify(h, bar, "拥挤英雄", 10);
			BitmapText version = Reflect.get(Reflect.get(Game.scene(), "menu"), "version");
			if (!Reflect.<Boolean>get(bar, "large")) {
				for (Component b : Reflect.<Map<Buff, Component>>get(bar, "buffButtons").values()) {
					h.check(!b.visible || b.right() <= version.x + .001f, "状态数字避开版本号");
				}
			}
			verify(h, BuffIndicator.getBossInstance(0), "拥挤首领", 10);
		});
		h.world("压缩至十四个状态", () -> {
			Buff.affect(rat, Cripple.class, 12f);
			Buff.affect(rat, Vertigo.class, 7f);
			Buff.affect(rat, Paralysis.class, 27f);
			Buff.affect(rat, Light.class, 21f);
			BuffIndicator.refreshAllBosses();
		});
		h.frames(8);
		h.screenshot("full");
		h.world("状态栏避开右上敌人数按钮", () -> {
			Component danger = Reflect.get(Reflect.get(Game.scene(), "menu"), "danger");
			BuffIndicator bar = BuffIndicator.getBossInstance(0);
			for (Component b : Reflect.<Map<Buff, Component>>get(bar, "buffButtons").values()) {
				h.check(!b.visible || b.right() <= danger.left() || b.top() >= danger.bottom(),
						"状态按钮与敌人数热区分开");
			}
		});
		checkTap(h, h.get(() -> verify(h, BuffIndicator.getBossInstance(0), "满排首领", 14)), rat);
	}
}
