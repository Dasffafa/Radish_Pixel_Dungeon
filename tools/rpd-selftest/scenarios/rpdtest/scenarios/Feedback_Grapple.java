package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GrapplingHook;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import rpdtest.Reflect;

import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_Grapple implements Scenario {

	@Override
	public String describe() {
		return "勾爪需装备才能拉取，不能穿过角色，读档后保留快捷动作";
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		GrapplingHook hook = h.give(new GrapplingHook());
		h.check(h.get(() -> GrapplingHook.AC_GRAPPLE.equals(hook.defaultAction())), "背包和快捷栏识别勾爪为可用动作");
		int[] req = {15,14,14,13,13,13,12,12,12,12,11};
		for (int lvl = 0; lvl < req.length; lvl++) {
			h.check(hook.STRReq(lvl) == req[lvl], "勾爪 +" + lvl + " 需要 " + req[lvl] + " 力");
		}
		h.world("背包中选择勾爪", () -> {
			hook.identify().upgrade(3);
			QuickSlotButton.set(1, hook);
		});
		h.frames(5);
		WndOptions actions = h.findWindow(WndOptions.class);
		h.require(actions != null, "装备和勾爪两种动作可选");
		h.world("绑定勾爪动作", () -> {
			actions.hide();
			Reflect.call(actions, "onSelect", new Class<?>[]{int.class}, 1);
		});
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.quickslot.getItem(1) instanceof GrapplingHook
				&& GrapplingHook.AC_GRAPPLE.equals(Dungeon.quickslot.getAction(1))), "读档保留勾爪动作");
		GrapplingHook restored = (GrapplingHook) h.get(() -> Dungeon.quickslot.getItem(1));
		float unequipped = h.now();
		press(h);
		h.check(!h.get(GameScene::cancelCellSelector) && unequipped == h.now(), "未装备时快捷栏不能选格，也不耗时");
		h.use(restored, GrapplingHook.AC_GRAPPLE);
		h.check(!h.get(GameScene::cancelCellSelector) && unequipped == h.now(), "背包里的勾爪也不能直接拉取");
		h.useAndWait(restored, EquipableItem.AC_EQUIP);
		h.require(h.get(() -> restored.isEquipped(Dungeon.hero)), "装备读档后的勾爪");
		Rat enemy = Arena.dummy(h, Arena.c(12, 10));
		Rat ally = Arena.dummy(h, Arena.c(12, 12));
		h.world("沿直线与斜线设置角色", () -> ally.alignment = Char.Alignment.ALLY);
		float before = h.get(Actor::now);
		for (int cell : new int[]{enemy.pos, Arena.c(14, 10), Arena.c(14, 14)}) {
			press(h);
			h.world("选择有阻挡的格子", () -> GameScene.handleCell(cell));
			h.waitReady();
			if (!h.check(h.heroPos() == Arena.c(10, 10) && h.now() == before, "落点或中途有角色时不位移也不耗时 " + cell)) return;
		}
		press(h);
		h.selectCell(Arena.c(10, 6));
		h.waitReady();
		h.check(h.heroPos() == Arena.c(10, 6), "拉到可抓握的空地");
		h.check(Math.abs(h.get(Actor::now) - before - 4f) < 0.01f, "三级勾爪移动四格耗时四回合");
	}

	private void press(H h) {
		h.world("点击第二个快捷按钮", () -> {
			QuickSlotButton[] buttons = Reflect.getStatic(QuickSlotButton.class, "instance");
			Reflect.call(Reflect.get(buttons[1], "slot"), "onClick", new Class<?>[0]);
		});
	}
}
