package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.SecondaryArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.BlackBelt;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfKing;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import rpdtest.H;
import rpdtest.Scenario;

public class SecondaryArmorKing implements Scenario {
	public String describe() { return "次要护甲图鉴与国王之戒临时加成"; }

	public void run(H h) {
		Arena.start(h);
		BlackBelt belt = h.give(new BlackBelt());
		h.world("穿戴黑带与国王之戒", () -> {
			Hero hero = Dungeon.hero;
			belt.level(2);
			hero.belongings.ring = new RingOfKing();
			hero.belongings.ring.activate(hero);
			h.check(belt.buffedLvl() == 2 && belt.STRReq() == 10, "背包中的黑带不受影响");
			belt.doEquip(hero);
			int count = 0;
			for (Class<?> type : Catalog.ARMOR.items()) {
				if (SecondaryArmor.class.isAssignableFrom(type)) count++;
			}
			h.check(count == 12 && Catalog.isSeen(BlackBelt.class), "十二件进入护甲图鉴，装备后点亮黑带");
			h.check(belt.STRReq() == 11 && belt.growth() == 1, "额外一级提高力量要求并跨过三级格挡阈值");
			h.check(belt.buffedVisiblyUpgraded() == 3 && belt.effectArgs()[0].equals(5), "显示与效果均按三级计算");
		});
		h.saveAndReload();
		h.world("读档后卸下黑带", () -> {
			Hero hero = Dungeon.hero;
			SecondaryArmor loaded = hero.belongings.secondaryArmor();
			h.check(loaded.level() == 2 && loaded.buffedLvl() == 3, "读档不固化或叠加临时等级");
			loaded.doUnequip(hero, true, false);
			h.check(loaded.buffedLvl() == 2 && loaded.growth() == 0 && loaded.STRReq() == 10, "卸下恢复原数值");
		});
	}
}
