package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.LevelTeleporter.WndSelectBoss;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.watabou.noosa.Gizmo;
import com.watabou.utils.Point;
import java.util.ArrayList;
import rpdtest.Reflect;
import rpdtest.H;
import rpdtest.Scenario;

public class BossListTouch implements Scenario {
	public String describe() { return "从首领按钮起滑，不误传送，短按仍能选择"; }

	public void run(H h) {
		Arena.start(h);
		h.world("打开首领直达", () -> GameScene.show(new WndSelectBoss()));
		h.frames(4);
		WndSelectBoss win = h.findWindow(WndSelectBoss.class);
		ScrollPane pane = h.get(() -> {
			ArrayList<Gizmo> children = Reflect.get(win, "members");
			for (Gizmo child : children) if (child instanceof ScrollPane) return (ScrollPane) child;
			return null;
		});
		h.require(pane != null && pane.content().height() > pane.height(), "列表可滚动");
		int depth = h.get(() -> Dungeon.depth);
		h.screenshot("boss-top");
		for (int y : new int[]{128, 104, 58, 28}) {
			Point point = h.get(() -> pane.camera().cameraToScreen(pane.left()+60, pane.top()+y));
			Feedback_ChallengeTouch.input(h, point, true);
		}
		h.check(h.get(() -> pane.content().camera.scroll.y > 40), "按住第七行上滑到底");
		Point end = h.get(() -> pane.camera().cameraToScreen(pane.left()+60, pane.top()+28));
		Feedback_ChallengeTouch.input(h, end, false);
		h.check(h.findWindow(WndSelectBoss.class) == win && h.get(() -> Dungeon.depth) == depth, "松手不跳层");
		h.screenshot("boss-bottom");
		Point dragon = h.get(() -> pane.content().camera.cameraToScreen(60, 148));
		Feedback_ChallengeTouch.tap(h, dragon);
		h.check(h.findWindow(WndSelectBoss.class) == win && h.gameLogContains("镐"), "轻点巨龙仍检查镐子");
		h.closeWindows();
	}
}
