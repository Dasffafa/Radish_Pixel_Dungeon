package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Chilling;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.ItemSlot;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Tag;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.NinePatch;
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
			Component bag = Reflect.get(toolbar, "btnInventory");
			Component indicator = Reflect.get(bag, "ind");
			BitmapText gold = Reflect.get(indicator, "gold");
			BitmapText energy = Reflect.get(indicator, "energy");
			h.check(gold.width() > 0 && energy.width() > 0 && gold.x >= bag.left() && energy.x >= bag.left()
					&& gold.x + gold.width() <= bag.right() + 0.01f
					&& energy.x + energy.width() <= bag.right() + 0.01f, label + " 金币和能量不超出背包");
			float edge = bag.top();
			boolean aligned = bag.height() >= 19 && row.stream().allMatch(button ->
					button.height() == bag.height() && button.width() >= 19
							&& (button.bottom() == edge || button.top() == edge));
			if (SPDSettings.quickSwapper()) {
				Component swap = Reflect.get(toolbar, "btnSwap");
				if (swap.visible) {
					Image[] icons = Reflect.get(swap, "icons");
					for (Image icon : icons) {
						if (icon != null) aligned &= icon.x >= swap.left() && icon.y >= swap.top()
								&& icon.x + icon.width() <= swap.right() && icon.y + icon.height() <= swap.bottom();
					}
				}
			}
			h.check(aligned, label + " 主排与功能键同高，换页图标不越界");
			h.check(toolbar.visibleTop() == row.stream().map(Component::top).min(Float::compare).get()
					&& log.top() + 2 == toolbar.visibleTop() && row.stream().allMatch(b -> log.top() < b.top()),
					label + " 日志在最高一排上方");
		}
		int columns = toolbar.width() > 170 ? 6 : toolbar.width() > 152 ? 5 : 4;
		if (columns < 6 && SPDSettings.quickSwapper()) columns = 3;
		int rows = SPDSettings.moreQuickslots() ? 2 : 1;
		h.check(fit && count == columns * rows, label + " " + count + " 格不重叠不越界");
		h.check(shine, label + " 附魔边框和物品发光同时保留");
	}

	private void checkTagFlip(H h, String field) {
		Tag tag = Reflect.get(Game.scene(), field);
		NinePatch original = Reflect.get(tag, "bg");
		boolean flipped = Reflect.get(tag, "flipped");
		// 直接检查写入时是否和切换目标共用按钮锁，不依赖两个线程恰好撞在同一帧。
		NinePatch probe = new NinePatch(original.texture, 1) {
			@Override
			public void flipHorizontal(boolean value) {
				h.check(Thread.holdsLock(tag), field + " 翻转时保护背景顶点");
				super.flipHorizontal(value);
			}

			@Override
			public void size(float width, float height) {
				h.check(Thread.holdsLock(tag), field + " 重排时保护背景顶点");
				super.size(width, height);
			}
		};
		try {
			Reflect.set(tag, "bg", probe);
			tag.setRect(tag.left(), tag.top(), tag.width(), tag.height());
			tag.flip(!flipped);
			h.check(Reflect.<Boolean>get(probe, "flipHorizontal") != flipped, field + " 按钮背景跟随左右翻转");
		} finally {
			Reflect.set(tag, "bg", original);
			tag.flip(flipped);
			probe.destroy();
		}
	}

	private void checkPrompts(H h, Toolbar toolbar) {
		if (SPDSettings.interfaceSize() != 0) return;
		Component log = Reflect.get(Game.scene(), "log");
		boolean wasFlipped = SPDSettings.flipTags();
		for (String text : new String[]{Messages.get(Item.class, "prompt"), Messages.get(Toolbar.class, "examine_prompt")}) {
			GameScene.selectCell(new CellSelector.Listener() {
				public void onSelect(Integer cell) {}
				public String prompt() { return text; }
			});
			for (int i = 0; i < 4; i++) {
				SPDSettings.flipTags((i & 1) != 0);
				SPDSettings.moreQuickslots((i & 2) != 0);
				Toolbar.updateLayout();
				Component prompt = Reflect.get(Game.scene(), "prompt");
				Component close = Reflect.get(prompt, "close");
				RenderedTextBlock message = Reflect.get(prompt, "text");
				if (Messages.lang() == Languages.CHINESE) {
					h.check(message.nLines <= 2, text + " 竖屏中文提示至多两行");
				}
				h.check(prompt.bottom() <= toolbar.visibleTop() - 2 && log.top() <= prompt.top() - 2,
						text + " 提示避开日志与整排快捷栏 " + i);
				h.check(prompt.left() >= log.left() && prompt.right() <= log.right() + 0.01f
						&& close.right() <= prompt.right() && close.bottom() <= prompt.bottom()
						&& message.left() >= prompt.left() && message.right() <= close.left()
						&& message.top() >= prompt.top() && message.bottom() <= prompt.bottom(),
						text + " 关闭按钮位于屏内，避开侧边操作 " + i);
			}
			GameScene.cancelCellSelector();
			h.check(log.top() == toolbar.visibleTop() - 2, "取消选格后日志复位");
		}
		SPDSettings.flipTags(wasFlipped);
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
			Dungeon.gold = 20000;
			Dungeon.energy = 123456;
			Reflect.<Component>get(Reflect.get(toolbar, "btnInventory"), "ind").update();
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
			checkTagFlip(h, "attack");
			checkTagFlip(h, "loot");
			checkPrompts(h, toolbar);
			SPDSettings.toolbarMode(Toolbar.Mode.SPLIT.name());
			SPDSettings.quickSwapper(false);
			SPDSettings.moreQuickslots(false);
			SPDSettings.flipToolbar(false);
			Toolbar.swappedQuickslots = false;
			Toolbar.updateLayout();
			Dungeon.gold = Dungeon.energy = 7;
			Component indicator = Reflect.get(Reflect.get(toolbar, "btnInventory"), "ind");
			indicator.update();
			h.check(Reflect.<BitmapText>get(indicator, "gold").scale.x == 1
					&& Reflect.<BitmapText>get(indicator, "energy").scale.x == 1, "短数字恢复正常字号");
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
