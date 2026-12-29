package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndGame;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.utils.Point;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.find;

public class BossReturn implements Scenario {

	public String describe() { return "机甲战用菜单回标题，原战斗读档后再退一次"; }

	private void menu(H h) {
		h.world("打开游戏菜单", () -> GameScene.show(new WndGame()));
		h.frames(12);
		WndGame window = h.findWindow(WndGame.class);
		h.require(window != null, "已经显示游戏菜单");
		h.get(() -> {
			List<Gizmo> buttons = Reflect.get(window, "members");
			RedButton menu = buttons.stream().filter(RedButton.class::isInstance).map(RedButton.class::cast)
					.filter(button -> Messages.get(window, "menu").equals(button.text())).findFirst().orElseThrow();
			Point point = menu.camera().cameraToScreen(menu.centerX(), menu.centerY());
			// 让按钮在处理输入时请求切场景，旧场景还要跑完这一帧。
			PointerEvent.addPointerEvent(new PointerEvent(point.x, point.y, 0, PointerEvent.Type.DOWN, PointerEvent.LEFT));
			PointerEvent.addPointerEvent(new PointerEvent(point.x, point.y, 0, PointerEvent.Type.UP, PointerEvent.LEFT));
			return null;
		});
		h.require(h.waitUntil(() -> Game.scene() instanceof TitleScene, 160), "能回到主菜单");
		h.frames(10);
		h.check(h.get(() -> BossHealthBar.getBossCount() == 0 && BuffIndicator.getBossInstance(0) == null
				&& Reflect.getStatic(BossHealthBar.class, "instance") == null), "标题页没有遗留血条或图标引用");
	}

	public void run(H h) {
		MechBattle.enter(h);
		h.frames(12);
		DwarfMech before = h.get(() -> find(DwarfMech.class));
		int hp = before.HP;
		int slot = h.get(() -> GamesInProgress.curSlot);
		h.require(h.get(() -> BossHealthBar.isAssigned(before) && BuffIndicator.getBossInstance(0) != null),
				"退出前血条已显示");
		menu(h);
		h.screenshot("title");
		h.get(() -> {
			GamesInProgress.curSlot = slot;
			InterlevelScene.mode = InterlevelScene.Mode.CONTINUE;
			Game.switchScene(InterlevelScene.class);
			return null;
		});
		h.waitReady();
		h.frames(12);
		h.check(h.get(() -> {
			DwarfMech after = find(DwarfMech.class);
			return after != before && after.HP == hp && Dungeon.level.locked && BossHealthBar.getBossCount() == 1
					&& BossHealthBar.isAssigned(after) && BuffIndicator.getBossInstance(0) != null
					&& Reflect.get(BuffIndicator.getBossInstance(0), "ch") == after;
		}), "原战斗只恢复机甲自己的血条和状态");
		h.screenshot("continued");
		menu(h);
	}
}
