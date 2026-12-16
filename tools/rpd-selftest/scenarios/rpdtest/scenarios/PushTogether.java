package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;

import java.util.concurrent.atomic.AtomicInteger;

import rpdtest.H;
import rpdtest.Scenario;

public class PushTogether implements Scenario {
	public String describe() {
		return "多目标同时击退，全部落地后再进行下一个动作";
	}

	private static class Probe extends Actor {
		final AtomicInteger landed = new AtomicInteger();
		volatile int count = -1;
		{ actPriority = VFX_PRIO; }

		@Override
		protected boolean act() {
			count = landed.get();
			Actor.remove(this);
			return true;
		}
	}

	public void run(H h) {
		Arena.start(h);
		Probe first = new Probe();
		h.input("无动画目标", () -> {
			Actor.add(new Pushing(new Rat(), 0, 0, () -> first.landed.incrementAndGet()));
			Actor.add(first);
			Dungeon.hero.spendAndNext(1);
		});
		h.waitReady();
		h.check(first.count == 0, "未挂载的精灵不阻塞后续动作，也不执行落地回调");
		Rat[] rats = new Rat[8];
		for (int i = 0; i < rats.length; i++) rats[i] = Arena.dummy(h, Arena.c(6 + i, 9));
		for (int round = 0; round < 24; round++) {
			Probe probe = new Probe();
			AtomicInteger later = new AtomicInteger();
			int row = round % 2 == 0 ? 6 : 9;
			h.input("击退同一排敌人", () -> {
				for (Rat rat : rats) {
					int target = Arena.c(rat.pos % Arena.W, row);
					Actor.add(new Pushing(rat, rat.pos, target, () -> {
						rat.pos = target;
						probe.landed.incrementAndGet();
					}));
				}
				Actor.add(new Pushing(new Rat(), 0, 0, () -> probe.landed.incrementAndGet()));
				Actor.addDelayed(new Pushing(rats[0], Arena.c(6, row), Arena.c(6, row), () -> {
					if (probe.count == rats.length) later.incrementAndGet();
				}), 0.5f);
				Actor.add(probe);
				Dungeon.hero.spendAndNext(1);
			});
			h.waitReady();
			h.check(later.get() == 1, "延迟击退单独结算，不提前加入同一批");
			h.check(probe.count == rats.length && probe.landed.get() == rats.length,
					"第" + (round + 1) + "轮，下一动作开始时已落地 " + probe.count + " 只，每只恰好一次");
		}
	}
}
