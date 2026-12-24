package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.BlackBelt;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.Shelter;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import java.util.Iterator;
import rpdtest.H;
import rpdtest.Scenario;

public class SecondaryArmorSlots implements Scenario {
	public String describe() { return "次要护甲换装、祛邪与装备栏移除"; }

	public void run(H h) {
		Arena.start(h);
		Hero hero = Dungeon.hero;
		BlackBelt belt = h.give(new BlackBelt());
		Shelter next = h.give(new Shelter());
		h.world("诅咒黑带", () -> {
			belt.cursed = true;
			belt.cursedKnown = false;
		});
		float before = h.get(() -> Statistics.duration + Actor.now());
		h.useAndWait(belt, EquipableItem.AC_EQUIP);
		h.world("换装限制", () -> {
			h.check(Statistics.duration + Actor.now() > before, "穿戴耗时");
			h.check(belt.cursedKnown && belt.isEquipped(hero), "穿戴后发现诅咒");
			h.check(!next.doEquip(hero) && belt.isEquipped(hero) && hero.belongings.backpack.contains(next),
					"被诅咒的次甲不能顶替，原物归位");
			hero.belongings.uncurseEquipped();
			h.check(!belt.cursed, "全身祛邪包含次甲");
		});
		h.useAndWait(next, EquipableItem.AC_EQUIP);
		h.world("成功换装", () -> {
			h.check(next.isEquipped(hero) && hero.belongings.backpack.contains(belt), "旧次甲回到背包");
			h.check(!belt.doUnequip(hero, true, false) && next.isEquipped(hero), "卸下未穿戴的物品无效");
			next.cursed = true;
			hero.subClass = HeroSubClasses.MAGIC_WARRIOR;
		});
		h.useAndWait(next, EquipableItem.AC_UNEQUIP);
		h.world("魔武士例外", () -> {
			h.check(hero.belongings.secondaryArmor == null && hero.belongings.backpack.contains(next), "能卸下诅咒次甲");
			belt.detachAll(hero.belongings.backpack);
			hero.belongings.secondaryArmor = belt;
			Item main = hero.belongings.armor;
			Iterator<Item> items = hero.belongings.iterator();
			while (items.hasNext()) {
				if (items.next() == belt) {
					items.remove();
					break;
				}
			}
			h.check(hero.belongings.secondaryArmor == null && hero.belongings.armor == main
					&& hero.belongings.backpack.contains(next), "移除次甲不会误删背包或主甲");
			Bag outer = new Bag(), inner = new Bag();
			outer.items.add(inner);
			inner.items.add(belt);
			outer.items.add(next);
			items = outer.iterator();
			h.check(items.next() == inner && items.next() == belt, "遍历子包");
			items.remove();
			h.check(inner.items.isEmpty() && items.next() == next, "删去子包末项仍能访问下一项");
			items.remove();
			h.check(outer.items.size() == 1 && !items.hasNext(), "删除背包末项");
		});
	}
}
