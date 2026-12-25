package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.MD100;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class MachineSweep implements Scenario {
	public String describe() { return "MD-100 同时到期时先扫射旧列，再向英雄移动"; }

	public void run(H h) {
		Arena.start(h);
		int from = Arena.c(6, 10);
		MD100 machine = h.spawn(new MD100(), from);
		Rat target = Arena.dummy(h, from - 2 * Arena.W);
		Rat other = Arena.dummy(h, from + 1 - 2 * Arena.W);
		h.world("射击和行动同时到期", () -> {
			machine.aggro(Dungeon.hero);
			machine.state = machine.HUNTING;
			machine.time = machine.buff(MD100.Sweep.class).time;
		});
		h.rest(2);
		h.world("第一束朝北", () -> {
			int direction = Reflect.get(machine.buff(MD100.Sweep.class), "direction");
			h.require(direction == 2 && machine.pos % Arena.W == 7, "只转一格并前进一列 " + direction + "/" + machine.pos);
			h.check(target.HP < target.HT && other.HP == other.HT, "只命中出发列 " + target.HP + "/" + other.HP);
		});
	}
}
