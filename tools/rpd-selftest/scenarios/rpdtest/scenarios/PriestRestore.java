package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector.Belief;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector.WndBless;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Projecting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MakeshiftSlingshot;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import rpdtest.H;
import rpdtest.Scenario;

public class PriestRestore implements Scenario {
	public String describe() { return "普通楼层读档后恢复信仰按钮、分支、天赋和多组石子"; }

	public void run(H h) {
		h.newGame(HeroClasses.RECTOR, "RPDTEST");
		ThrowingStone strong = new ThrowingStone();
		h.world("红衣主教的信仰与投石索", () -> {
			Hero hero = Dungeon.hero;
			hero.lvl = 15;
			hero.subClass = HeroSubClasses.REDCARDINAL;
			Talent.initSubclassTalents(hero);
			hero.talents.get(2).put(Talent.ACT_GODPROGRESS, 2);
			hero.buff(Belief.class).credibility = 12.75f;
			strong.level(3);
			strong.enchant(new Projecting());
			strong.quantity(2);
		});
		h.give(new MakeshiftSlingshot());
		h.give(new ThrowingStone());
		h.give(strong);
		h.saveAndReload();
		Hero hero = h.get(() -> Dungeon.hero);
		Belief faith = h.get(() -> hero.buff(Belief.class));
		h.check(h.get(() -> hero.hasSubClass(HeroSubClasses.REDCARDINAL)
				&& hero.pointsInTalent(Talent.ACT_GODPROGRESS) == 2), "保留分支与代行神权");
		h.check(h.get(() -> faith != null && faith.credibility == 12.75f && ActionIndicator.action == faith),
				"保留信仰小数并恢复按钮");
		h.input("读档后从按钮施法", () -> ActionIndicator.action.doAction());
		h.check(h.findWindow(WndBless.class) != null, "可打开技能面板");
		h.frames(4);
		h.screenshot("restored");
		h.closeWindows();
		h.check(h.get(() -> hero.belongings.getAllItems(ThrowingStone.class).size() == 2),
				"两组石子读档后分开");
		h.use(h.get(() -> hero.belongings.getItem(MakeshiftSlingshot.class)), MakeshiftSlingshot.AC_USE);
		h.check(h.findWindow(WndBag.class) != null, "读档后仍可选择要消耗的石子");
		h.closeWindows();
	}
}
