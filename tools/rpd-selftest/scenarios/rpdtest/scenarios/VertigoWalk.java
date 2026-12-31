package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.noosa.Gizmo;
import com.watabou.utils.PointF;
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
		Rat rat = h.spawn(new Rat(), c(9, 10));
		step(h, c(11, 10), c(10, 10), true);
		h.world("移走占位生物", rat::banish);
		h.placeHero(c(10, 10));
		h.world("结束眩晕", () -> Buff.detach(Dungeon.hero, Vertigo.class));
		h.tap(c(14, 10));
		h.check(h.heroPos() == c(14, 10), "玩家能重新选择目标并正常走到终点");
	}

	private static void step(H h, int dst, int expected, boolean stop) {
		h.placeHero(c(10, 10));
		boolean blocked = expected == c(10, 10);
		boolean wall = blocked && h.get(() -> Dungeon.level.solid[c(9, 10)]);
		if (wall) h.frames(20);
		float[] excursion = {0, 0};
		h.world("眩晕第一步向西", () -> {
			Hero hero = Dungeon.hero;
			Buff.prolong(hero, Vertigo.class, 8f);
			h.require(hero.handle(dst) && hero.curAction instanceof HeroAction.Move, "点地移动");
			HeroAction move = hero.curAction;
			PointF original = hero.sprite.center();
			if (blocked) {
				float x = hero.sprite.x;
				hero.sprite.parent.add(new Gizmo() {
					@Override public void update() {
						excursion[0] = Math.max(excursion[0], x - hero.sprite.x);
						excursion[1] = Math.max(excursion[1], hero.sprite.x - x);
						if (!hero.sprite.isMoving) killAndErase();
					}
				});
			}
			Random.pushGenerator(22L);
			try {
				float before = hero.time;
				boolean acted = Reflect.call(hero, "actMove", new Class<?>[]{HeroAction.Move.class}, move);
				if (blocked) h.check(PointF.distance(original, hero.sprite.destinationCenter()) < 0.5f,
						"折返时飞弹仍瞄准英雄原格");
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
		if (wall) {
			h.frames(1);
			h.screenshot("toward-wall");
		}
		h.frames(18);
		if (blocked && !wall) h.check(excursion[0] == 0f, "被角色挡住不播放撞墙动画");
		if (wall) {
			h.screenshot("back");
			h.check(excursion[0] > 2 && excursion[0] < 8 && excursion[1] < 0.5f,
					"只朝实际撞到的西墙短暂位移，未穿墙，幅度 " + excursion[0]);
			h.check(h.get(() -> !Dungeon.hero.sprite.isMoving), "退回后解除移动等待");
		}
		h.check(h.get(() -> H.spriteOnCell(Dungeon.hero.sprite, Dungeon.hero.pos)), "动画和实际位置一致");
	}
}
