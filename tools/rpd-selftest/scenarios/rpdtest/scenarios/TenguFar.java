package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class TenguFar implements Scenario {
	@Override public String describe() { return "远处的天狗仍能找到最近的电击落点"; }
	@Override public void run(H h) {
		Arena.start(h);
		Tengu boss = h.spawn(new Tengu(), Arena.c(4, 4));
		h.world("实投电击装置", () -> {
			boss.state = boss.PASSIVE;
			h.require(!Dungeon.level.solid[Arena.c(9, 9)] && boss.buffs(Tengu.ShockerAbility.class).isEmpty(), "最近格没有墙或其他装置");
			h.checkFatal(Tengu.throwShocker(boss, Dungeon.hero), "远处仍能找到电击落点");
		});
		h.checkFatal(h.waitUntil(() -> Reflect.getStatic(Tengu.class, "throwingChar") == null, 120), "等到装置落地");
		h.world("取英雄附近离天狗最近的一格", () -> {
			h.require(boss.buffs(Tengu.ShockerAbility.class).size() == 1, "恰好有一个电击装置");
			h.check(boss.buff(Tengu.ShockerAbility.class).shockerPos == Arena.c(9, 9), "最靠近天狗的西北格");
		});
		h.frames(10);
		h.screenshot("shocker");
	}
}
