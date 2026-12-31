package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.MagicPaper;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.food.HalfFood;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Pasty;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import com.shatteredpixel.shatteredpixeldungeon.utils.Holiday;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class PainterMeals implements Scenario {
	public String describe() { return "画饼充饥、利用一餐、缩餐节食、无原件再画及满级扣纸"; }

	private static void eat(H h, Item item, float expected) {
		h.input("进食并核对即时饱食", () -> {
			Hero hero = Dungeon.hero;
			Hunger hunger = hero.buff(Hunger.class);
			Reflect.set(hunger, "level", 425f);
			item.execute(hero, Food.AC_EAT);
			float restored = 425f - (float) Reflect.get(hunger, "level");
			h.check(Math.abs(expected - restored) < 0.01f, "回复 " + restored + "，期望 " + expected);
		});
		h.waitReady();
	}

	public void run(H h) {
		PainterDrawing.start(h);
		MagicPaper paper = PainterDrawing.paper(h, 34);
		SmallRation ration = h.give(new SmallRation());
		h.world("画饼一级和利用一餐二级", () -> {
			Dungeon.hero.talents.get(2).put(Talent.PAINTED_FEAST, 1);
			Dungeon.hero.talents.get(1).put(Talent.MEAL_UTILIZATION, 2);
		});
		PainterDrawing.draw(h, paper, ration);
		eat(h, h.get(PainterDrawing::painting), 125);
		h.check(h.get(() -> PainterDrawing.painting() instanceof HalfFood && Dungeon.hero.belongings.contains(ration)),
				"第一顿保留画作身份及原件");
		h.saveAndReload();
		MagicPaper supply = h.get(() -> Dungeon.hero.belongings.getItem(MagicPaper.class));
		h.use(supply, MagicPaper.AC_PAINT);
		h.check(h.get(() -> supply.quantity() == 24 && PainterDrawing.painting() instanceof HalfFood)
				&& h.findWindow(com.shatteredpixel.shatteredpixeldungeon.windows.WndBag.class) == null, "读档后半份也占绘画名额");
		eat(h, h.get(PainterDrawing::painting), 125);
		h.check(h.get(() -> PainterDrawing.painting() == null), "两顿吃完解除限制");
		h.world("单次进食与缩餐挑战", () -> {
			Hero hero = Dungeon.hero;
			hero.talents.get(1).put(Talent.MEAL_UTILIZATION, 0);
			hero.talents.get(2).put(Talent.MASTERSTROKE, 3);
			hero.talents.get(2).put(Talent.PAINTED_FEAST, 3);
			Dungeon.challenges |= Challenges.NO_FOOD;
			for (Food food : hero.belongings.getAllItems(Food.class)) {
				if (food.getClass() == Food.class) food.detachAll(hero.belongings.backpack);
			}
		});
		h.check(h.get(() -> supply.actions(Dungeon.hero).contains(MagicPaper.AC_RATION)
				&& Dungeon.hero.belongings.getAllItems(Food.class).stream().noneMatch(f -> f.getClass() == Food.class)),
				"无口粮时开放单独绘画入口");
		h.use(supply, MagicPaper.AC_RATION);
		Item first = h.get(PainterDrawing::painting);
		h.check(first.getClass() == Food.class && supply.quantity() == 16, "满级扣八张纸画普通口粮");
		h.use(supply, MagicPaper.AC_RATION);
		h.check(supply.quantity() == 16 && h.get(PainterDrawing::painting) == first, "反复点画口粮也不能同时持有两件");
		eat(h, first, 400f / 3f);
		eat(h, h.get(() -> Dungeon.hero.belongings.getItem(SmallRation.class)), 50);
		h.world("取消缩餐节食", () -> Dungeon.challenges &= ~Challenges.NO_FOOD);
		h.use(supply, MagicPaper.AC_RATION);
		h.check(supply.quantity() == 8, "口粮可反复绘画，每次扣纸");
		eat(h, h.get(PainterDrawing::painting), 400);
		h.use(supply, MagicPaper.AC_RATION);
		h.check(h.get(() -> !Dungeon.hero.belongings.contains(supply) && PainterDrawing.painting() != null),
				"恰好八张时用尽纸并留下画作");
		eat(h, h.get(PainterDrawing::painting), 400);
		Holiday previous = h.get(Holiday::getCurrentHoliday);
		try {
			h.world("元旦气泡药剂分餐", () -> {
				Reflect.setStatic(Holiday.class, "cached", Holiday.NEW_YEARS);
				HalfFood half = new HalfFood(new Pasty());
				h.check(half.name().contains("气泡药剂") && half.info().contains("元旦快乐")
						&& !half.info().contains("肉馅饼"), "半份气泡药剂显示元旦说明");
			});
			h.world("春节与分餐", () -> {
				Reflect.setStatic(Holiday.class, "cached", Holiday.LUNAR_NEW_YEAR);
				Dungeon.hero.talents.get(1).put(Talent.MEAL_UTILIZATION, 1);
			});
			Pasty fish = h.give(new Pasty());
			h.check(h.get(() -> fish.info().contains("年年有余") && new HalfFood(fish).info().equals(fish.info())), "半份年鱼沿用节日说明");
			PainterDrawing.draw(h, PainterDrawing.paper(h, 8), fish);
			eat(h, h.get(PainterDrawing::painting), 200);
			eat(h, h.get(PainterDrawing::painting), 200);
			h.check(h.get(() -> Dungeon.hero.belongings.getItem(Pasty.FishLeftover.class) != null),
					"春节保留鱼尾效果，两半合计额外回复100点");
		} finally {
			h.world("恢复节日", () -> Reflect.setStatic(Holiday.class, "cached", previous));
		}
	}
}
