package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeldCardTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardFactory;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class CardNutrition implements Scenario {
	public String describe() { return "即食营养两个等级的普通进食、号角、小口粮卡耗时与抽卡冷却"; }

	private void eat(H h, int points, Item food) {
		Hero hero = Dungeon.hero;
		Card held = CardFactory.smallRation();
		h.world("即食营养+" + points, () -> {
			hero.talents.get(1).put(Talent.ADVANCED_FOOD, points);
			hero.cardDeck.held = held;
			HeldCardTracker.sync(hero);
			CardDrawer.cancelCooldown(hero);
			Buff.affect(hero, CardDrawer.DrawCooldown.class, 10);
		});
		float start = h.get(() -> Statistics.duration + Actor.now());
		int meals = Statistics.foodEaten;
		if (food == null) {
			h.input("打出小口粮卡", () -> CardEffects.play(hero, held, null));
			h.waitReady();
		} else {
			h.useAndWait(food, food instanceof HornOfPlenty ? HornOfPlenty.AC_SNACK : Food.AC_EAT);
		}
		h.world("进食结算", () -> {
			float elapsed = Statistics.duration + Actor.now() - start;
			float expected = points == 0 ? 3 : food == null ? 0 : 1;
			h.check(Math.abs(elapsed - expected) < 0.001f, "耗时" + elapsed + "，预期" + expected);
			h.check((hero.buff(CardDrawer.DrawCooldown.class) == null) == (points == 2), "仅+2取消抽卡冷却");
			h.check(Statistics.foodEaten == meals + (food == null ? 0 : 1), "不会把小口粮卡重复当作进食");
		});
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		HornOfPlenty horn = h.give(new HornOfPlenty());
		h.useAndWait(horn, EquipableItem.AC_EQUIP);
		h.world("准备号角", () -> Reflect.set(horn, "charge", 5));
		eat(h, 0, h.give(new Food()));
		eat(h, 1, h.give(new Food()));
		eat(h, 1, horn);
		eat(h, 1, null);
		eat(h, 2, h.give(new SmallRation()));
		eat(h, 2, horn);
		eat(h, 2, null);
	}
}
