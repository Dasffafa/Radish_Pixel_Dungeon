package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.CatalystBracer;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.MagicPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration.DivineInspirationTracker;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import rpdtest.H;
import rpdtest.Scenario;

public class CatalystSpecialDrinks implements Scenario {

	public String describe() { return "催化手环对先选天赋的合剂和职业专属魔力药水只结算成功的饮用"; }

	private static float energy(H h) {
		return h.get(() -> Dungeon.energy + Dungeon.hero.alchemyEnergy);
	}

	private static void checkGain(H h, float before, float expected, String note) {
		float actual = energy(h) - before;
		h.check(Math.abs(actual - expected) < 0.0001f, note + "，实得 " + actual + "，预期 " + expected);
	}

	private static void startChoice(H h, PotionOfDivineInspiration potion) {
		h.use(potion, Potion.AC_DRINK);
		h.frames(5);
		h.require(h.findWindow(WndOptions.class) != null, "进入天赋选择");
	}

	public void run(H h) {
		Arena.start(h);
		CatalystBracer bracer = h.give(new CatalystBracer());
		PotionOfDivineInspiration first = new PotionOfDivineInspiration();
		h.world("准备手环和未鉴定合剂", () -> {
			Dungeon.hero.STR = 15;
			bracer.level(1);
			h.require(!first.isKnown() && first.collect(), "加入未鉴定合剂");
		});
		h.use(bracer, CatalystBracer.AC_EQUIP);
		h.waitReady();
		h.require(h.get(() -> bracer.isEquipped(Dungeon.hero)), "装备手环");

		float before = energy(h);
		startChoice(h, first);
		checkGain(h, before, 0, "未鉴定合剂在选择前不回能");
		h.chooseOption(0);
		h.waitReady();
		h.check(h.get(() -> !Dungeon.hero.belongings.contains(first)
				&& Dungeon.hero.buff(DivineInspirationTracker.class).isBoosted(1)), "消耗合剂并强化第一层");
		checkGain(h, before, 1.2f, "首次选择只结算一次");

		PotionOfDivineInspiration known = h.give(new PotionOfDivineInspiration());
		before = energy(h);
		startChoice(h, known);
		h.closeWindows();
		h.waitReady();
		h.check(h.get(() -> Dungeon.hero.belongings.contains(known)), "已鉴定合剂取消后仍在背包");
		checkGain(h, before, 0, "取消不回能");
		startChoice(h, known);
		h.chooseOption(1);
		h.waitReady();
		h.check(h.get(() -> !Dungeon.hero.belongings.contains(known)
				&& Dungeon.hero.buff(DivineInspirationTracker.class).isBoosted(2)), "重选成功并消耗合剂");
		checkGain(h, before, 1.2f, "已鉴定合剂确认后只结算一次");

		h.world("力量不足", () -> Dungeon.hero.STR = 8);
		before = energy(h);
		startChoice(h, h.give(new PotionOfDivineInspiration()));
		h.chooseOption(3);
		h.waitReady();
		checkGain(h, before, 0, "力量不足的合剂不回能");

		h.world("满足力量", () -> Dungeon.hero.STR = 15);
		MagicPotion mana = h.give(new MagicPotion(2));
		h.use(mana, MagicPotion.AC_DRINK);
		h.waitReady();
		h.check(h.get(() -> Dungeon.hero.belongings.contains(mana)), "其他职业未消耗魔力药水");
		checkGain(h, before, 0, "其他职业未喝下不回能");
		h.world("切换骰子法师", () -> Dungeon.hero.subClass = HeroSubClasses.DICE_MAGE);
		h.useAndWait(mana, MagicPotion.AC_DRINK);
		h.check(h.get(() -> !Dungeon.hero.belongings.contains(mana)), "骰子法师成功饮用");
		checkGain(h, before, 1.2f, "魔力药水只结算一次");
	}
}
