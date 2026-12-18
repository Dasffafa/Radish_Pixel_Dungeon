package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.PulseWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Morello;
import rpdtest.H;
import rpdtest.Scenario;

public class MorelloStaff implements Scenario {
	public String describe() { return "莫雷洛秘典保留老魔杖的额外一格、高等级上限与工程师独立上限"; }

	private void caps(H h, int bonus, String action) {
		h.world(action, () -> {
			int count = 0;
			for (MagesStaff staff : Dungeon.hero.belongings.getAllItems(MagesStaff.class)) {
				int nativeCap = staff.wand instanceof WandOfMagicMissile ? 4 : 10;
				int before = staff.wand.maxCharges;
				String status = staff.status();
				h.check(before == nativeCap + bonus && staff.wand.maxCharges == before
						&& status.endsWith("/" + before), action + "，基础上限 " + nativeCap
						+ "，查看前 " + before + "，显示 " + status);
				count++;
			}
			h.check(count == 2, "两把魔杖均在");
			PulseWand pulse = Dungeon.hero.belongings.getItem(PulseWand.class);
			pulse.status();
			h.check(pulse.maxCharges == 1, action + "，脉冲法杖的充能上限仍为1");
		});
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.MAGE);
		Morello book = h.give(new Morello());
		MagesStaff extra = h.give(new MagesStaff(new WandOfFrost()));
		h.give(new PulseWand());
		h.world("高等级魔杖", () -> {
			Dungeon.hero.STR = 25;
			book.level(4);
			book.cursed = false;
			extra.level(10);
			extra.updateWand(false);
		});
		caps(h, 0, "装备前");
		h.useAndWait(book, EquipableItem.AC_EQUIP);
		caps(h, 4, "装备后");
		h.world("已镶嵌的魔杖再升级", () -> extra.upgrade());
		caps(h, 4, "升级后");
		h.saveAndReload();
		caps(h, 4, "读档后");
		Morello restored = h.get(() -> Dungeon.hero.belongings.getItem(Morello.class));
		h.useAndWait(restored, EquipableItem.AC_UNEQUIP);
		caps(h, 0, "卸下后");
	}
}
