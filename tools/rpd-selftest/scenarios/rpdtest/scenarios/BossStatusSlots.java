package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.Map;

import static rpdtest.scenarios.Arena.c;
import static rpdtest.scenarios.RegionBossSupport.advance;

public class BossStatusSlots implements Scenario {

	private static class DepartingRat extends Rat {
		private Mob replacement;

		@Override
		public boolean isAlive() {
			if (replacement != null) {
				Mob next = replacement;
				replacement = null;
				BossHealthBar.removeBoss(this);
				BossHealthBar.assignBoss(next);
				return false;
			}
			return super.isAlive();
		}
	}

	public String describe() { return "战斗线程移除带状态图标的血条，保留其他首领和立即复用的血条"; }

	private BuffIndicator slot(int index) {
		return Reflect.<BuffIndicator[]>getStatic(BuffIndicator.class, "bossInstances")[index];
	}

	private boolean shows(int index, Mob boss) {
		BuffIndicator row = slot(index);
		return row != null && row.visible && Reflect.get(row, "ch") == boss
				&& !Reflect.<Map<?, ?>>get(row, "buffButtons").isEmpty();
	}

	private void change(H h, Mob old, Mob replacement) {
		h.world("加入一次战斗线程上的血条变动", () -> Actor.add(new Actor() {
			@Override
			protected boolean act() {
				Actor.remove(this);
				BossHealthBar.removeBoss(old);
				if (replacement != null) BossHealthBar.assignBoss(replacement);
				return true;
			}
		}));
		advance(h, 1);
	}

	public void run(H h) {
		Arena.start(h);
		Mob first = Arena.dummy(h, c(9, 10));
		Mob second = Arena.dummy(h, c(11, 10));
		Mob other = Arena.dummy(h, c(10, 9));
		h.world("先绘制两组状态按钮", () -> {
			for (Mob m : new Mob[]{first, second, other}) Buff.affect(m, Poison.class).set(8);
			BossHealthBar.assignBoss(first);
			BossHealthBar.assignBoss(second);
		});
		h.frames(10);
		h.require(h.get(() -> shows(0, first) && shows(1, second)), "两条血条都有已绘制的中毒图标");
		change(h, first, other);
		h.check(h.get(() -> shows(0, other) && shows(1, second) && !BossHealthBar.isAssigned(first)),
				"同回合替换首领后使用新状态栏");
		change(h, second, null);
		h.check(h.get(() -> slot(1) == null && shows(0, other) && BossHealthBar.getBossCount() == 1),
				"移除一条不影响另一条");
		change(h, other, null);
		h.check(h.get(() -> slot(0) == null && !BossHealthBar.isAssigned()
				&& !Reflect.<BossHealthBar>getStatic(BossHealthBar.class, "instance").visible),
				"移除最后一条后没有残留图标和血条");
		// 在读取旧对象和清除槽位之间固定插入一次替换，避免靠线程调度碰运气。
		DepartingRat gone = new DepartingRat();
		gone.state = gone.PASSIVE;
		h.spawn(gone, c(11, 11));
		h.world("登记将离场的首领", () -> BossHealthBar.assignBoss(gone));
		h.frames(4);
		h.world("读取存活状态期间替换首领", () -> {
			gone.replacement = first;
			Reflect.<BossHealthBar>getStatic(BossHealthBar.class, "instance").update();
		});
		h.frames(4);
		h.check(h.get(() -> shows(0, first) && BossHealthBar.isAssigned(first)), "移除过期引用不清空新首领");
	}
}
