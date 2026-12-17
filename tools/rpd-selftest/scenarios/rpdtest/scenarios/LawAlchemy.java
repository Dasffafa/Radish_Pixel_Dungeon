package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.HolyBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.scenes.AlchemyScene;
import com.watabou.noosa.Game;
import com.watabou.utils.Reflection;
import rpdtest.Reflect;
import com.shatteredpixel.shatteredpixeldungeon.items.LawFragment;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.MetalShard;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.CurseInfusion;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.ReclaimTrap;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.UnstableSpell;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.WildEnergy;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlink;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import rpdtest.H;
import rpdtest.Scenario;

public class LawAlchemy implements Scenario {
	public String describe() { return "残页炼金选择与消耗"; }

	public void run(H h) {
		Arena.start(h);
		h.world("残页配方", () -> {
			ArrayList<Item> inputs = new ArrayList<>();
			inputs.add(new LawFragment().quantity(8));
			h.check(Recipe.findRecipes(inputs).isEmpty(), "单页不能代替单卷轴");
			inputs.add(new StoneOfBlink());
			h.check(Recipe.findRecipes(inputs).get(0) instanceof UnstableSpell.Recipe, "保留符石配方");
			inputs.set(1, new MetalShard().quantity(8));
			for (int order = 0; order < 2; order++) {
				Collections.reverse(inputs);
				ArrayList<Recipe> choices = Recipe.findRecipes(inputs);
				h.require(choices.size() == 3, "三个选项");
				for (Recipe.SimpleRecipe original : Arrays.asList(new CurseInfusion.Recipe(),
						new ReclaimTrap.Recipe(), new WildEnergy.Recipe())) {
					Recipe recipe = choices.stream().filter(r -> r.getClass() == original.getClass()).findFirst().get();
					ArrayList<Item> normal = original.getIngredients();
					for (Item item : normal) item.identify();
					h.check(Recipe.findRecipes(normal).size() == 1 && recipe.energyCost(inputs) == original.energyCost(normal),
							"原配方唯一且费用一致");
					int count = inputs.get(0).quantity();
					Item expected = original.brew(normal);
					Item output = recipe.brew(inputs);
					h.check(output.getClass() == expected.getClass() && output.quantity() == expected.quantity()
							&& inputs.get(0).quantity() == count-1 && inputs.get(1).quantity() == count-1,
							"各用一个材料且产量不变 " + output.name());
				}
			}
			Bomb bomb = new Bomb();
			bomb.level(2);
			inputs.clear();
			inputs.add(bomb.quantity(5));
			inputs.add(new LawFragment().quantity(5));
			ArrayList<Recipe> four = Recipe.findRecipes(inputs);
			h.require(four.size() == 4, "炸弹四选一");
			int index = 0;
			for (Class<? extends Item> type : Bomb.EnhanceBomb.validIngredients.keySet()) {
				if (!Scroll.class.isAssignableFrom(type)) continue;
				ArrayList<Item> normal = new ArrayList<>(Arrays.asList(new Bomb(), Reflection.newInstance(type).identify()));
				ArrayList<Recipe> standard = Recipe.findRecipes(normal);
				Recipe chosen = four.get(index++);
				h.check(standard.size() == 1 && standard.get(0).energyCost(normal) == chosen.energyCost(inputs),
						"炸弹费用与卷轴一致");
				Item result = chosen.brew(inputs);
				h.check(result.getClass() == standard.get(0).sampleOutput(normal).getClass() && result.level() == 2
						&& bomb.quantity() == 5-index && inputs.get(1).quantity() == 5-index, "保留强化且各耗一件");
			}
			Reflect.call(bomb, "makeTemporary", new Class[0]);
			h.check(Recipe.findRecipes(inputs).isEmpty(), "临时炸弹不能炼金");
			Dungeon.energy = 20;
			h.require(new Bomb().collect() && new LawFragment().collect(), "准备实际炼金");
			Game.switchScene(AlchemyScene.class);
		});
		h.frames(40);
		h.get(() -> {
			((AlchemyScene) Game.scene()).populate(new ArrayList<>(Arrays.asList(new LawFragment(), new Bomb())), Dungeon.hero.belongings);
			return true;
		});
		h.frames(20);
		h.screenshot("four-bombs");
		h.check(h.get(() -> {
			Reflect.call(Game.scene(), "combine", new Class[]{int.class}, 3);
			return Dungeon.hero.belongings.getItem(HolyBomb.class) != null && Dungeon.energy == 17;
		}), "第四项实际合成神圣炸弹并扣三点能量");
		h.frames(10);
		h.screenshot("bomb-result");
	}
}
