package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.MagicPaper;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Blandfruit;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.MagicPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfIntuition;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import rpdtest.H;
import rpdtest.Scenario;

public class PainterThrows implements Scenario {
	public String describe() { return "不能丢弃画作，投空的符石与投进深渊的种子会收回，正常投掷仍生效"; }

	public void run(H h) {
		PainterDrawing.start(h);
		Hero hero = h.get(() -> Dungeon.hero);
		MagicPaper paper = PainterDrawing.paper(h, 60);
		StoneOfAggression stone = h.give(new StoneOfAggression());
		Item potion = h.give(new MagicPotion());
		Sungrass.Seed seed = h.give(new Sungrass.Seed());
		Item fruit = h.give(new Blandfruit().imbuePotion(new PotionOfHealing()));
		Item explosive = h.give(new Blandfruit().imbuePotion(new PotionOfLiquidFlame()));
		Item inventoryStone = h.give(new StoneOfIntuition());
		WndBag.ItemSelector selector = PainterDrawing.open(h, paper);
		h.check(h.get(() -> !selector.itemSelectable(potion)), "画师不仿制无法饮用的骰子法师魔力药水");
		PainterDrawing.select(h, selector, stone);
		Item painted = h.get(PainterDrawing::painting);
		int empty = Arena.c(12, 10);
		h.throwAt(painted, empty);
		h.waitReady();
		h.check(h.get(() -> PainterDrawing.painting() == painted && Dungeon.level.heaps.get(empty) == null),
				"敌意符石投空后收回，不能存放到地面");
		h.use(paper, MagicPaper.AC_PAINT);
		h.check(h.findWindow(WndBag.class) == null && paper.quantity() == 50, "收回的画作仍占名额");
		Rat target = Arena.dummy(h, empty);
		h.throwAt(painted, empty);
		h.waitReady();
		h.check(h.get(() -> target.buff(StoneOfAggression.Aggression.class) != null && PainterDrawing.painting() == null
				&& hero.belongings.contains(stone)), "命中敌人后正常消耗画作和施加敌意，原件保留");
		h.setTerrain(Arena.c(10, 12), Terrain.CHASM);
		PainterDrawing.draw(h, paper, seed);
		Item planted = h.get(PainterDrawing::painting);
		h.throwAt(planted, Arena.c(10, 12));
		h.waitReady();
		h.check(h.get(() -> PainterDrawing.painting() == planted), "种子投向深渊保留画作");
		h.throwAt(planted, Arena.c(10, 8));
		h.waitReady();
		h.check(h.get(() -> PainterDrawing.painting() == null && Dungeon.level.plants.get(Arena.c(10, 8)) != null
				&& hero.belongings.contains(seed)), "投到空地正常种植，不影响原种子");
		PainterDrawing.draw(h, paper, fruit);
		Item meal = h.get(PainterDrawing::painting);
		h.check(h.get(() -> !meal.actions(hero).contains(Item.AC_THROW)), "治疗果不能当普通物品丢弃");
		h.useAndWait(meal, Food.AC_EAT);
		PainterDrawing.draw(h, paper, explosive);
		Item bomb = h.get(PainterDrawing::painting);
		h.check(h.get(() -> bomb.actions(hero).contains(Item.AC_THROW)), "不同配方单独计次，烈焰果可以投掷");
		h.throwAt(bomb, Arena.c(5, 10));
		h.waitReady();
		h.check(h.get(() -> PainterDrawing.painting() == null && hero.belongings.contains(explosive)), "烈焰果投掷后只消耗画作");
		PainterDrawing.draw(h, paper, inventoryStone);
		h.check(h.get(() -> !PainterDrawing.painting().actions(hero).contains(Item.AC_THROW)), "只对物品使用的符石不能投空地");
	}
}
