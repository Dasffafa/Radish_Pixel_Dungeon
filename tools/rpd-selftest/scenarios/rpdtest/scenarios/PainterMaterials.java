package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Blueprint;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.MagicPaper;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfMight;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShielding;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfDivination;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import rpdtest.H;
import rpdtest.Scenario;

public class PainterMaterials implements Scenario {
	public String describe() { return "出神入化解锁顺序、背包容量、原件移走和纸不足时不扣费"; }

	static void fillPack(H h) {
		Bag bag = Dungeon.hero.belongings.backpack;
		int empty = bag.capacity() - bag.items.size();
		for (int i = 0; i < empty; i++) new ClothArmor().collect();
		h.require(bag.items.size() == bag.capacity(), "没有可用空格");
	}

	public void run(H h) {
		PainterDrawing.start(h);
		Hero hero = h.get(() -> Dungeon.hero);
		MagicPaper paper = PainterDrawing.paper(h, 9);
		SmallRation ration = h.give(new SmallRation());
		Item blueprint = h.give(new Blueprint());
		Item scroll = h.give(new ScrollOfDivination());
		Item potion = h.give(new PotionOfShielding());
		Item brew = h.give(new AquaBrew());
		Item elixir = h.give(new ElixirOfMight());
		h.use(paper, MagicPaper.AC_PAINT);
		h.check(h.findWindow(WndBag.class) == null && paper.quantity() == 9, "纸不足不开始绘画");
		PainterDrawing.paper(h, 2);
		WndBag.ItemSelector selector = PainterDrawing.open(h, paper);
		h.check(h.get(() -> selector.itemSelectable(ration) && !selector.itemSelectable(blueprint)
				&& !selector.itemSelectable(scroll) && !selector.itemSelectable(potion)
				&& !selector.itemSelectable(brew) && !selector.itemSelectable(elixir)), "图纸不是卷轴，普通绘画不含进阶类别");
		h.world("出神入化一级", () -> hero.talents.get(2).put(Talent.MASTERSTROKE, 1));
		h.check(h.get(() -> selector.itemSelectable(scroll) && selector.itemSelectable(potion)
				&& !selector.itemSelectable(brew) && !selector.itemSelectable(elixir)), "一级仅增加秘卷与合剂");
		h.world("出神入化二级", () -> hero.talents.get(2).put(Talent.MASTERSTROKE, 2));
		h.check(h.get(() -> selector.itemSelectable(brew) && selector.itemSelectable(elixir)), "二级增加魔药与秘药");
		h.world("原件已移出背包", () -> elixir.detachAll(hero.belongings.backpack));
		PainterDrawing.select(h, selector, elixir);
		h.check(h.get(() -> paper.quantity() == 11 && hero.paintedItems.isEmpty()), "选择回调重新核对原件");
		h.world("填满普通背包", () -> fillPack(h));
		PainterDrawing.draw(h, paper, ration);
		h.check(h.get(() -> paper.quantity() == 11 && hero.paintedItems.isEmpty() && PainterDrawing.painting() == null),
				"需要独立空位，收纳失败不扣纸也不记次数");
		h.world("只留本次用纸", () -> paper.quantity(10));
		PainterDrawing.draw(h, paper, ration);
		h.check(h.get(() -> PainterDrawing.painting() instanceof SmallRation && !hero.belongings.contains(paper)
				&& hero.belongings.contains(ration) && hero.paintedItems.size() == 1), "纸用尽时可以把画作放进腾出的格子");
	}
}
