package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.RiverCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ReplacePoint;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Senbon;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class SenbonBundle implements Scenario {
	public String describe() { return "千本命中不叠主手连击，整束损毁后换用下一束"; }

	public void run(H h) {
		Arena.start(h);
		Hero hero = h.get(() -> Dungeon.hero);
		int cell = Arena.c(11, 10);
		Arena.dummy(h, cell);
		Senbon needles = h.give(new Senbon());
		h.world("改锥与两束千本", () -> {
			hero.STR = 17;
			hero.belongings.setWeapon(new ReplacePoint());
			needles.quantity(2);
			needles.repair(-99);
		});
		h.throwAt(needles, cell);
		h.world("换束", () -> {
			h.check(needles.quantity() == 1 && needles.durabilityLeft() == 100f
					&& hero.belongings.contains(needles), "第二束耐久完整");
			h.check(hero.buff(ReplacePoint.PhysicalHitsTracker.class) == null, "十二针不叠主手改锥");
			new RiverCrystal().collect();
		});
		h.throwAt(needles, cell);
		h.world("塑形玻璃", () -> {
			h.check(needles.durabilityLeft() > 89f && needles.durabilityLeft() < 91f, "第二束只消耗一次耐久");
			h.check(hero.buff(ReplacePoint.PhysicalHitsTracker.class) == null, "取低也不会结算主手命中");
			hero.damageRoll();
			ReplacePoint.PhysicalHitsTracker tracker = hero.buff(ReplacePoint.PhysicalHitsTracker.class);
			h.check(tracker != null && Reflect.<Integer>get(tracker, "hits") == 1, "随后主手掷点只结算一次");
		});
	}
}
