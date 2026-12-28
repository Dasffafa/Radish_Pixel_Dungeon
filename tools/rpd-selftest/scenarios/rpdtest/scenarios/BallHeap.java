package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCellContents;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BreakBallEntity;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BreakBall;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RightClickMenu;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class BallHeap implements Scenario {
	public String describe() { return "地面破坏球长按菜单与蓄力，取消不拆堆，打飞保留原球属性"; }

	private void examine(H h, int cell) {
		h.examine(cell);
		WndCellContents info = h.findWindow(WndCellContents.class);
		h.require(info != null, "放大镜显示地面物品");
		h.screenshot("examine");
		h.world("放大镜只供查看", () -> {
			List<Gizmo> rows = Reflect.get(info, "members");
			int items = 0;
			for (Gizmo row : rows) if (row instanceof RedButton) {
				String label = ((RedButton) row).text();
				h.check(!label.equals(Messages.get(BreakBall.class, "ac_knock")), "没有打飞按钮");
				items++;
			}
			h.check(items > 0, "保留物品条目");
		});
		h.closeWindows();
	}

	private void swing(H h, int cell, int side, float charge) {
		int listeners = h.get(BallLanding::scrollListeners);
		h.input("长按物品", () -> {
			CellSelector.Listener listener = Reflect.getStatic(GameScene.class, "defaultCellListener");
			listener.onRightClick(cell);
		});
		h.frames(5);
		if (charge == 0) h.screenshot("heap-actions");
		WndCellContents multi = h.findWindow(WndCellContents.class);
		if (multi != null) h.screenshot("ball-and-heap");
		h.input("点打飞", () -> {
			if (multi != null) {
				List<Gizmo> rows = Reflect.get(multi, "members");
				for (Gizmo row : rows) {
					if (row instanceof RedButton && ((RedButton)row).text().equals(Messages.get(BreakBall.class, "ac_knock"))) {
						Reflect.call(row, "onClick", new Class[0]);
						return;
					}
				}
				throw new AssertionError("多对象检视缺少打飞");
			}
			List<Gizmo> ui = Reflect.get(Game.scene(), "members");
			for (Gizmo child : ui) {
				if (child instanceof RightClickMenu && child.alive) {
					RedButton[] buttons = Reflect.get(child, "buttons");
					h.require(buttons.length == 3, "同时保留拾取、打飞、检视");
					Reflect.call(buttons[1], "onClick", new Class[0]);
					return;
				}
			}
			throw new AssertionError("没有长按菜单");
		});
		BallLanding.release(h, cell, side, charge, listeners);
	}

	public void run(H h) {
		Arena.start(h);
		h.timeScale(1f);
		int cell = Arena.c(11, 10);
		BreakBall item = h.give(new BreakBall());
		h.world("直接投掷", () -> {
			item.level(3);
			item.setVariant(BreakBall.VARIANT_2);
			item.baseStrReq = 13;
			item.quantity(1);
		});
		h.use(item, Item.AC_THROW);
		h.selectCell(cell);
		h.waitReady();
		Heap heap = h.get(() -> Dungeon.level.heaps.get(cell));
		h.require(heap != null && heap.peek() == item && h.get(BreakBall::findEntity) == null, "落地时是散落物品");
		float before = h.now();
		float life = h.get(item::durabilityLeft);
		examine(h, cell);
		swing(h, cell, 1, 0);
		swing(h, cell, -1, 1);
		h.check(h.get(() -> heap.peek() == item && item.durabilityLeft() == life && BreakBall.findEntity() == null)
				&& h.now() == before, "取消、打空不扣耐久或回合");
		h.world("检查其他堆", () -> {
			heap.type = Heap.Type.FOR_SALE;
			h.check(BreakBall.knockAction(heap) == null, "不能打飞商品");
			heap.type = Heap.Type.CHEST;
			h.check(BreakBall.knockAction(heap) == null, "不能打飞未开箱物品");
			heap.type = Heap.Type.HEAP;
			item.quantity(2);
		});
		swing(h, cell, 1, 0.05f);
		h.world("检查拆堆", () -> {
			BreakBallEntity entity = BreakBall.findEntity();
			h.require(entity != null && entity.getSourceItem() != null, "实体保留原球");
			BreakBall ball = entity.getSourceItem();
			h.check(entity.HP == 35 && entity.HT == 35, "三级球获得额外生命");
			h.check(heap.peek() == item && item.quantity() == 1 && item.durabilityLeft() == life, "原堆只少一颗");
			h.check(ball != item && ball.level() == 3 && ball.variant == item.variant && ball.baseStrReq == item.baseStrReq
					&& ball.quantity() == 1 && Math.abs(life - ball.durabilityLeft() - ball.durabilityPerUse()) < 0.01f,
					"新球保留等级、变体和重量，只扣一次耐久");
		});
		h.check(h.now() == before + 1, "发射只耗一回合");
		h.world("目标变更时不能移走堆上的新物品", () -> {
			heap.type = Heap.Type.FOR_SALE;
			h.check(item.launchFrom(heap) == null && heap.peek() == item, "出手时重新核对原堆");
			heap.type = Heap.Type.HEAP;
		});
		h.require(h.get(() -> BreakBall.findEntity().pos == cell), "轻击后实体与物品堆同格");
		examine(h, cell);
		swing(h, cell, 1, 0.65f);
		h.check(h.get(() -> BreakBall.findEntity().pos != cell && heap.peek() == item && item.durabilityLeft() == life),
				"从多对象检视打飞实体，不碰下面的球");
		swing(h, cell, 1, 0.05f);
		h.check(h.get(() -> Dungeon.level.heaps.get(cell) == null && Dungeon.level.mobs.stream()
				.anyMatch(m -> m instanceof BreakBallEntity && ((BreakBallEntity)m).getSourceItem() == item)),
				"最后一颗直接变成场上实体，不残留空堆");
	}
}
