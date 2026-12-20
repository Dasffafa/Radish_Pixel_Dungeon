package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CompositeCrossbow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Tonfa;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Chilling;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.InventorySlot;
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

	public String describe() { return "连排快捷格原图、触摸边界、换页和双排附魔光效"; }

	private void checkLayout(H h, Toolbar toolbar, String label) {
		ArrayList<Component> row = new ArrayList<>();
		for (String key : new String[]{"btnWait", "btnSearch", "btnInventory", "btnSwap"}) {
			Component button = Reflect.get(toolbar, key);
			if (button.visible) row.add(button);
		}
		Component[] quick = Reflect.get(toolbar, "btnQuick");
		int count = 0;
		boolean fit = true, shine = true, charges = true;
		boolean ascending = SPDSettings.interfaceSize() > 0 || SPDSettings.flipToolbar();
		int first = 0, last = 5;
		while (first < 5 && !quick[first].visible) first++;
		while (last > 0 && !quick[last].visible) last--;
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
			boolean left = i % 6 == (ascending ? first : last);
			boolean right = i % 6 == (ascending ? last : first);
			int u = Math.round(frame.frame().left * frame.texture.width);
			fit &= u == (left ? 86 : right ? 106 : 88) && frame.scale.x == 1 && frame.scale.y == 1
					&& button.width() == (left ? 20 : right ? 19 : 18) && button.height() == 24
					&& button.bottom() == toolbar.bottom() - (i < 6 ? 0 : 24)
					&& button.left() == slot.left() && button.top() == slot.top()
					&& slot.width() == button.width() && slot.height() == button.height()
					&& Math.abs(frame.width() - button.width()) < 0.01f && Math.abs(frame.height() - button.height()) < 0.01f;
			if (i >= 6) fit &= quick[i-6].left() == button.left() && quick[i-6].right() == button.right();
			if (i % 6 > first) fit &= ascending ? quick[i-1].right() == button.left() : quick[i-1].left() == button.right();
			BitmapText amount = Reflect.get(slot, "status");
			charges &= amount.width() > 0 && amount.x >= button.left()
					&& amount.x + amount.width() <= button.right() + 0.01f;
			shine &= halo.visible && Reflect.get(sprite, "glowing") != null
					&& Math.round(halo.width()) == 17 && Math.round(halo.height()) == 20
					&& Math.abs(halo.x - slot.left() - (left ? 2 : 0)) < 0.01f
					&& Math.abs(halo.y - slot.top() - 2) < 0.01f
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
			Component wait = Reflect.get(toolbar, "btnWait");
			Component search = Reflect.get(toolbar, "btnSearch");
			boolean aligned = bag.height() == 26 && bag.width() >= 19 && bag.width() <= 24
					&& wait.width() == 20 && search.width() == 20 && wait.height() == 26 && search.height() == 26
					&& bag.bottom() == toolbar.bottom() && wait.bottom() == bag.bottom() && search.bottom() == bag.bottom();
			if (SPDSettings.quickSwapper()) {
				Component swap = Reflect.get(toolbar, "btnSwap");
				if (swap.visible) {
					aligned &= swap.height() == 23 && swap.width() >= 19 && swap.bottom() == bag.bottom();
					Image[] icons = Reflect.get(swap, "icons");
					for (Image icon : icons) {
						if (icon != null) aligned &= icon.x >= swap.left() && icon.y >= swap.top()
								&& icon.x + icon.width() <= swap.right() && icon.y + icon.height() <= swap.bottom();
					}
				}
			}
			h.check(aligned, label + " 等待、查看和背包恢复原高，换页图标不越界");
			h.check(toolbar.visibleTop() == row.stream().map(Component::top).min(Float::compare).get()
					&& log.top() + 2 == toolbar.visibleTop() && row.stream().allMatch(b -> log.top() < b.top()),
					label + " 日志在最高一排上方");
		}
		int columns = toolbar.width() > 170 ? 6 : toolbar.width() > 152 ? 5 : 4;
		if (columns < 6 && SPDSettings.quickSwapper()) columns = 3;
		h.check(first == (columns == 3 && Toolbar.swappedQuickslots ? 3 : 0)
				&& last == first + columns - 1, label + " 当前页起止格正确");
		if (SPDSettings.interfaceSize() == 0 && SPDSettings.toolbarMode().equals("CENTER")) {
			float left = row.stream().map(Component::left).min(Float::compare).get();
			float right = row.stream().map(Component::right).max(Float::compare).get();
			h.check(Math.abs(left - (toolbar.width() - right)) <= 1, label + " 左右留白相差不超过一像素");
		}
		int rows = SPDSettings.moreQuickslots() ? 2 : 1;
		h.check(fit && count == columns * rows, label + " " + count + " 格不重叠不越界");
		h.check(charges, label + " 双位数充能不伸到相邻按钮");
		h.check(shine, label + " 边框沿长格内缘贴合，物品本身仍发光");
	}

	private static boolean separate(BitmapText a, BitmapText b) {
		// 按渲染后的像素边界判断，三倍缩放时相接的两条边会有浮点舍入差。
		return PixelScene.align(a.x + a.width()) <= b.x || PixelScene.align(b.x + b.width()) <= a.x
				|| PixelScene.align(a.y + a.height()) <= b.y || PixelScene.align(b.y + b.height()) <= a.y;
	}

	private void checkEquipment(H h) {
		QuickSlotButton[] buttons = Reflect.getStatic(QuickSlotButton.class, "instance");
		ItemSlot slot = Reflect.get(buttons[1], "slot");
		BitmapText level = Reflect.get(slot, "level");
		BitmapText amount = Reflect.get(slot, "special");
		BitmapText charges = Reflect.get(slot, "status");
		Buff.affect(Dungeon.hero, MeleeWeapon.Charger.class);
		Tonfa tonfa = new Tonfa();
		Reflect.set(tonfa, "energy_charge", 100);
		for (MeleeWeapon weapon : new MeleeWeapon[]{new CompositeCrossbow(), tonfa}) {
			Dungeon.hero.belongings.weapon = weapon;
			Dungeon.quickslot.setSlot(1, weapon);
			for (int plus : new int[]{1, 12}) {
				weapon.level(plus);
				weapon.identify();
				QuickSlotButton.refresh();
				h.check(amount.width() > 0 && level.width() > 0 && charges.width() > 0
						&& separate(amount, level) && separate(amount, charges) && amount.y >= slot.top()
						&& amount.x + amount.width() <= slot.right() && amount.y + amount.height() <= slot.bottom(),
						weapon.name() + " +" + plus + " 的弹药、等级与武技充能各自可读");
			}
			weapon.levelKnown = false;
			QuickSlotButton.refresh();
			h.check(level.width() == 0 && amount.y == level.y, "未鉴定武器无强化数字，弹药回到下方");
			slot.enable(false);
			h.check(amount.alpha() == charges.alpha() && amount.alpha() < 1, "禁用时弹药同步变暗");
			slot.enable(true);
			slot.alpha(0.5f);
			h.check(amount.alpha() == 0.5f, "弹药跟随工具栏淡入淡出");
			slot.alpha(1);
		}
		tonfa.identify();
		QuickSlotButton.refresh();
		InventorySlot bag = new InventorySlot(tonfa);
		BitmapText ammo = Reflect.get(bag, "special");
		BitmapText upgrade = Reflect.get(bag, "level");
		BitmapText uses = Reflect.get(bag, "status");
		BitmapText strength = Reflect.get(bag, "extra");
		for (int side : new int[]{16, 18, 20, 24}) {
			for (boolean equipped : new boolean[]{true, false}) {
				Dungeon.hero.belongings.weapon = equipped ? tonfa : null;
				bag.item(tonfa);
				bag.setRect(0, 0, side, side);
				BitmapText top = equipped ? uses : strength;
				h.check(top.visible && top.height() >= 5 && ammo.height() >= 5 && upgrade.height() >= 5
						&& separate(top, ammo) && separate(ammo, upgrade)
						&& ammo.x >= 0 && ammo.x + ammo.width() <= side && upgrade.y + upgrade.height() <= side,
						side + " 像素背包格弹药、等级和" + (equipped ? "武技充能" : "力量") + "清晰分行");
			}
		}
		bag.destroy();
		Dungeon.hero.belongings.weapon = tonfa;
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
				SpiritBow bow = new SpiritBow() {
					@Override
					public String status() { return "28/38"; }
				};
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
		h.world("清除前一个物品的光晕", () -> {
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
			Dungeon.quickslot.setSlot(1, new SpiritBow() {
				@Override
				public String status() { return "9/9"; }
			});
			QuickSlotButton.refresh();
			QuickSlotButton[] buttons = Reflect.getStatic(QuickSlotButton.class, "instance");
			for (int i = 0; i < 2; i++) {
				ItemSlot slot = Reflect.get(buttons[i], "slot");
				h.check(!Reflect.<Image>get(slot, "halo").visible, "空栏和普通武器没有残留光晕 " + i);
				if (i == 1) h.check(Reflect.<BitmapText>get(slot, "status").scale.x == 1, "换成短充能后恢复正常字号");
			}
		});
		h.frames(8);
		h.screenshot("quick-single");
		h.world("复合弩和冲击东方棍", () -> checkEquipment(h));
		h.frames(6);
		h.screenshot("quick-ammo");
	}
}
