package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Chilling;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.ItemSlot;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import java.util.ArrayList;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class QuickslotFrames implements Scenario {

	public String describe() { return "快捷栏方格、触摸边界、换页和双排附魔光效"; }

	private void checkLayout(H h, Toolbar toolbar, String label) {
		ArrayList<Component> row = new ArrayList<>();
		for (String key : new String[]{"btnWait", "btnSearch", "btnInventory", "btnSwap"}) {
			Component button = Reflect.get(toolbar, key);
			if (button.visible) row.add(button);
		}
		Component[] quick = Reflect.get(toolbar, "btnQuick");
		int count = 0;
		boolean fit = true, shine = true;
		for (int i = 0; i < quick.length; i++) {
			Component button = quick[i];
			if (!button.visible) continue;
			count++;
			row.add(button);
			QuickSlotButton control = Reflect.get(button, "slot");
			ItemSlot slot = Reflect.get(control, "slot");
			ItemSprite sprite = Reflect.get(slot, "sprite");
			Image frame = Reflect.get(button, "base");
			Image halo = Reflect.get(slot, "halo");
			fit &= button.width() == button.height() && button.width() >= 16
					&& button.left() == slot.left() && button.top() == slot.top()
					&& slot.width() == button.width() && slot.height() == button.height()
					&& Math.abs(frame.width() - button.width()) < 0.01f && Math.abs(frame.height() - button.height()) < 0.01f;
			if (i >= 6) fit &= quick[i-6].left() == button.left() && quick[i-6].top() == button.bottom();
			shine &= halo.visible && Reflect.get(sprite, "glowing") != null
					&& halo.x >= slot.left() - 0.01f && halo.y >= slot.top() - 0.01f
					&& halo.x + halo.width() <= slot.right() + 0.01f && halo.y + halo.height() <= slot.bottom() + 0.01f;
		}
		for (Component a : row) {
			fit &= a.left() >= 0 && a.right() <= toolbar.width() && a.bottom() <= toolbar.bottom();
			for (Component b : row) {
				if (a == b) continue;
				fit &= a.left() >= b.right() || a.right() <= b.left() || a.top() >= b.bottom() || a.bottom() <= b.top();
			}
		}
		Component log = Reflect.get(Game.scene(), "log");
		if (SPDSettings.interfaceSize() == 0) {
			h.check(log.top() + 2 == toolbar.visibleTop() && row.stream().allMatch(b -> log.top() < b.top()),
					label + " 日志在最高一排上方");
		}
		int columns = toolbar.width() > 170 ? 6 : toolbar.width() > 152 ? 5 : 4;
		if (columns < 6 && SPDSettings.quickSwapper()) columns = 3;
		int rows = SPDSettings.moreQuickslots() ? 2 : 1;
		h.check(fit && count == columns * rows, label + " " + count + " 格不重叠不越界");
		h.check(shine, label + " 附魔边框和物品发光同时保留");
	}

	public void run(H h) {
		Arena.start(h);
		Toolbar toolbar = h.get(() -> Reflect.getStatic(Toolbar.class, "instance"));
		h.world("填满两排快捷栏", () -> {
			for (int i = 0; i < 12; i++) {
				SpiritBow bow = new SpiritBow();
				if (i % 3 == 0) bow.enchant(new Blazing());
				else if (i % 3 == 1) bow.enchant(new Chilling());
				else bow.enchant(new Shocking());
				Dungeon.quickslot.setSlot(i, bow);
			}
			QuickSlotButton.refresh();
			h.note("界面宽度 " + toolbar.width());
		});
		for (Toolbar.Mode mode : Toolbar.Mode.values()) {
			h.world("移动、翻转和切换快捷栏", () -> {
				SPDSettings.toolbarMode(mode.name());
				for (int mask = 0; mask < 16; mask++) {
					SPDSettings.flipToolbar((mask & 1) != 0);
					SPDSettings.quickSwapper((mask & 2) != 0);
					SPDSettings.moreQuickslots((mask & 4) != 0);
					Toolbar.swappedQuickslots = (mask & 8) != 0;
					Toolbar.updateLayout();
					checkLayout(h, toolbar, mode + " " + mask);
				}
			});
			h.frames(6);
			h.screenshot("quick-" + mode);
		}
		h.world("清除前一个物品的边框", () -> {
			SPDSettings.toolbarMode(Toolbar.Mode.SPLIT.name());
			SPDSettings.quickSwapper(false);
			SPDSettings.moreQuickslots(false);
			SPDSettings.flipToolbar(false);
			Toolbar.swappedQuickslots = false;
			Toolbar.updateLayout();
			Dungeon.quickslot.clearSlot(0);
			Dungeon.quickslot.setSlot(1, new SpiritBow());
			QuickSlotButton.refresh();
			QuickSlotButton[] buttons = Reflect.getStatic(QuickSlotButton.class, "instance");
			for (int i = 0; i < 2; i++) {
				ItemSlot slot = Reflect.get(buttons[i], "slot");
				h.check(!Reflect.<Image>get(slot, "halo").visible, "空栏和普通武器没有残留边框 " + i);
			}
		});
		h.frames(8);
		h.screenshot("quick-single");
	}
}
