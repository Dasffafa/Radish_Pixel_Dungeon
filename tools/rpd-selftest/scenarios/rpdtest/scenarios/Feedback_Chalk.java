package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class Feedback_Chalk implements Scenario {

	public String describe() { return "教授粉笔手动预览、二次确认和快捷栏斜射"; }

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		SpiritBow bow = h.get(() -> Dungeon.hero.belongings.getItem(SpiritBow.class));
		h.world("灵能短弓随英雄成长", () -> {
			Dungeon.hero.lvl = 4;
			h.check("spirit_bow".equals(bow.image()), "升级前保留普通弓身");
			Dungeon.hero.lvl = 5;
			h.check("spirit_bow_awakened".equals(bow.image()), "首次升级换用完整弓身");
			Dungeon.quickslot.setSlot(1, bow);
			QuickSlotButton.refresh();
		});
		h.frames(10);
		h.screenshot("awakened-bow");
		h.setTerrain(Arena.c(11, 11), Terrain.WALL);
		Rat rat = Arena.dummy(h, Arena.c(12, 11));
		h.world("设置教授和粉笔", () -> {
			Dungeon.hero.skin = HeroClasses.HUNTRESS_SKIN_PROFESSOR;
			h.check("boxed_chalk".equals(bow.image()), "教授皮肤仍优先显示粉笔");
			Dungeon.quickslot.setSlot(1, bow);
			QuickSlotButton.refresh();
		});
		h.frames(5);
		int aim = h.get(() -> QuickSlotButton.autoAim(rat, bow));
		h.require(h.get(() -> aim != -1 && aim != rat.pos && aim == QuickSlotButton.autoAim(rat, new ThrowingStone())), "粉笔和普通投掷物找到同一条绕角弹道");
		h.input("快捷栏自动瞄准", () -> {
			QuickSlotButton.target(rat);
			QuickSlotButton[] buttons = Reflect.getStatic(QuickSlotButton.class, "instance");
			Object slot = Reflect.get(buttons[1], "slot");
			Reflect.call(slot, "onClick", new Class<?>[0]);
			Reflect.call(slot, "onClick", new Class<?>[0]);
		});
		h.waitReady();
		h.check(h.get(() -> (int) Reflect.get(bow, "targetPos") == rat.pos), "自动瞄准直接出手并指向目标");
		int empty = Arena.c(10, 14);
		h.input("手动点空格", () -> {
			GameScene.cancel();
			bow.execute(Dungeon.hero, SpiritBow.AC_SHOOT);
			GameScene.handleCell(empty);
		});
		h.frames(4);
		h.check(h.get(() -> Integer.valueOf(empty).equals(Reflect.get(bow, "previewTarget")) && Dungeon.hero.ready), "首次点击保留预览");
		h.input("取消预览", GameScene::cancel);
		h.check(h.get(() -> Reflect.get(bow, "previewTarget") == null
				&& (int) Reflect.get(bow, "targetPos") == rat.pos), "取消后不发射也不保留目标");
		h.input("重新预览", () -> {
			bow.execute(Dungeon.hero, SpiritBow.AC_SHOOT);
			GameScene.handleCell(empty);
		});
		h.input("再次点击同一格", () -> GameScene.handleCell(empty));
		h.waitReady();
		h.check(h.get(() -> (int) Reflect.get(bow, "targetPos") == empty && Reflect.get(bow, "previewTarget") == null), "确认发射并清除预览");
	}
}
