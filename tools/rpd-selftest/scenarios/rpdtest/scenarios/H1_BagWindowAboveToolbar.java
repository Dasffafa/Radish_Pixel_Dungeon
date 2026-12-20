package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.InventoryPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Tag;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

/**
 * 三种界面布局（0 安卓 / 1 全尺寸 / 2 桌面）下打开背包窗口：
 * 窗口底边必须落在工具栏上沿之上，任何布局的底部按钮都不得压住窗口底边框。
 * 桌面布局还额外断言工具栏整体位于常驻背包面板上方。
 */
@Scenario.Viewport(width = 1280, height = 800)
public class H1_BagWindowAboveToolbar implements Scenario {

	@Override
	public String describe() {
		return "三种界面布局下背包窗口底边都应完全在工具栏上方，不被按钮遮挡";
	}

	@Override
	public void run( H h ) {
		h.newGame( HeroClasses.WARRIOR, "1" );

		verifyLayouts( h, 0, 1, 2 );
	}

	private static void checkPrompt(H h, GameScene scene, Component status, InventoryPane pane) {
		Component log = Reflect.get(scene, "log");
		boolean original = SPDSettings.flipTags();
		for (String text : new String[]{Messages.get(Item.class, "prompt"), Messages.get(Toolbar.class, "examine_prompt")}) {
			GameScene.selectCell(new CellSelector.Listener() {
				public void onSelect(Integer cell) {}
				public String prompt() { return text; }
			});
			for (boolean left : new boolean[]{true, false}) {
				SPDSettings.flipTags(left);
				GameScene.layoutTags();
				Component prompt = Reflect.get(scene, "prompt");
				float right = pane != null && pane.visible ? pane.left() : PixelScene.uiCamera.width;
				h.check(prompt.bottom() <= status.top() - 2 && (prompt.left() >= log.right() || log.top() <= prompt.top() - 2),
						text + " 避开大界面状态栏和日志");
				h.check(prompt.left() >= (left ? Tag.SIZE : 0) && prompt.right() <= right,
						text + " 避开侧边按钮和常驻背包");
			}
			GameScene.cancelCellSelector();
			h.check(log.top() == status.top() - 2, "大界面取消选格复位日志");
		}
		SPDSettings.flipTags(original);
		GameScene.layoutTags();
	}

	static void verifyLayouts( H h, int... layouts ) {
		for (int layout : layouts) {
			h.world( "switch to layout " + layout, () -> SPDSettings.interfaceSize( layout ) );
			h.saveAndReload(); // 重建 GameScene 以应用界面档位

			h.checkFatal( h.get( () -> SPDSettings.interfaceSize() == layout ), "实际启用布局 " + layout );
			h.world( "open bag window (layout " + layout + ")", () -> GameScene.show( new WndBag( Dungeon.hero.belongings.backpack ) ) );
			h.frames( 10 );
			h.screenshot( "bag-window-layout-" + layout );

			final int size = layout;
			final float[] m = h.get( () -> {
				GameScene scene = (GameScene) Game.scene();
				InventoryPane pane = Reflect.get( scene, "inventory" );
				Toolbar toolbar = Reflect.get( scene, "toolbar" );
				WndBag wnd = (WndBag) WndBag.INSTANCE;
				float zoom = wnd.camera().zoom;
				java.util.List<?> members = Reflect.get( scene, "members" );
				return new float[]{
						(wnd.camera().y + wnd.camera().screenHeight()) / zoom, // 窗口底边（含边框，屏幕自顶向下单位）
						toolbar.top(),
						toolbar.height(),
						pane == null || !pane.visible ? -1 : pane.top(),
						members.indexOf( wnd ) > members.indexOf( toolbar ) ? 1 : 0, // 窗口是否在工具栏之前绘制
						PixelScene.uiCamera.width
				};
			} );

			float windowBottom = m[0];
			float toolbarTop = m[1];
			float toolbarHeight = m[2];
			float paneTop = m[3];
			float uiWidth = m[5];
			boolean windowInFront = m[4] == 1;
			// 窗口与工具栏区间是否相交（工具栏横贯全宽，只看纵向）
			boolean intersectsToolbar = windowBottom > toolbarTop;

			h.note( "layout=" + size + " windowBottom=" + windowBottom + " toolbarTop=" + toolbarTop
					+ " toolbarHeight=" + toolbarHeight + " paneTop=" + paneTop + " windowInFront=" + windowInFront );

			h.check( windowBottom <= toolbarTop || !intersectsToolbar || windowInFront,
					"布局 " + size + "：背包窗口要么完全在工具栏上方（windowBottom=" + windowBottom
							+ " <= toolbarTop=" + toolbarTop + "），要么在相交时盖住工具栏而不是被按钮压住" );
			if (size == 2) {
				h.check( paneTop >= toolbarTop + toolbarHeight - 0.5f,
						"布局 2：工具栏整体位于常驻背包面板上方（toolbarTop+height=" + (toolbarTop + toolbarHeight)
								+ " <= paneTop=" + paneTop + "）" );
			}
			if (size > 0) {
				h.world("检查底部状态栏与快捷栏", () -> {
					GameScene scene = (GameScene)Game.scene();
					Toolbar toolbar = Reflect.get(scene, "toolbar");
					Component status = Reflect.get(scene, "status");
					Image busy = Reflect.get(status, "busy");
					Component hp = Reflect.get(status, "heroInfoOnBar");
					Component[] buttons = Reflect.get(toolbar, "btnQuick");
					InventoryPane pane = Reflect.get(scene, "inventory");
					boolean collapse = pane != null && pane.visible;
					if (WndBag.INSTANCE != null) WndBag.INSTANCE.hide();
					if (collapse) {
						checkPrompt(h, scene, status, pane);
						GameScene.toggleInvPane();
					}
					checkPrompt(h, scene, status, pane);
					float width = toolbar.width();
					try {
						for (float w : new float[]{width, PixelScene.MIN_WIDTH_FULL}) {
							toolbar.setSize(w, toolbar.height());
							float left = toolbar.right();
							for (Component button : buttons) {
								if (button.visible) left = Math.min(left, button.left());
							}
							float boundary = Math.max(hp.right(), busy.x + busy.width());
							h.check(left >= boundary, "布局 " + size + " 宽 " + w + " 首格左边 " + left + " 避开血条和时钟 " + boundary);
						}
					} finally {
						toolbar.setSize(width, toolbar.height());
						if (collapse) GameScene.toggleInvPane();
					}
				});
			}
		}
	}
}
