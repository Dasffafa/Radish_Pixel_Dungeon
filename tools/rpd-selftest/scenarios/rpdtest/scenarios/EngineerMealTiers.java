package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Scenario;

public class EngineerMealTiers implements Scenario {

	public String describe() {
		return "工程师进食天赋换阶，旧档未蜕变的点数退回原阶，已蜕变的留在原槽位";
	}

	private Hero restore(Bundle bundle) {
		Hero hero = new Hero();
		hero.heroClass = HeroClasses.ENGINEER;
		hero.lvl = 9;
		Talent.restoreTalentsFromBundle(bundle, hero);
		return hero;
	}

	private void check(H h, Hero hero, boolean first, boolean second) {
		Talent meal1 = first ? Talent.HEARTY_MEAL : Talent.TOILSOME_MEAL;
		Talent meal2 = second ? Talent.IRON_STOMACH : Talent.RATION_PLANNING;
		h.check(hero.talents.get(0).keySet().iterator().next() == meal1
				&& hero.talents.get(1).keySet().iterator().next() == meal2, "原阶保留蜕变结果");
		h.check(hero.pointsInTalent(meal1) == (first ? 2 : 0)
				&& hero.pointsInTalent(meal2) == (second ? 1 : 0), "只保留蜕变过的进食点数");
		h.check(hero.talentPointsAvailable(1) == (first ? 2 : 4)
				&& hero.talentPointsAvailable(2) == (second ? 1 : 2), "未蜕变的点数退回原阶");
		h.check(hero.pointsInTalent(Talent.FINE_INTUITION) == 1
				&& hero.pointsInTalent(Talent.STRONG_PULSE) == 1, "其他天赋不变");
	}

	private void checkReclaimed(H h, boolean first) {
		Talent oldMeal = first ? Talent.RATION_PLANNING : Talent.TOILSOME_MEAL;
		Talent otherSlot = first ? Talent.FINE_INTUITION : Talent.SCROLL_VIGILANCE;
		Talent leftover = first ? Talent.TOILSOME_MEAL : Talent.RATION_PLANNING;
		Talent replacement = first ? Talent.HEARTY_MEAL : Talent.IRON_STOMACH;
		Bundle old = new Bundle(), changes = new Bundle(), points = new Bundle();
		changes.put(oldMeal.name(), replacement.name());
		changes.put(otherSlot.name(), oldMeal.name());
		points.put(replacement.name(), 1);
		points.put(oldMeal.name(), 2);
		old.put("replacements", changes);
		old.put(first ? "talents_tier_1" : "talents_tier_2", points);
		Bundle unchanged = new Bundle();
		unchanged.put(leftover.name(), 1);
		old.put(first ? "talents_tier_2" : "talents_tier_1", unchanged);
		for (int load = 0; load < 2; load++) {
			Hero hero = restore(old);
			h.check(hero.talents.get(first ? 0 : 1).getOrDefault(oldMeal, 0) == 2
					&& hero.pointsInTalent(replacement) == 1, "在另一槽重新换回原天赋时保留点数");
			h.check(!hero.talents.get(first ? 1 : 0).containsKey(oldMeal)
					&& hero.talents.get(first ? 1 : 0).getOrDefault(leftover, 0) == 1, "不在两阶重复提供同一进食天赋");
			old = new Bundle();
			Talent.storeTalentsInBundle(old, hero);
		}
	}

	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		h.world("覆盖未蜕变、单侧蜕变和两侧蜕变的旧档", () -> {
			checkReclaimed(h, true);
			checkReclaimed(h, false);
			for (int mask = 0; mask < 4; mask++) {
				boolean first = (mask & 1) != 0, second = (mask & 2) != 0;
				Bundle old = new Bundle(), t1 = new Bundle(), t2 = new Bundle(), changes = new Bundle();
				t1.put(Talent.FINE_INTUITION.name(), 1);
				t2.put(Talent.STRONG_PULSE.name(), 1);
				t1.put((first ? Talent.HEARTY_MEAL : Talent.RATION_PLANNING).name(), 2);
				t2.put((second ? Talent.IRON_STOMACH : Talent.TOILSOME_MEAL).name(), 1);
				if (first) changes.put(Talent.RATION_PLANNING.name(), Talent.HEARTY_MEAL.name());
				if (second) changes.put(Talent.TOILSOME_MEAL.name(), Talent.IRON_STOMACH.name());
				old.put("talents_tier_1", t1);
				old.put("talents_tier_2", t2);
				old.put("replacements", changes);
				Hero loaded = restore(old);
				check(h, loaded, first, second);
				Bundle current = new Bundle();
				Talent.storeTalentsInBundle(current, loaded);
				check(h, restore(current), first, second);
			}
		});
	}
}
