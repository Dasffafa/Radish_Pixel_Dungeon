package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChallenges;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.NinePatch;
import com.watabou.utils.Point;
import java.util.ArrayList;
import rpdtest.Reflect;

import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_ChallengeTouch implements Scenario {

	@Override
	public String describe() {
		return "挑战说明显示在列表前，拖出列表不关窗，窗外短按仍关闭";
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		h.timeScale(1);
		verify(h);
	}

	void verify(H h) {
		h.world("先打开并移除一层旧窗口，模拟场景中留有空位", () -> {
			WndMessage earlier = new WndMessage("先前窗口");
			GameScene.show(earlier);
			GameScene.show(new WndChallenges(Dungeon.challenges, false));
			earlier.hide();
		});
		h.frames(4);
		WndChallenges window = h.findWindow(WndChallenges.class);
		h.require(window != null, "已打开局内挑战列表");
		ScrollPane pane = h.get(() -> {
			ArrayList<Gizmo> children = Reflect.get(window, "members");
			for (Gizmo g : children) if (g instanceof ScrollPane) return (ScrollPane) g;
			return null;
		});
		h.require(pane != null, "挑战项在滚动区域内");
		Point info = h.get(() -> {
			ArrayList<WndChallenges.CanScrollInfo> buttons = Reflect.get(window, "infos");
			WndChallenges.CanScrollInfo button = buttons.get(1);
			return button.camera().cameraToScreen(button.left() + button.width() / 2, button.top() + button.height() / 2);
		});
		tap(h, info);
		WndMessage explanation = h.findWindow(WndMessage.class);
		h.check(explanation != null, "点击蓝色按钮可以查看挑战说明");
		h.check(h.get(() -> explanation != null && Game.scene().indexOf(explanation) > Game.scene().indexOf(window)),
				"说明绘制在挑战列表前方");
		h.screenshot("challenge-info");
		if (explanation != null) h.get(() -> { explanation.hide(); return null; });

		for (int n = 0; n < Challenges.NAME_IDS.length; n++) {
			final int index = n;
			Point icon = h.get(() -> {
				ArrayList<WndChallenges.CanScrollInfo> buttons = Reflect.get(window, "infos");
				WndChallenges.CanScrollInfo button = buttons.get(index);
				pane.setScrollY(button.top() - 50);
				return button.camera().cameraToScreen(button.left() + button.width() / 2, button.top() + button.height() / 2);
			});
			tap(h, icon);
			WndMessage message = h.findWindow(WndMessage.class);
			h.check(h.get(() -> message != null && Game.scene().indexOf(message) > Game.scene().indexOf(window)),
					"说明可见 " + Challenges.NAME_IDS[n]);
			if (message != null) h.get(() -> { message.hide(); return null; });
		}
		h.get(() -> { pane.setScrollY(0); return null; });
		Point start = h.get(() -> window.camera().cameraToScreen(50, 130));
		Point mid = h.get(() -> window.camera().cameraToScreen(50, 103));
		Point end = h.get(() -> window.camera().cameraToScreen(50, 67));
		// 窄屏上固定的横坐标可能正好落在边框内。选择留白较宽的一侧。
		Point outside = h.get(() -> window.camera().y >= window.camera().x
				? new Point(end.x, window.camera().y / 2)
				: new Point(window.camera().x / 2, end.y));
		h.require(h.get(() -> !Reflect.<NinePatch>get(window, "chrome")
				.overlapsScreenPoint(outside.x, outside.y)), "触摸起点在边框外");
		input(h, start, true);
		input(h, mid, true);
		input(h, end, true);
		h.check(h.get(() -> pane.content().camera.scroll.y > 0), "列表跟随手势滚动");
		input(h, outside, false);
		h.check(h.findWindow(WndChallenges.class) == window, "从列表内滑至窗外松手不关闭");
		if (h.findWindow(WndChallenges.class) == window) {
			input(h, outside, true);
			input(h, info, true);
			input(h, info, false);
			h.check(h.findWindow(WndMessage.class) == null, "从窗外拖入不触发松手位置的说明");
			tap(h, outside);
			h.check(h.findWindow(WndChallenges.class) == null, "单击窗外正常关闭");
		}
		h.closeWindows();
	}

	static void tap(H h, Point point) {
		input(h, point, true);
		input(h, point, false);
	}

	static void input(H h, Point point, boolean down) {
		h.get(() -> {
			PointerEvent.addPointerEvent(new PointerEvent(point.x, point.y, 0,
					down ? PointerEvent.Type.DOWN : PointerEvent.Type.UP, PointerEvent.LEFT));
			PointerEvent.processPointerEvents();
			return null;
		});
		h.frames(1);
	}
}
