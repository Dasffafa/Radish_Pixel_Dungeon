package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Ultralight;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Heavy;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Belladonna;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.watabou.noosa.Gizmo;
import java.util.*;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class GearPreview implements Scenario {
	public String describe() { return "已鉴定的沉重、超轻预览与升级实况，未鉴定时的隐藏信息"; }

	private void confirm(H h, Item gear, String from, String to, String strFrom, String strTo) {
		ScrollOfUpgrade scroll = new ScrollOfUpgrade();
		h.world("鉴定卷轴", scroll::identify);
		h.give(scroll);
		h.use(scroll, Scroll.AC_READ);
		WndBag bag = h.findWindow(WndBag.class);
		h.require(bag != null, "读卷打开选择");
		h.input("选择装备", () -> {
			WndBag.ItemSelector selector = Reflect.get(bag, "selector");
			h.require(selector.itemSelectable(gear), "装备可选");
			bag.hide();
			selector.onSelect(gear);
		});
		WndUpgrade wnd = h.findWindow(WndUpgrade.class);
		h.require(wnd != null, "打开升级确认");
		h.frames(4);
		h.screenshot(gear.getClass().getSimpleName());
		h.input("读取数值并确认", () -> {
			List<String> values = new ArrayList<>();
			for (Gizmo child : Reflect.<List<Gizmo>>get(wnd, "members")) {
				if (child instanceof RenderedTextBlock) values.add(((RenderedTextBlock)child).text().replace('~', '-'));
			}
			h.check(values.contains(Messages.get(wnd, "curse_stats")) == gear.isIdentified(), "仅已鉴定显示保留诅咒的条件");
			h.check(values.contains(from) && values.contains(to), "伤害或格挡 " + from + " → " + to);
			int n = values.indexOf(Messages.get(wnd, "weight"));
			h.check(n >= 0 && values.get(n + 1).equals(strFrom) && values.get(n + 2).equals(strTo),
					"所需力量 " + strFrom + " → " + strTo);
			Reflect.call(Reflect.get(wnd, "btnUpgrade"), "onClick", new Class<?>[]{});
		});
		h.waitReady();
		h.check(gear.trueLevel() == 1 && Dungeon.hero.belongings.getItem(ScrollOfUpgrade.class) == null,
				"只消耗一张卷轴，永久等级只升一级");
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		Belladonna blade = h.give(new Belladonna());
		LeatherArmor coat = h.give(new LeatherArmor());
		Belladonna hidden = h.give(new Belladonna());
		h.world("沉重武器、超轻护甲与未知诅咒", () -> {
			blade.identify();
			blade.enchant(new Heavy());
			blade.enchantHardened = true;
			coat.identify();
			coat.inscribe(new Ultralight());
			coat.masteryPotionBonus = true;
			coat.glyphHardened = true;
			hidden.enchant(new Heavy());
			hidden.cursed = true;
			hidden.cursedKnown = hidden.levelKnown = false;
		});
		confirm(h, blade, "4-24", "5-28", "15", "15");
		h.check(blade.enchantment instanceof Heavy && blade.displayDamage(true) == 28 && blade.STRReq() == 15, "沉重实际升级与预览一致");
		confirm(h, coat, "0-2", "0-4", "8", "8");
		h.check(coat.glyph instanceof Ultralight && coat.DRMax() == 4 && coat.STRReq() == 8, "超轻实际升级与预览一致");
		confirm(h, hidden, "3-20", "4-24", "14", "13");
	}
}
