package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.MetalPart;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MultiTool;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class QuickDisarm implements Scenario {
	public String describe() { return "工程师开局快捷拆解，重新设置、卸下、读档和取消"; }

	private QuickSlotButton button() {
		QuickSlotButton[] buttons = Reflect.getStatic(QuickSlotButton.class, "instance");
		return buttons[0];
	}

	private void press(H h) {
		h.input("点击军刀快捷格", () -> Reflect.call(Reflect.get(button(), "slot"), "onClick", new Class<?>[0]));
		h.frames(4);
	}

	private void bind(H h, MultiTool tool) {
		h.input("打开快捷栏选择", () -> Reflect.call(button(), "onLongClick", new Class<?>[0]));
		h.frames(4);
		WndBag bag = h.findWindow(WndBag.class);
		h.require(bag != null, "快捷栏打开道具列表");
		h.input("重新放入多用军刀", () -> {
			WndBag.ItemSelector picker = Reflect.get(bag, "selector");
			boolean selectable = picker.itemSelectable(tool);
			h.check(selectable, "允许手动选择军刀");
			bag.hide();
			if (selectable) picker.onSelect(tool);
		});
		h.frames(5);
	}

	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		MultiTool tool = h.get(() -> Dungeon.hero.belongings.getItem(MultiTool.class));
		h.require(h.get(() -> tool != null && Dungeon.quickslot.getItem(0) == tool), "开局军刀进第一格");
		h.check(h.get(() -> MultiTool.AC_DISARM.equals(tool.defaultAction())), "多用军刀默认动作是拆解");
		float start = h.now();
		press(h);
		h.check(h.get(() -> !GameScene.defaultCellSelection() && QuickSlotButton.targetingSlot == -1),
				"初始快捷格弹出选格，不自动指向敌人");
		h.screenshot("start");
		h.input("取消", GameScene::cancelCellSelector);
		h.check(h.now() == start, "取消不耗时");
		h.world("清空快捷格", () -> {
			Dungeon.quickslot.clearSlot(0);
			QuickSlotButton.refresh();
		});
		bind(h, tool);
		h.check(h.get(() -> Dungeon.quickslot.getItem(0) == tool), "手动设置后军刀回到首格");
		if (!h.get(() -> Dungeon.quickslot.contains(tool))) return;
		h.saveAndReload();
		int target = h.heroPos() - 1;
		h.world("左边设置失效陷阱", () -> {
			Level.set(target, Terrain.INACTIVE_TRAP);
			Dungeon.level.setTrap(new AlarmTrap().reveal(), target).active = false;
		});
		start = h.now();
		press(h);
		h.require(h.get(() -> !GameScene.defaultCellSelection()), "读档后直接选格");
		h.selectCell(target);
		h.check(h.now() == start + 3 && h.get(() -> Dungeon.level.traps.get(target) == null
				&& Dungeon.hero.belongings.getItem(MetalPart.class).quantity() == 1), "只拆选中的目标，三回合一个零件");
		MultiTool loaded = h.get(() -> Dungeon.hero.belongings.getItem(MultiTool.class));
		h.useAndWait(loaded, EquipableItem.AC_UNEQUIP);
		bind(h, loaded);
		h.require(h.findWindow(WndOptions.class) != null, "背包内可选择装备或拆解");
		h.screenshot("actions");
		h.chooseOption(1);
		h.check(h.get(() -> MultiTool.AC_DISARM.equals(Dungeon.quickslot.getAction(0))), "背包军刀可以单独绑定拆解");
		h.saveAndReload();
		press(h);
		h.check(h.get(() -> !GameScene.defaultCellSelection() && Dungeon.hero.belongings.weapon == null),
				"读档后从背包拆解不会替换武器");
		h.input("取消背包拆解", GameScene::cancelCellSelector);
		MultiTool stored = h.get(() -> Dungeon.hero.belongings.getItem(MultiTool.class));
		bind(h, stored);
		h.chooseOption(0);
		h.check(h.get(() -> EquipableItem.AC_EQUIP.equals(Dungeon.quickslot.getAction(0))), "也可单独绑定装备");
		press(h);
		h.waitReady();
		h.require(h.get(() -> Dungeon.hero.belongings.weapon == stored
				&& Dungeon.quickslot.getItem(0) == stored), "装备后仍绑定同一把军刀");
		float afterEquip = h.now();
		press(h);
		h.waitReady();
		h.check(h.now() == afterEquip && h.get(() -> Dungeon.hero.belongings.weapon == stored
				&& !Dungeon.hero.belongings.backpack.contains(stored)), "重复按装备不会耗时，也不会把主手放回背包");
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.belongings.getAllItems(MultiTool.class).size() == 1
				&& Dungeon.quickslot.getItem(0) == Dungeon.hero.belongings.weapon), "读档仍只有一把军刀");
	}
}
