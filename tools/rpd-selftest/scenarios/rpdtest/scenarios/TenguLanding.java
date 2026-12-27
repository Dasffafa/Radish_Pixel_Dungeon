package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.HashSet;

public class TenguLanding implements Scenario {
	public String describe() { return "天狗开场优先空位，羊群封住九格时仍可开战，不清除普通角色"; }

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "FLOCKNINE");
		h.setHeroHP(500, 500);
		h.gotoLevel(12, PrisonBossLevel.class);
		PrisonBossLevel level = (PrisonBossLevel) Dungeon.level;
		int center = level.pointToCell(Reflect.<Point>getStatic(PrisonBossLevel.class, "tenguCellCenter"));
		h.placeHero(center - 3 * level.width());
		h.world("封住天狗出生点和相邻八格", () -> {
			Rat middle = new Rat();
			middle.pos = center;
			middle.state = middle.PASSIVE;
			GameScene.add(middle);
			for (int d : PathFinder.NEIGHBOURS8) {
				Rat neighbor = new Rat();
				neighbor.pos = center + d;
				neighbor.state = neighbor.PASSIVE;
				GameScene.add(neighbor);
			}
			level.occupyCell(Dungeon.hero);
			h.check(!level.locked && Actor.findChar(center) == middle, "没有空位时不能挤掉普通单位");
			middle.destroy();
			middle.sprite.killAndErase();
			Sheep sheep = new Sheep();
			sheep.lifespan = 50;
			sheep.pos = center;
			GameScene.add(sheep);
			level.occupyCell(Dungeon.hero);
			h.check(level.locked && Actor.findChar(center) instanceof Tengu
					&& !level.mobs.contains(sheep), "羊挡住唯一落点时由天狗占据该格");
			HashSet<Integer> cells = new HashSet<>();
			int rats = 0;
			for (Mob mob : level.mobs) {
				h.require(cells.add(mob.pos), "角色没有重叠 " + mob.pos);
				if (mob instanceof Rat) rats++;
			}
			h.check(rats == 8, "周围的八个单位仍在");
		});
		h.frames(12);
		h.screenshot("landing");
	}
}
