package rpdtest.scenarios;

import com.badlogic.gdx.Input;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.input.KeyEvent;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Point;
import java.util.List;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.CrocodileDive.hidden;
import static rpdtest.scenarios.RegionBossSupport.*;

public class CrocodileOpening implements Scenario {

	public String describe() { return "中央水潭、强化警示、首次按键与触控、首次出水及开场存读"; }

	static SewerBossLevel.Crocodile floor() {
		return (SewerBossLevel.Crocodile) Dungeon.level;
	}

	static SewerCrocodile ambusher() {
		return Reflect.get(Reflect.get(floor(), "ambush"), "crocodile");
	}

	static int occurrences(String key) {
		String message = Messages.get(SewerCrocodile.class, key);
		List<RenderedTextBlock> entries = Reflect.get(Reflect.get(Game.scene(), "log"), "members");
		int count = 0;
		for (RenderedTextBlock line : entries) {
			String text = line.text();
			if (text != null) count += (text.length() - text.replace(message, "").length()) / message.length();
		}
		return count;
	}

	static final int KEYBOARD = -2;

	static void waitButton(H h, int button) {
		h.input(button == KEYBOARD ? "按空格" : "点等待", () -> {
			if (button == KEYBOARD) {
				KeyEvent.addKeyEvent(new KeyEvent(Input.Keys.SPACE, true));
				KeyEvent.addKeyEvent(new KeyEvent(Input.Keys.SPACE, false));
				KeyEvent.processKeyEvents();
			} else {
				Component wait = Reflect.get(Reflect.get(Game.scene(), "toolbar"), "btnWait");
				Point at = wait.camera().cameraToScreen(wait.centerX(), wait.centerY());
				PointerEvent.addPointerEvent(new PointerEvent(at.x, at.y, 0, PointerEvent.Type.DOWN, button));
				PointerEvent.addPointerEvent(new PointerEvent(at.x, at.y, 0, PointerEvent.Type.UP, button));
				PointerEvent.processPointerEvents();
			}
		});
		h.waitReady();
		h.frames(5);
	}

	private static boolean revealed() {
		return BossHealthBar.isAssigned() && DungeonMusic.current() == DungeonMusic.Theme.CROCODILE;
	}

	private static boolean concealed() {
		return !BossHealthBar.isAssigned() && DungeonMusic.current() != DungeonMusic.Theme.CROCODILE;
	}

	static int enterPool(H h) {
		h.setHeroHP(1000, 1000);
		h.gotoLevel(6, SewerBossLevel.Crocodile.class);
		int entry = h.get(() -> Reflect.<int[]>get(floor(), "lair")[0]);
		int bank = h.get(() -> entry - floor().width());
		h.world("准备岸边", () -> {
			Level.set(bank, Terrain.EMPTY);
			GameScene.updateMap(bank);
			h.require(floor().water[entry] && !floor().locked && !hidden()
					&& floor().mobs.stream().noneMatch(SewerCrocodile.class::isInstance), "尚无鳄鱼且未封门");
		});
		move(h, bank);
		h.tap(entry);
		h.frames(4);
		h.world("第一步", () -> {
			h.require(Dungeon.hero.pos == entry && floor().locked && hidden(), "踏入中央池才封门潜伏");
			h.check(Actor.findChar(entry) == Dungeon.hero && concealed()
					&& !ambusher().sprite.visible, "英雄占格，鳄鱼隐藏血条与战斗音乐");
			h.check(!floor().warningActive() && occurrences("unseen") == 0 && occurrences("notice") == 0,
					"第一步静默");
		});
		return bank;
	}

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "SEWERROLL");
		enterPool(h);
		CrocodileDive.bubbles(h, false, "第一步静默，不提前露出气泡");
		h.saveAndReload();
		h.check(h.get(() -> hidden() && !floor().warningActive() && concealed() && !ambusher().sprite.visible), "开场水下读档");
		advance(h, 1);
		CrocodileDive.bubbles(h, true, "开场警示出现后才冒泡");
		h.screenshot("eight");
		h.require(h.get(() -> floor().warningActive() && occurrences("unseen") == 8), "第二步警示恰好八次");
		h.saveAndReload();
		h.frames(5);
		h.check(h.get(() -> occurrences("unseen") == 8), "警示阶段读档不丢失或重复");
		float before = h.get(Actor::now);
		h.input("仅悬停", () -> {
			PointerEvent.addPointerEvent(new PointerEvent(30, 30, 81, PointerEvent.Type.HOVER));
			PointerEvent.processPointerEvents();
		});
		waitButton(h, PointerEvent.LEFT);
		h.check(h.get(() -> Actor.now() == before && occurrences("unseen") == 8
				&& occurrences("last_turn") == 0), "第一次点击不行动也不折叠警示，悬停不算操作");
		h.saveAndReload();
		waitButton(h, KEYBOARD);
		h.screenshot("last");
		h.check(h.get(() -> Actor.now() == before + 1 && occurrences("unseen") == 8
				&& occurrences("last_turn") == 1), "已消耗点击后再读档，第二次按键行动、警示仍保留");
		h.saveAndReload();
		h.frames(5);
		h.screenshot("last-reload");
		h.check(h.get(() -> concealed() && occurrences("unseen") == 8 && occurrences("last_turn") == 1),
				"出水前重新载入仍有警示和末回合提醒");
		advance(h, 1);
		CrocodileDive.bubbles(h, false, "第一次出水时停掉气泡");
		h.screenshot("surface");
		h.check(h.get(() -> !hidden() && revealed() && !floor().warningActive() && occurrences("unseen") == 1
				&& occurrences("notice") == 1 && Dungeon.hero.rooted), "首次出水才有血条、战斗音乐、吼叫和缠绕");
		h.saveAndReload();
		h.check(h.get(() -> !hidden() && revealed() && floor().locked && Reflect.get(floor(), "lair") == null
				&& floor().mobs.stream().filter(SewerCrocodile.class::isInstance).count() == 1), "出水后重载不重开");
	}
}
