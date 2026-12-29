package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.ShadowDancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Scenario;

import static rpdtest.scenarios.Arena.c;

public class ShadowRush implements Scenario {
	public String describe() { return "影舞者突袭沿点击射线穿过目标并续冲"; }

	private void reset(Hero hero) {
		hero.move(c(10, 10), false);
		hero.sprite.place(hero.pos);
		Dungeon.observe();
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.ROGUE);
		h.world("点选不同斜率的空格", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.SHADOW_DANCER;
			Talent.initSubclassTalents(hero);
			for (int[] delta : new int[][]{{4, 1}, {-1, 4}, {-4, -2}, {1, -3}, {3, 3}, {0, -5}}) {
				int target = c(10 + delta[0], 10 + delta[1]);
				ShadowDancer.dashTo(hero, target);
				h.check(hero.pos == target, "落在点击的空格 " + h.cellStr(target));
				reset(hero);
			}
			ShadowDancer.dashTo(hero, c(18, 12));
			h.check(hero.pos == c(15, 11), "超出距离沿射线最多移动五格");
			reset(hero);
		});
		Rat first = Arena.dummy(h, c(14, 11));
		h.world("瞄准非八方向的敌人", () -> {
			ShadowDancer.dashTo(Dungeon.hero, first.pos);
			h.check(first.HP < first.HT && Dungeon.hero.pos == c(15, 11), "击中敌人后在射线上的下一格落地");
			reset(Dungeon.hero);
		});
		h.setTerrain(c(12, 11), Terrain.WALL);
		h.world("射线上的墙壁", () -> {
			int hp = first.HP;
			ShadowDancer.dashTo(Dungeon.hero, first.pos);
			h.check(first.HP == hp && Dungeon.hero.pos == c(11, 10), "斜线中途有墙，停在墙前且不伤墙后目标");
			reset(Dungeon.hero);
		});
		h.setTerrain(c(12, 11), Terrain.EMPTY);
		Rat second = Arena.dummy(h, c(17, 12));
		h.world("沿相同斜率续冲", () -> {
			Hero hero = Dungeon.hero;
			int hp = first.HP;
			hero.talents.get(2).put(Talent.SHADOW_RUSH, 1);
			ShadowDancer.dashTo(hero, first.pos);
			h.check(first.HP < hp && second.HP < second.HT && hero.pos == c(19, 12),
					"第一次移动五格，第二次沿原射线再走四格并命中第二名敌人");
		});
	}
}
