package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.InventorySlot;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUseItem;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Point;
import java.util.ArrayList;
import rpdtest.Reflect;

import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_BagTouch implements Scenario {

	@Override
	public String describe() {
		return "背包滑动不触发长按或点击，正常短按与长按不受影响";
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		h.timeScale(1);
		verify(h);
	}

	void verify(H h) {
		Item wand = h.give(new WandOfMagicMissile());
		h.require(h.get(() -> !Dungeon.quickslot.contains(wand)), "测试法杖起初不在快捷栏");
		Point start = open(h, wand);
		Point far = new Point(start.x, start.y + 58);
		Feedback_ChallengeTouch.input(h, start, true);
		Feedback_ChallengeTouch.input(h, far, true);
		h.frames(100);
		Feedback_ChallengeTouch.input(h, far, false);
		h.check(h.get(() -> !Dungeon.quickslot.contains(wand)), "从法杖格滑出并停留，未设置快捷栏");
		h.check(h.findWindow(WndBag.class) != null, "滑动后背包仍在");
		h.closeWindows();

		start = open(h, wand);
		Feedback_ChallengeTouch.input(h, start, true);
		Feedback_ChallengeTouch.input(h, far, true);
		Feedback_ChallengeTouch.input(h, start, true);
		Feedback_ChallengeTouch.input(h, start, false);
		h.check(h.findWindow(WndUseItem.class) == null && h.findWindow(WndBag.class) != null, "滑回原格释放也不算点击");
		h.closeWindows();

		start = open(h, wand);
		Feedback_ChallengeTouch.tap(h, start);
		h.check(h.findWindow(WndUseItem.class) != null, "短按仍能打开道具操作");
		h.closeWindows();
		h.world("复查原地长按前清空该法杖的快捷栏", () -> Dungeon.quickslot.clearItem(wand));

		start = open(h, wand);
		Feedback_ChallengeTouch.input(h, start, true);
		Feedback_ChallengeTouch.input(h, new Point(start.x + 2, start.y + 1), true);
		h.frames(100);
		Feedback_ChallengeTouch.input(h, start, false);
		h.check(h.get(() -> Dungeon.quickslot.contains(wand)), "原地长按带轻微抖动仍能设置快捷栏");
		h.closeWindows();
	}

	private Point open(H h, Item item) {
		h.world("打开背包", () -> GameScene.show(new WndBag(Dungeon.hero.belongings.backpack)));
		h.frames(4);
		return itemCenter(h, h.findWindow(WndBag.class), item);
	}

	static Point itemCenter(H h, WndBag bag, Item item) {
		Point start = h.get(() -> {
			Component content = Reflect.get(bag, "content");
			ArrayList<Gizmo> slots = Reflect.get(content, "members");
			for (Gizmo g : slots) {
				if (g instanceof InventorySlot && ((InventorySlot) g).item() == item) {
					InventorySlot slot = (InventorySlot) g;
					return slot.camera().cameraToScreen(slot.left() + slot.width() / 2, slot.top() + slot.height() / 2);
				}
			}
			return null;
		});
		h.require(start != null, "找到背包中的 " + item.getClass().getSimpleName());
		return start;
	}
}
