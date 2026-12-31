package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DemonWind;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.TrollGod;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual.Skill;
import rpdtest.H;
import rpdtest.Scenario;

public class TrollCast implements Scenario {

	public String describe() { return "释放妖风时，渲染回调不遍历正在变化的怪物集合"; }

	public static class Probe extends TrollGodLevel {
		Thread renderer;
		int lookups;

		@Override
		public TrollGod part(int slot) {
			if (Thread.currentThread() == renderer) lookups++;
			return super.part(slot);
		}
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		h.gotoLevel(30,Probe.class);
		h.world("在结算线程引发召唤", () -> {
			Probe arena = (Probe)Dungeon.level;
			arena.seal();
			TrollArena.hold();
			TrollArena.clock().time = Actor.now();
			TrollArena.prepare(0, Skill.WIND);
			arena.renderer = Thread.currentThread();
		});
		h.rest(1);
		h.frames(10);
		h.world("核对实放与表现线程", () -> {
			Probe arena = (Probe)Dungeon.level;
			h.check(arena.mobs.stream().anyMatch(m -> m instanceof DemonWind), "实际生成妖风");
			h.check(arena.lookups == 0, "渲染线程没有查找场内施法者，实际查找 " + arena.lookups + " 次");
		});
	}
}
