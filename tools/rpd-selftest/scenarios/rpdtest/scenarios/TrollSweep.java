package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual.Cast;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual;
import rpdtest.H;
import rpdtest.Scenario;

import java.util.HashSet;

public class TrollSweep implements Scenario {
	@Override public String describe() { return "巨魔神双向横扫，边界、沿来向的掩体、破损蓄力和在途存读"; }

	@Override public void run(H h) {
		TrollArena.start(h);
		h.placeHero(TrollArena.c(10, 9));
		for (int step : new int[]{1, -1}) {
			int x = step == 1 ? 2 : 17;
			int shelf = TrollArena.c(x + 2*step, 9);
			Rat victim = Arena.dummy(h, TrollArena.c(x+step, 9));
			Rat edge = Arena.dummy(h, TrollArena.c(x-step, 9));
			h.world("空场起手，随后沿来向搭掩体", () -> {
				TrollArena.hold();
				TrollArena.clock().time = Actor.now();
				TrollGodLevel a = TrollArena.arena();
				Cast cast = TrollArena.beam(step);
				h.require(cast.step == step && cast.targets.length == 14, "按十四行横扫 " + step);
				HashSet<Integer> hit = new HashSet<>(TrollRitual.area(a, cast));
				h.check(hit.size() == 224 && !hit.contains(edge.pos) && !hit.contains(TrollArena.c(10, 15)),
						"两侧和底行仍安全");
				for (int n = 0; n < 3; n++) {
					h.check(TrollRitual.area(a, cast).contains(Dungeon.hero.pos), "不足三格仍贯通 " + n);
					h.require(a.placeShelf(shelf+n*step), "可筑掩体");
				}
				h.check(!TrollRitual.area(a, cast).contains(Dungeon.hero.pos), "三格厚的书架挡住横扫");
			});
			h.frames(20);
			h.screenshot(step == 1 ? "from-left" : "from-right");
			h.rest(1);
			h.saveAndReload();
			h.world("读回同一方向和剩余回合", () -> {
				Cast saved = TrollArena.pending().get(0);
				h.check(saved.step == step && saved.turns == 1
						&& saved.targets[0] == TrollArena.c(x, 1), "读档不重抽");
				h.check(!TrollRitual.area(TrollArena.arena(), saved).contains(Dungeon.hero.pos), "读档后预演相同");
			});
			TrollWear.checkFrames(h, step == 1 ? 36 : 44);
			h.rest(1);
			h.frames(31);
			h.world("实战结算", () -> {
				TrollGodLevel a = TrollArena.arena();
				h.check(a.map[shelf] == Terrain.EMPTY && a.map[shelf+2*step] == Terrain.EMPTY, "掩体已破");
				h.check(Actor.findChar(victim.pos).HP < 500 && Actor.findChar(edge.pos).HP == 500, "前方中招，安全边无伤");
				h.check(Dungeon.hero.HP == 1500 && Dungeon.hero.buff(Degrade.class) == null, "掩体后无伤且不吃降级");
			});
			TrollWear.checkFrames(h, step == 1 ? 0 : 16);
			if (step == 1) h.world("第二轮用半血外观", () -> TrollArena.arena().part(0).HP = 600);
		}
	}
}
