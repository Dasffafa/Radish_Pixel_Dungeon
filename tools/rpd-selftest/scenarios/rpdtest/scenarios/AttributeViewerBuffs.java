package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidBear;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidOakSage;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.MobAttributeViewer;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoMob;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.noosa.ui.Component;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.List;
import java.util.Map;

public class AttributeViewerBuffs implements Scenario {

	@Override
	public String describe() {
		return "属性值查看器显示熊的护盾和其他状态，读档后仍可查看，查看英雄不影响状态栏";
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		MobAttributeViewer viewer = h.give(new MobAttributeViewer());
		int cell = Arena.c(11, 10);
		DruidBear bear = new DruidBear();
		bear.state = bear.PASSIVE;
		bear.HT = 151;
		bear.HP = 91;
		h.spawn(bear, cell);
		h.spawn(new DruidOakSage(), Arena.c(10, 11));
		h.rest(1);
		h.require(h.get(() -> bear.shielding() > 0 && bear.buff(Barrier.class) != null), "橡木智者给熊加盾");
		inspect(h, viewer, cell);
		checkWindow(h, h.findWindow(MobAttributeViewer.WndMobInfo.class), bear, "只有护盾");
		h.affect(bear, Bless.class, 15);
		inspect(h, viewer, cell);
		checkWindow(h, h.findWindow(MobAttributeViewer.WndMobInfo.class), bear, "护盾和祝福");
		h.check(h.get(() -> {
			MobAttributeViewer.CharTitle title = new MobAttributeViewer.CharTitle(bear);
			try {
				RenderedTextBlock name = Reflect.get(title, "name");
				name.text("超长名字的德鲁伊之熊");
				title.setRect(0, 0, 96, 0);
				BuffIndicator bar = Reflect.get(title, "buffs");
				Component hp = Reflect.get(title, "health");
				return bar.allBuffsVisible() && bar.top() >= name.bottom() && hp.top() >= bar.bottom();
			} finally {
				title.destroy();
			}
		}), "窄窗口的图标可独立换行，不遮住长名字和生命条");
		h.examine(cell);
		checkWindow(h, h.findWindow(WndInfoMob.class), bear, "普通查看");
		h.saveAndReload();
		DruidBear restored = h.get(() -> (DruidBear) Actor.findChar(cell));
		MobAttributeViewer restoredViewer = h.get(() -> Dungeon.hero.belongings.getItem(MobAttributeViewer.class));
		h.require(h.get(() -> restored.shielding() > 0 && restored.buff(Bless.class) != null), "读档保留两个状态");
		inspect(h, restoredViewer, cell);
		checkWindow(h, h.findWindow(MobAttributeViewer.WndMobInfo.class), restored, "读档后");
		BuffIndicator hud = h.get(() -> Reflect.getStatic(BuffIndicator.class, "heroInstance"));
		h.affect(h.get(() -> Dungeon.hero), Talent.LethalMomentumTracker.class, 1f);
		inspect(h, restoredViewer, h.heroPos());
		h.require(h.findWindow(MobAttributeViewer.WndMobInfo.class) != null, "查看英雄");
		h.check(h.get(() -> Dungeon.hero.buff(Talent.LethalMomentumTracker.class) != null), "查看英雄不会用掉手起刀落");
		h.closeWindows();
		h.check(hud != null && h.get(() -> hud == Reflect.getStatic(BuffIndicator.class, "heroInstance")), "英雄状态栏仍接收刷新");
	}

	private void inspect(H h, MobAttributeViewer viewer, int cell) {
		h.use(viewer, "inspect");
		h.input("选择要查看的单位", () -> GameScene.handleCell(cell));
		h.frames(4);
	}

	private void checkWindow(H h, Window window, DruidBear bear, String label) {
		h.require(window != null, label + "打开信息窗口");
		h.frames(4);
		h.screenshot("viewer");
		h.check(h.get(() -> {
			BuffIndicator bar = indicator(window);
			if (bar == null) return false;
			Map<Buff, Component> buttons = Reflect.get(bar, "buffButtons");
			for (Buff buff : bear.buffs()) {
				if (BuffIndicator.NONE.equals(buff.icon())) continue;
				Component button = buttons.get(buff);
				if (button == null || !button.visible || !Float.isFinite(button.left())
						|| button.left() < bar.left() - 1 || button.right() > ((Component) bar.parent).right() + 1) return false;
			}
			return bar.width() > 0 && bar.allBuffsVisible();
		}), label + "每个状态都有可见图标");
		h.closeWindows();
	}

	private BuffIndicator indicator(Group group) {
		for (Gizmo child : Reflect.<List<Gizmo>>get(group, "members")) {
			if (child instanceof BuffIndicator) return (BuffIndicator) child;
			if (child instanceof Group) {
				BuffIndicator found = indicator((Group) child);
				if (found != null) return found;
			}
		}
		return null;
	}
}
