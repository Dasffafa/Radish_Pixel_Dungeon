package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Levitation;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidOakSage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WarpingTrap;
import rpdtest.H;
import rpdtest.Scenario;

public class SwapTrap implements Scenario {
	public String describe() { return "浮空英雄与橡木智者换位，保留扭曲陷阱的传送落点"; }

	public static class ObservedTrap extends WarpingTrap {
		int landing = -1;

		@Override
		public void activate() {
			super.activate();
			landing = Dungeon.hero.pos;
		}
	}

	// 固定两次传送的落点，专门覆盖英雄传回自己出发格的情况。
	public static class ReturnTrap extends WarpingTrap {
		boolean moved;

		@Override
		public void activate() {
			moved = ScrollOfTeleportation.teleportToLocation(Actor.findChar(pos), Arena.c(14, 12))
					&& ScrollOfTeleportation.teleportToLocation(Dungeon.hero, pos);
		}
	}

	public void run(H h) {
		Arena.start(h);
		int start = h.heroPos();
		int south = Arena.c(10, 11);
		DruidOakSage first = h.spawn(new DruidOakSage(), south);
		h.world("浮空站在陷阱上", () -> {
			Actor.delayChar(first, 20f);
			Buff.affect(Dungeon.hero, Levitation.class, 12f);
		});
		ReturnTrap back = h.placeTrap(new ReturnTrap(), start);
		float turn = h.get(Actor::now);
		h.tryTap(south);
		h.tryTap(south);
		h.require(back.moved && h.heroPos() == start && first.pos == Arena.c(14, 12), "英雄传回起点，智者传到别处");
		h.check(h.get(() -> Dungeon.hero.ready && Actor.now() > turn), "传回起点也能结束回合继续行动");

		int dest = Arena.c(10, 9);
		DruidOakSage sage = h.spawn(new DruidOakSage(), dest);
		h.world("智者触发陷阱后暂不跟随", () -> Actor.delayChar(sage, 10f));
		ObservedTrap trap = h.placeTrap(new ObservedTrap(), h.heroPos());
		float before = h.get(Actor::now);
		h.tryTap(dest);
		h.tryTap(dest);
		h.frames(35);
		h.require(!trap.active && trap.landing >= 0 && trap.landing != dest, "换位触发范围传送");
		h.check(h.heroPos() == trap.landing && h.get(() -> sage.pos != trap.landing),
				"完成换位后没有覆盖传送结果，两人不重叠");
		h.check(h.get(() -> H.spriteOnCell(Dungeon.hero.sprite, Dungeon.hero.pos)), "英雄精灵与落点一致");
		h.check(h.get(Actor::now) > before, "换位仍耗时");
		h.rest(1);
		h.check(h.heroPos() == trap.landing, "下一次行动仍在传送落点");
	}
}
