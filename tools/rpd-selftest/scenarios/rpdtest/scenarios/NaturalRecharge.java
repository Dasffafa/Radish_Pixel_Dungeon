package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MoveCount;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class NaturalRecharge implements Scenario {
	public String describe() { return "星界沟通和疾行者的动能同时修正神器、法杖自然充能，不作用于直接充能"; }

	private float natural(Wand wand) {
		wand.curCharges = 0;
		wand.partialCharge = 0;
		Reflect.call(Reflect.get(wand, "charger"), "recharge", new Class<?>[0]);
		return wand.partialCharge;
	}

	private float natural(TimekeepersHourglass glass, TimekeepersHourglass.hourglassRecharge timer) {
		Reflect.set(glass, "charge", 0);
		Reflect.set(glass, "partialCharge", 0f);
		timer.act();
		return Reflect.get(glass, "partialCharge");
	}

	private void check(H h, String label, float actual, float expected) {
		h.check(Math.abs(actual - expected) < 0.0001f, label + " 倍率 " + actual + "，预期 " + expected);
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.RECTOR);
		Wand wand = h.give(new WandOfFrost());
		h.world("在相同空充能下逐档比较每次补充量", () -> {
			Hero hero = Dungeon.hero;
			TimekeepersHourglass glass = new TimekeepersHourglass();
			TimekeepersHourglass.hourglassRecharge timer = glass.new hourglassRecharge();
			timer.attachTo(hero);
			float baseline = natural(wand);
			float time = natural(glass, timer);
			h.require(baseline > 0 && time > 0, "两件物品都有自然充能");
			for (int rank = 1; rank <= 4; rank++) {
				hero.talents.get(3).put(Talent.SUPERSTITION, rank);
				float factor = 1 - 0.15f * rank;
				check(h, "星界沟通 +" + rank + " 法杖", natural(wand) / baseline, factor);
				check(h, "星界沟通 +" + rank + " 沙漏", natural(glass, timer) / time, factor);
			}
			hero.talents.get(3).remove(Talent.SUPERSTITION);
			MoveCount move = Buff.affect(hero, MoveCount.class);
			for (int i = 0; i < 3; i++) move.gainStack();
			for (int rank = 1; rank <= 4; rank++) {
				hero.talents.get(3).put(Talent.KINETIC_ENERGY, rank);
				float factor = Math.max(1, 0.75f * rank);
				check(h, "移动三格 +" + rank + " 法杖", natural(wand) / baseline, factor);
				check(h, "移动三格 +" + rank + " 沙漏", natural(glass, timer) / time, factor);
			}
			hero.talents.get(3).put(Talent.SUPERSTITION, 4);
			check(h, "同时生效", natural(wand) / baseline, 1.2f);
			wand.partialCharge = 0;
			wand.gainCharge(0.5f);
			Reflect.set(glass, "partialCharge", 0f);
			glass.charge(hero, 1f);
			h.check(wand.partialCharge == 0.5f && Reflect.<Float>get(glass, "partialCharge") == 0.25f, "直接补充量不变");
			move.act();
			check(h, "下一回合移动加成清零", natural(wand) / baseline, 0.4f);
			timer.detach();
		});
	}
}
