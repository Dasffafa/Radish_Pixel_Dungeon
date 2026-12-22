package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Wheelchair;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrippingTrap;
import rpdtest.H;
import rpdtest.Scenario;

public class WheelchairLanding implements Scenario {
	public String describe() { return "轮椅跳跃落在可重复触发的陷阱上只结算一次"; }

	public static class CounterTrap extends GrippingTrap {
		int activations;

		@Override
		public void activate() {
			activations++;
			super.activate();
		}
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.MOONLIGHT);
		int dest = Arena.c(12, 10);
		CounterTrap trap = new CounterTrap();
		h.world("设置可重复触发的捕兽夹", () -> {
			Level.set(dest, Terrain.TRAP);
			Dungeon.level.setTrap(trap.reveal(), dest);
		});
		h.use(h.get(() -> Wheelchair.equippedOn(Dungeon.hero)), Wheelchair.AC_RIDE);
		h.selectCell(dest);
		h.check(h.heroPos() == dest, "跳跃落在目标格");
		h.check(h.get(() -> trap.active && trap.activations == 1), "捕兽夹触发次数 " + trap.activations);
	}
}
