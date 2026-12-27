package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.*;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfForesight;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUpgrade;
import rpdtest.H;
import rpdtest.Scenario;
import rpdtest.Reflect;

public class ScrollCharge implements Scenario {
	private WandOfFrost wand;

	public String describe() { return "充能强化只在读完卷轴时按类型加成一次"; }

	public void run(H h) {
		Arena.start(h, HeroClasses.MAGE);
		wand = h.give(new WandOfFrost());
		h.world("留足充能空间", () -> wand.level(4));
		for (int rank : new int[]{1, 2}) {
			h.world("设置充能强化", () -> Dungeon.hero.talents.get(1).put(Talent.ENERGIZING_UPGRADE, rank));
			float normal = rank == 1 ? 0.67f : 1f;
			check(h, new ScrollOfMagicMapping(), normal, false);
			check(h, new ScrollOfForesight(), normal * 2, false);
			check(h, new ScrollOfUpgrade(), normal * 2, false);
			check(h, new ScrollOfTransmutation(), normal * 2, false);
		}
		check(h, new ScrollOfMagicMapping(), 0, true);
	}

	private void check(H h, Scroll scroll, float expected, boolean anonymous) {
		String tag = scroll.getClass().getSimpleName() + (anonymous ? " 匿名" : "");
		boolean upgrade = scroll instanceof ScrollOfUpgrade;
		Shortsword target = scroll instanceof InventoryScroll ? h.give(new Shortsword()) : null;
		h.world("已鉴定卷轴和目标", () -> {
			if (target != null) target.identify();
			scroll.identify();
			if (anonymous) scroll.anonymize();
			wand.curCharges = 0;
			wand.partialCharge = 0;
		});
		h.give(scroll);

		if (target == null) {
			h.input("直接阅读 " + tag, () -> {
				scroll.execute(Dungeon.hero, Scroll.AC_READ);
				charge(h, tag, expected);
			});
		} else {
			h.use(scroll, Scroll.AC_READ);
			h.closeWindows();
			h.waitReady();
			charge(h, tag + " 取消", 0);
			h.use(scroll, Scroll.AC_READ);
			WndBag bag = h.findWindow(WndBag.class);
			h.require(bag != null, "读卷进入物品选择");
			h.input("选择短剑", () -> {
				WndBag.ItemSelector selector = Reflect.get(bag, "selector");
				h.require(selector.itemSelectable(target), "可选短剑");
				bag.hide();
				selector.onSelect(target);
				charge(h, tag, upgrade ? 0 : expected);
			});
			if (upgrade) {
				WndUpgrade wnd = h.findWindow(WndUpgrade.class);
				h.require(wnd != null, "打开升级确认");
				h.input("确认升级", () -> {
					Reflect.call(Reflect.get(wnd, "btnUpgrade"), "onClick", new Class<?>[]{});
					charge(h, tag, expected);
					h.check(target.level() == 1, "卷轴只升级一次");
				});
			}
		}
		h.waitReady();
	}

	private void charge(H h, String tag, float expected) {
		// 点击当帧检查，避免把换回合后法杖的自然充能算进来。
		float actual = wand.curCharges + wand.partialCharge;
		h.check(Math.abs(expected - actual) < 0.001f, tag + " 预期 " + expected + " 实际 " + actual);
	}
}
