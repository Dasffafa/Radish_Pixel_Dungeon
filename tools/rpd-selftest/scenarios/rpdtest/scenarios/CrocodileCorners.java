package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.PathFinder;
import rpdtest.H;
import rpdtest.Scenario;

public class CrocodileCorners implements Scenario {
	public String describe() { return "对角水面连接及局部退水刷新"; }

	public void run(H h) {
		int step = CrocodileDive.pool(h);
		int center = h.heroPos() - 2 * step;
		int w = h.get(() -> Dungeon.level.width());
		h.world("十字陆地和四角水面", () -> {
			for (int y = -2; y <= 2; y++) for (int x = -1; x <= 1; x++) {
				Level.set(center + y*w + x, Math.abs(y) == Math.abs(x) ? Terrain.WATER : Terrain.EMPTY);
			}
			Dungeon.observe();
			GameScene.updateMap();
		});
		h.frames(6);
		h.screenshot("four");
		h.world("连接只影响显示", () -> {
			for (int d : PathFinder.CIRCLE4) h.check(!Dungeon.level.water[center+d], "相邻陆地不变");
			for (int d : new int[]{-w-1, -w+1, w-1, w+1}) {
				h.check(Dungeon.level.water[center+d], "斜角水格保留");
				Level.set(center+d, Terrain.EMPTY);
				GameScene.updateMap(center+d);
			}
		});
		h.frames(6);
		h.screenshot("single");
	}
}
