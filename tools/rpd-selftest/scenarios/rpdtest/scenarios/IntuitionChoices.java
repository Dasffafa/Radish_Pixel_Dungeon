package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfCompression;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfIntuition;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.watabou.utils.Bundle;
import com.watabou.utils.Reflection;
import java.util.HashSet;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class IntuitionChoices implements Scenario {
	public String describe() { return "直觉符石的戒指候选与窄屏按键范围"; }

	@Override
	public void run(H h) {
		Arena.start(h);
		h.world("普通新局", () -> Dungeon.challenges &= ~Challenges.TEST_MODE);
		check(h, new RingOfHaste(), 15, false, "rings");
		h.saveAndReload();
		h.world("再读新局", () -> {
			h.check(!Ring.getUnknown().contains(RingOfCompression.class), "读档不会重新加入挤压");
			Bundle current = new Bundle(), legacy = new Bundle();
			Ring.save(current);
			Ring.save(legacy);
			legacy.remove(Ring.NO_COMPRESSION);
			Ring.restore(legacy);
			h.check(Ring.getUnknown().contains(RingOfCompression.class), "未标注来源的旧档能猜挤压");
			Ring.restore(current);
			h.check(!Ring.getUnknown().contains(RingOfCompression.class), "切回新局不继承旧局候选");
			Dungeon.challenges |= Challenges.TEST_MODE;
		});
		check(h, new RingOfCompression(), 16, true, "test");
		h.world("只剩一种", () -> {
			for (Class<? extends Ring> type : Ring.getUnknown()) {
				if (type != RingOfCompression.class) Reflection.newInstance(type).setKnown();
			}
		});
		check(h, new RingOfCompression(), 1, true, "last");
		check(h, h.get(() -> Reflection.newInstance(Potion.getUnknown().iterator().next())), h.get(() -> Potion.getUnknown().size()), false, "potion");
		check(h, h.get(() -> Reflection.newInstance(Scroll.getUnknown().iterator().next())), h.get(() -> Scroll.getUnknown().size()), false, "scroll");
	}

	private void check(H h, Item target, int count, boolean compression, String label) {
		h.world("用直觉符石查看" + label,
				() -> GameScene.show(new StoneOfIntuition().new WndGuess(target)));
		h.frames(3);
		StoneOfIntuition.WndGuess window = h.findWindow(StoneOfIntuition.WndGuess.class);
		h.checkFatal(window != null, label + " 已打开");
		h.world("逐个选择", () -> {
			int width = Reflect.get(window, "width");
			int height = Reflect.get(window, "height");
			HashSet<Class<?>> types = new HashSet<>();
			boolean fits = true;
			RedButton confirm = null;
			float bottom = 0;
			for (Object child : Reflect.<List<?>>get(window, "members")) {
				if (child instanceof RedButton) confirm = (RedButton) child;
				if (!(child instanceof IconButton)) continue;
				IconButton button = (IconButton) child;
				fits &= button.left() >= 0 && button.right() <= width && button.top() >= 0;
				bottom = Math.max(bottom, button.bottom());
				Reflect.call(button, "onClick", new Class<?>[0]);
				types.add(Reflect.getStatic(StoneOfIntuition.class, "curGuess"));
			}
			h.check(types.size() == count && types.contains(target.getClass())
					&& types.contains(RingOfCompression.class) == compression, label + " 候选种类 " + types.size());
			h.check(fits && confirm != null && confirm.top() >= bottom && confirm.bottom() <= height,
					label + " 候选均在窗口内，未遮挡确认按钮");
			h.check(!(target instanceof Ring) || !((Ring) target).isKnown(),
					"切换选项不自动鉴定");
		});
		h.screenshot(label);
		h.closeWindows();
	}
}
