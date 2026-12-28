package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogFist;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel;
import java.util.HashSet;
import java.util.Set;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class FistLanding implements Scenario {
	@Override public String describe() { return "古神出口被占时，拳头不能重叠或落进墙里"; }

	@Override public void run(H h) {
		Arena.start(h);
		h.world("开启绝命头目", () -> Dungeon.challenges |= Challenges.STRONGER_BOSSES);
		h.gotoLevel(30, HallsBossLevel.class);
		h.world("启动古神", () -> {
			if (!Dungeon.level.locked) Dungeon.level.seal();
			find(YogDzewa.class).notice();
		});
		int middle = h.get(() -> Dungeon.level.exit() + Dungeon.level.width());
		move(h, middle);
		Arena.dummy(h, middle - 1);
		Arena.dummy(h, middle + 1);
		h.world("古神降到首次召唤阈值", () -> {
			YogDzewa eye = find(YogDzewa.class);
			h.require((int)Reflect.get(eye, "phase") == 1, "古神已苏醒");
			eye.damage(DamageInfo.trueDamage(301, Dungeon.hero));
			h.require(eye.HP == 1700, "到达第一阶段末尾");
		});
		h.frames(12);
		check(h, "召唤");
		h.screenshot("pair");
		h.saveAndReload();
		check(h, "读档");
		h.screenshot("reload");
	}

	private static void check(H h, String step) {
		h.world(step, () -> {
			int n = 0;
			Set<Integer> positions = new HashSet<>();
			for (Mob m : Dungeon.level.mobs) {
				if (!(m instanceof YogFist)) continue;
				n++;
				positions.add(m.pos);
				h.check(Dungeon.level.passable[m.pos] && !Dungeon.level.solid[m.pos] && Actor.findChar(m.pos) == m,
						step + " " + m.name() + " 站在独立的可通行格 " + m.pos + "，出口 " + Dungeon.level.exit());
			}
			h.check(n == 2 && positions.size() == 2, step + " 双拳占据两个位置 " + positions);
		});
	}
}
