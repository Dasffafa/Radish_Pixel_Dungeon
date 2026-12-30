package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WellFed;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerTalents;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MeatPie;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfDivination;
import com.watabou.utils.Reflection;
import java.util.ArrayList;
import rpdtest.H;
import rpdtest.Scenario;

public class EngineerMeals implements Scenario {
	@Override
	public String describe() {
		return "配给增益、延迟进食的行动与读档、攻防打断、全肉大饼溢出、预知秘卷额外鉴定";
	}

	private static int hunger() {
		return Dungeon.hero.buff(Hunger.class).hunger();
	}

	private static void start(H h, Food food) {
		h.use(food, Food.AC_EAT);
		h.waitReady();
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		SmallRation ration = h.give(new SmallRation());
		h.world("按计划进食", () -> {
			h.require(Dungeon.hero.talents.get(0).containsKey(Talent.TOILSOME_MEAL)
					&& Dungeon.hero.talents.get(1).containsKey(Talent.RATION_PLANNING), "劳碌一餐一阶，口粮统筹二阶");
			Dungeon.hero.talents.get(1).put(Talent.RATION_PLANNING, 2);
			Dungeon.hero.talents.get(0).put(Talent.TOILSOME_MEAL, 1);
			Dungeon.hero.buff(Hunger.class).affectHunger(-400);
		});
		float time = h.now();
		int start = h.get(EngineerMeals::hunger);
		start(h, ration);
		h.check(h.now() == time && h.get(() -> hunger() == start && Dungeon.hero.buff(EngineerTalents.Meal.class) != null),
				"食物立即消耗，游戏时间和饱腹尚未变化");
		h.rest(1);
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.buff(EngineerTalents.Meal.class) != null && hunger() >= start),
				"读档保留尚未完成的进食");
		h.rest(2);
		h.note(h.get(() -> "初始饥饿 " + start + "，食物 " + ration.energy + "，进食后饥饿 " + hunger()));
		h.check(h.get(() -> Math.abs(hunger() - (start + 3 - ration.energy * 1.25f)) <= 1
				&& Dungeon.hero.buff(EngineerTalents.Meal.class) == null), "三回合结算一次 125% 饱腹");
		Rat rat = h.spawn(new Rat(), h.heroPos() + 1);
		h.world("目标固定", () -> rat.HT = rat.HP = 100);
		start(h, h.give(new SmallRation()));
		h.world("主动近战", () -> Dungeon.hero.attack(rat));
		h.check(h.get(() -> Dungeon.hero.buff(EngineerTalents.Meal.class) == null), "一级进食被近战打断");
		start(h, h.give(new SmallRation()));
		h.world("敌方攻击", () -> Dungeon.hero.damage(new DamageInfo(1, DamageType.MAGICAL, rat, null, new Object())));
		h.check(h.get(() -> Dungeon.hero.buff(EngineerTalents.Meal.class) == null), "一级进食被受击打断");
		h.world("升至二级", () -> Dungeon.hero.talents.get(0).put(Talent.TOILSOME_MEAL, 2));
		start(h, h.give(new MeatPie()));
		h.world("互相攻击", () -> {
			Dungeon.hero.attack(rat);
			Dungeon.hero.damage(new DamageInfo(1, DamageType.MAGICAL, rat));
			rat.die(Dungeon.hero);
		});
		h.check(h.get(() -> Dungeon.hero.buff(EngineerTalents.Meal.class) != null
				&& Dungeon.hero.buff(WellFed.class) == null), "二级进食免打断，全肉大饼尚未提前结算");
		h.rest(3);
		h.check(h.get(() -> hunger() == 0 && Dungeon.hero.buff(WellFed.class) != null
				&& Integer.parseInt(Dungeon.hero.buff(WellFed.class).iconTextDisplay()) > 800), "全肉大饼多出的饱腹转为持续时间");
		ArrayList<Potion> potions = new ArrayList<>();
		h.world("装入七种未鉴定药剂", () -> {
			Dungeon.hero.talents.get(0).put(Talent.FINE_INTUITION, 2);
			for (Class<? extends Potion> type : Potion.getUnknown()) {
				Potion potion = Reflection.newInstance(type);
				if (potion != null && potion.collect()) potions.add(potion);
				if (potions.size() == 7) break;
			}
		});
		h.checkFatal(h.get(() -> potions.size() == 7 && potions.stream().noneMatch(Potion::isIdentified)),
				"背包中有七种未知药剂");
		h.read(h.give(new ScrollOfDivination()));
		h.chooseOption(2);
		h.closeWindows();
		h.waitReady();
		h.check(h.get(() -> potions.stream().filter(Potion::isIdentified).count() == 6), "精密直觉二级将消耗品鉴定上限从四提高到六");
	}
}
