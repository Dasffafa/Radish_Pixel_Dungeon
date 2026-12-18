package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.RiverCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Morello;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import rpdtest.H;
import rpdtest.Scenario;

public class MorelloCharges implements Scenario {
	public String describe() { return "携带塑形玻璃时装备未鉴定秘典，检查已有、新拾取和读档法杖的充能上限"; }

	private void check(H h, Wand wand, int bonus, String label) {
		int cap = wand.initialCharges() + bonus;
		int before = wand.maxCharges;
		String status = wand.status();
		h.check(before == cap && wand.maxCharges == cap && (wand.curCharges + "/" + cap).equals(status),
				label + "，查看前上限 " + before + "，期望上限 " + cap + "，实际显示 " + status);
	}

	public void run(H h) {
		Arena.start(h);
		h.give(new RiverCrystal());
		WandOfMagicMissile first = h.give(new WandOfMagicMissile());
		Morello book = h.give(new Morello());
		h.world("未鉴定的秘典", () -> {
			first.identify();
			book.level(4);
			book.levelKnown = false;
			book.cursed = false;
			check(h, first, 0, "未装备");
		});
		h.useAndWait(book, EquipableItem.AC_EQUIP);
		h.world("首次检查", () -> {
			h.require(book.isEquipped(Dungeon.hero) && !book.levelKnown, "确实装备且未鉴定");
			check(h, first, 5, "装备后立即查看");
		});
		WandOfFrost second = h.give(new WandOfFrost());
		h.world("装备后拾取", () -> {
			second.identify();
			check(h, second, 5, "新拾取");
			first.curCharges = first.initialCharges() + 5;
			second.curCharges = second.initialCharges() + 6;
		});
		h.saveAndReload();
		Morello equipped = h.get(() -> (Morello) Dungeon.hero.belongings.weapon);
		h.world("重进背包", () -> {
			Wand wand = Dungeon.hero.belongings.getItem(WandOfMagicMissile.class);
			check(h, wand, 5, "读档后原法杖");
			check(h, Dungeon.hero.belongings.getItem(WandOfFrost.class), 5, "读档后新法杖");
			h.check(wand.curCharges == wand.initialCharges() + 5, "读档保留已充入的额外次数");
			h.check(Dungeon.hero.belongings.getItem(WandOfFrost.class).curCharges == 8, "保留独立于秘典的额外一点过量充能");
			h.check(!equipped.levelKnown && Dungeon.hero.buff(Morello.MorelloCabala.class).desc().contains("+5"),
					"读档后保留加成，不鉴定秘典");
			GameScene.show(new WndBag(Dungeon.hero.belongings.backpack));
		});
		h.frames(35);
		h.screenshot("charges");
		h.closeWindows();
		h.useAndWait(equipped, EquipableItem.AC_UNEQUIP);
		h.world("卸下秘典", () -> {
			Wand wand = Dungeon.hero.belongings.getItem(WandOfMagicMissile.class);
			check(h, wand, 0, "卸下后恢复");
			h.check(wand.curCharges == wand.initialCharges(), "卸下后移除超出上限的充能");
		});
	}
}
