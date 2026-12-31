package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.items.ArcaneResin;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.PulseWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import java.util.ArrayList;
import rpdtest.H;
import rpdtest.Scenario;

public class ResinIngredients implements Scenario {
	public String describe() { return "炼金釜分解未鉴定法杖，排除诅咒、脉冲和聚酯加成"; }

	public void run(H h) {
		Arena.start(h);
		h.world("候选列表、配方、预览与实际产出", () -> {
			ArcaneResin.Recipe recipe = new ArcaneResin.Recipe();
			ArrayList<Item> ingredients = new ArrayList<>();
			WandOfMagicMissile wand = new WandOfMagicMissile();
			wand.level(2);
			wand.resinBonus = 1;
			ingredients.add(wand);
			h.check(!wand.isIdentified() && Recipe.usableInRecipe(wand), "未鉴定普通法杖可以入釜");
			h.check(Recipe.findRecipes(ingredients).stream().anyMatch(ArcaneResin.Recipe.class::isInstance),
					"单根法杖找到聚酯配方");
			wand.cursed = true;
			h.check(!Recipe.usableInRecipe(wand) && !recipe.testIngredients(ingredients), "诅咒法杖不能拆");
			wand.cursed = false;
			h.check(recipe.sampleOutput(ingredients).quantity() == 6 && !wand.isIdentified()
					&& wand.quantity() == 1, "预览按原生+2，不额外鉴定或消耗");
			h.check(recipe.brew(ingredients).quantity() == 6 && wand.quantity() == 0, "拆解扣除一根，实得六份");
			ingredients.set(0, new PulseWand());
			h.check(!Recipe.usableInRecipe(ingredients.get(0)) && !recipe.testIngredients(ingredients), "工程师脉冲杖仍不可拆");
		});
	}
}
