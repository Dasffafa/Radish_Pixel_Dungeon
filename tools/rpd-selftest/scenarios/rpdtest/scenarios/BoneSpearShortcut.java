package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BoneSpear;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.utils.Signal;
import java.util.ArrayList;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class BoneSpearShortcut implements Scenario {

	public String describe() { return "骨矛直接绑定骨矛动作，装备、充能和瞄准条件"; }

	private void press() {
		QuickSlotButton[] buttons = Reflect.getStatic(QuickSlotButton.class, "instance");
		Reflect.call(Reflect.get(buttons[2], "slot"), "onClick", new Class<?>[0]);
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.MOONLIGHT);
		BoneSpear spear = h.give(new BoneSpear());
		h.world("背包直接放快捷栏", () -> {
			Dungeon.hero.STR = 24;
			spear.identify();
			h.check(BoneSpear.AC_SPEAR.equals(spear.defaultAction()), "背包内可选，默认动作是骨矛");
			h.check(spear.actions(Dungeon.hero).contains(BoneSpear.AC_EQUIP), "背包仍可装备");
			QuickSlotButton.set(2, spear);
		});
		h.frames(3);
		h.check(h.findWindow(WndOptions.class) == null && h.get(() -> Dungeon.quickslot.getItem(2) == spear),
				"绑定时不用在装备和发射间二次选择");
		h.closeWindows();
		h.world("保留绑定后保存", () -> Dungeon.quickslot.setSlot(2, spear));
		h.saveAndReload();
		BoneSpear loaded = h.get(() -> (BoneSpear) Dungeon.quickslot.getItem(2));
		h.require(loaded != null && loaded != spear, "读档后绑定仍在");
		Rat enemy = Arena.dummy(h, h.heroPos() + 3);
		ArrayList<String> logs = new ArrayList<>();
		Signal.Listener<String> monitor = s -> { logs.add(s); return false; };
		h.world("记录提示", () -> GLog.update.add(monitor));
		try {
			float time = h.now();
			h.world("未装备不能发射", () -> {
				Dungeon.hero.skin = HeroClasses.MOONLIGHT_SKIN_SPHERE;
				Dungeon.hero.sphereAngle(90f);
				QuickSlotButton.target(enemy);
				press();
				h.check(!loaded.isEquipped(Dungeon.hero) && QuickSlotButton.targetingSlot < 0
						&& !loaded.usesTargeting && Dungeon.hero.ready, "没有自动穿戴或瞄准");
				h.check(logs.contains(GLog.WARNING + Messages.get(loaded, "not_equipped")), "提醒先装备骨矛");
			});
			h.waitReady();
			h.check(h.now() == time && Dungeon.hero.sphereAngle() == 90f, "未装备不转身、不耗时");
			h.frames(4);
			h.screenshot("bag");
			h.use(loaded, BoneSpear.AC_EQUIP);
			h.waitReady();
			h.world("圆球侧身时先转向", () -> {
				Dungeon.hero.sphereAngle(90f);
				QuickSlotButton.target(enemy);
				press();
				h.check(Dungeon.hero.sphereAngle() == 0 && !loaded.usesTargeting && QuickSlotButton.targetingSlot < 0
						&& !GameScene.cancelCellSelector(), "转向时不进入瞄准或选格");
				h.check(Dungeon.hero.buff(BoneSpear.Charger.class).charges == 2, "转向不消耗充能");
				GameScene.cancelCellSelector();
				QuickSlotButton.cancel();
			});
			h.waitReady();
			h.world("装备后快捷瞄准", () -> {
				Hero hero = Dungeon.hero;
				h.require(loaded.isEquipped(hero) && hero.buff(BoneSpear.Charger.class) != null, "装备获得充能");
				h.check(Dungeon.quickslot.getItem(2) == loaded, "装备后保留绑定");
				QuickSlotButton.target(enemy);
				press();
				h.check(QuickSlotButton.targetingSlot == 2 && loaded.usesTargeting, "第一次点击瞄准");
			});
			h.frames(3);
			h.screenshot("aim");
			h.world("再次点击确认", this::press);
			h.waitReady();
			h.world("只射一次，充能耗尽时拦截", () -> {
				BoneSpear.Charger charger = Dungeon.hero.buff(BoneSpear.Charger.class);
				h.check(charger.charges == 1 && enemy.HP < enemy.HT, "命中且只用一发");
				charger.charges = 0;
				Dungeon.hero.sphereAngle(90f);
				QuickSlotButton.target(enemy);
				press();
				h.check(Dungeon.hero.sphereAngle() == 90f && charger.charges == 0
						&& QuickSlotButton.targetingSlot < 0 && !loaded.usesTargeting,
						"无充能不残留瞄准");
				h.check(logs.contains(GLog.WARNING + Messages.get(loaded, "no_charge")), "提醒充能不足");
			});
			h.waitReady();
		} finally {
			h.world("停止监听", () -> GLog.update.remove(monitor));
		}
	}
}
