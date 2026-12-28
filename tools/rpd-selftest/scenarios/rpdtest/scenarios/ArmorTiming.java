package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PlateArmor;
import rpdtest.H;
import rpdtest.Scenario;

public class ArmorTiming implements Scenario {
	public String describe() { return "超力和达标护甲的穿、脱、换装时间与失败回退"; }

	private void change(H h, EquipableItem armor, String action, int turns, String label) {
		float before = h.now();
		h.useAndWait(armor, action);
		float cost = h.now() - before;
		h.check(cost == turns, label + "消耗 " + cost + " 回合，预期 " + turns);
	}

	public void run(H h) {
		Arena.start(h);
		Hero hero = Dungeon.hero;
		h.world("空出装备栏", () -> {
			hero.belongings.armor = null;
			hero.STR = 10;
		});
		PlateArmor plate = h.give(new PlateArmor());
		ClothArmor cloth = h.give(new ClothArmor());
		change(h, plate, EquipableItem.AC_EQUIP, 1, "超力穿上");
		h.check(h.get(() -> hero.speed() < 1 && hero.belongings.armor == plate), "仍有超力移速惩罚");
		change(h, plate, EquipableItem.AC_UNEQUIP, 1, "超力脱下");
		change(h, cloth, EquipableItem.AC_EQUIP, 1, "达标穿上");
		change(h, plate, EquipableItem.AC_EQUIP, 2, "换上超力护甲");
		h.world("卸不下时不扣回合", () -> {
			float time = hero.cooldown();
			plate.cursed = true;
			h.check(!cloth.doEquip(hero) && hero.belongings.armor == plate && hero.cooldown() == time
					&& hero.belongings.backpack.contains(cloth), "诅咒阻止且物品留在原位");
			plate.cursed = false;
		});
		change(h, cloth, EquipableItem.AC_EQUIP, 2, "换回达标护甲");
	}
}
