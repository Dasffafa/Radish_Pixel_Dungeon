package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.Arena.c;

public class VertigoWalk implements Scenario {

	public String describe() { return "眩晕走偏或撞墙只走一步，方向正确时继续寻路"; }

	public void run(H h) {
		Arena.start(h);
		step(h, c(14, 10), c(9, 10), true);
		step(h, c(6, 10), c(9, 10), false);
		h.setTerrain(c(9, 10), Terrain.WALL);
		step(h, c(11, 10), c(10, 10), true);
		h.setTerrain(c(9, 10), Terrain.EMPTY);
		h.placeHero(c(10, 10));
		h.world("结束眩晕", () -> Buff.detach(Dungeon.hero, Vertigo.class));
		h.tap(c(14, 10));
		h.check(h.heroPos() == c(14, 10), "玩家能重新选择目标并正常走到终点");
	}

	private static void step(H h, int dst, int expected, boolean stop) {
		h.placeHero(c(10, 10));
		h.world("眩晕第一步向西", () -> {
			Hero hero = Dungeon.hero;
			Buff.prolong(hero, Vertigo.class, 8f);
			h.require(hero.handle(dst) && hero.curAction instanceof HeroAction.Move, "点地移动");
			HeroAction move = hero.curAction;
			Random.pushGenerator(22L);
			try {
				float before = hero.time;
				boolean acted = Reflect.call(hero, "actMove", new Class<?>[]{HeroAction.Move.class}, move);
				h.check(acted && Math.abs(hero.time - before - 1f) < 0.001f, "只结算一步的时间");
				h.check(hero.pos == expected && hero.buff(Vertigo.class) != null,
						"保留眩晕判定，预期 " + expected + " 实际 " + hero.pos);
				h.check(stop ? hero.curAction == null && hero.lastAction == move : hero.curAction == move,
						stop ? "走偏或原地受阻后停止自动续走" : "正好走对时继续走");
			} finally {
				Random.popGenerator();
				hero.interrupt();
			}
		});
		h.frames(18);
		h.check(h.get(() -> H.spriteOnCell(Dungeon.hero.sprite, Dungeon.hero.pos)), "动画和实际位置一致");
	}
}
