package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.SecondaryArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.BlackBelt;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.Greaves;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfKing;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Bundle;
import com.watabou.utils.Reflection;
import rpdtest.H;
import rpdtest.Scenario;

public class SecondaryArmorKing implements Scenario {
	public String describe() { return "次要护甲图鉴与国王之戒临时加成"; }

	public void run(H h) {
		Arena.start(h);
		h.world("核对装备分栏和勋章", () -> {
			h.check(Catalog.equipmentCatalogs.indexOf(Catalog.SECONDARY_ARMOR) == Catalog.equipmentCatalogs.indexOf(Catalog.ARMOR) + 1
					&& !Catalog.SECONDARY_ARMOR.title().equals(Messages.NO_TEXT_FOUND), "次要护甲有独立标题并紧随护甲");
			h.check(Catalog.ARMOR.items().stream().noneMatch(SecondaryArmor.class::isAssignableFrom)
					&& Catalog.SECONDARY_ARMOR.totalItems() == 12
					&& Catalog.SECONDARY_ARMOR.items().stream().allMatch(SecondaryArmor.class::isAssignableFrom), "十二件次要护甲各收录一次");
			for (Class<?> type : Catalog.SECONDARY_ARMOR.items()) {
				SecondaryArmor armor = (SecondaryArmor) Reflection.newInstance(type);
				int low = new int[]{0, 0, 0, 1, 1}[armor.tier - 1];
				int high = new int[]{1, 1, 1, 1, 2}[armor.tier - 1];
				for (int n : new int[]{0, 1, 3, 8, 10}) {
					armor.level(n);
					h.check(armor.DRMin() == armor.blockMin + n * low && armor.DRMax() == armor.blockMax + n * high,
							type.getSimpleName() + " +" + n + " 按阶级提升格挡");
				}
			}
			for (Catalog cat : Catalog.equipmentCatalogs) {
				if (cat != Catalog.SECONDARY_ARMOR) Catalog.setSeen(cat.items().iterator().next());
			}
			h.check(Catalog.SECONDARY_ARMOR.totalSeen() == 0 && Badges.isUnlocked(Badges.Badge.CATALOG_ONE_EQUIPMENT),
					"百武精通不会额外要求次要护甲");
			Bundle old = new Bundle();
			old.put("catalog_classes", new Class<?>[]{Greaves.class});
			old.put("catalog_seen", new boolean[]{true});
			old.put("catalog_uses", new int[]{3});
			Catalog.restore(old);
			h.check(Catalog.SECONDARY_ARMOR.totalSeen() == 1 && Catalog.isSeen(Greaves.class) && Catalog.useCount(Greaves.class) == 3,
					"分栏前的图鉴记录和强化次数随物品恢复");
		});
		BlackBelt belt = h.give(new BlackBelt());
		h.world("穿戴黑带与国王之戒", () -> {
			Hero hero = Dungeon.hero;
			belt.level(2);
			hero.belongings.ring = new RingOfKing();
			hero.belongings.ring.activate(hero);
			h.check(belt.buffedLvl() == 2 && belt.STRReq() == 9, "背包中黑带 +2 只受永久强化影响");
		});
		h.useAndWait(belt, EquipableItem.AC_EQUIP);
		h.world("检查黑带", () -> {
			h.check(Catalog.isSeen(BlackBelt.class) && Catalog.SECONDARY_ARMOR.totalSeen() == 2, "装备后点亮黑带");
			h.check(belt.STRReq() == 10 && belt.DRMin() == 0 && belt.DRMax() == 4, "额外一级加重并提高格挡，但不跨过永久 +3 的减重门槛");
			h.check(belt.buffedVisiblyUpgraded() == 3 && belt.effectArgs()[0].equals(5), "显示与效果均按三级计算");
		});
		h.saveAndReload();
		h.world("读档后卸下黑带", () -> {
			Hero hero = Dungeon.hero;
			SecondaryArmor loaded = hero.belongings.secondaryArmor();
			h.check(loaded.level() == 2 && loaded.buffedLvl() == 3, "读档不固化或叠加临时等级");
			h.check(loaded.STRReq() == 10, "读档仍保留国王之戒的额外负担");
			loaded.doUnequip(hero, true, false);
			h.check(loaded.buffedLvl() == 2 && loaded.DRMin() == 0 && loaded.DRMax() == 3 && loaded.STRReq() == 9,
					"卸下恢复原数值");
		});
	}
}
