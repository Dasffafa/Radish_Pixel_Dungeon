package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PlateArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import rpdtest.H;
import rpdtest.Scenario;

public class KnightTransfer implements Scenario {
	public String describe() { return "战士重塑剑盾骑士后的预览、实战与读档"; }

	private void check(H h) {
		Hero hero = Dungeon.hero;
		h.require(hero.pointsInTalent(Talent.SWORD_SHIELD_KNIGHT) == 1, "战士有一级剑盾骑士");
		h.check(hero.belongings.armor().DRMin() == 5 && hero.belongings.armor().displayBlock(false) == 5,
				"巨剑下限五点计入板甲面板");
		int min = Integer.MAX_VALUE;
		for (int i = 0; i < 256; i++) min = Math.min(min, hero.drRoll());
		h.check(min == 5, "实战护甲下限 " + min);
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.WARRIOR);
		h.world("将战士的三阶职业天赋重塑为剑盾骑士", () -> {
			Hero hero = Dungeon.hero;
			hero.lvl = 18;
			hero.STR = 24;
			hero.belongings.armor = new PlateArmor();
			hero.belongings.armor.identify();
			hero.belongings.weapon = new Greatsword();
			hero.belongings.weapon.identify();
			Talent old = hero.talents.get(2).keySet().iterator().next();
			hero.metamorphedTalents.put(old, Talent.SWORD_SHIELD_KNIGHT);
			hero.talents.clear();
			Talent.initClassTalents(hero);
			hero.upgradeTalent(Talent.SWORD_SHIELD_KNIGHT);
			check(h);
		});
		h.saveAndReload();
		h.world("重载重塑天赋", () -> check(h));
	}
}
