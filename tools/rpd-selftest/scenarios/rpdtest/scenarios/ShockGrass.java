package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfShockBomb;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Camera;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ShockGrass implements Scenario {
	public String describe() { return "延迟震爆和元素风暴按实际爆区清除高草"; }

	@Override
	public void run(H h) {
		Arena.start(h);
		int center = Arena.c(14, 10);
		int edge = Arena.c(14, 8);
		int corner = Arena.c(16, 8);
		int far = Arena.c(17, 10);
		h.setTerrain(center, Terrain.HIGH_GRASS);
		h.setTerrain(edge, Terrain.FURROWED_GRASS);
		h.setTerrain(corner, Terrain.HIGH_GRASS);
		h.setTerrain(far, Terrain.FURROWED_GRASS);
		h.setTerrain(center + 1, Terrain.WATER);
		WandOfShockBomb wand = h.give(new WandOfShockBomb());
		h.zap(wand, center);
		h.check(tile(h, center) == Terrain.HIGH_GRASS && tile(h, edge) == Terrain.FURROWED_GRASS,
				"预警时不提前清草");
		h.saveAndReload();
		h.check(tile(h, center) == Terrain.HIGH_GRASS, "预警读档不提前清草");
		h.frames(25);
		h.world("查看预警范围", () -> Camera.main.snapTo(DungeonTilemap.tileCenterToWorld(center)));
		h.timeScale(1f);
		h.frames(3);
		h.screenshot("before-blast");
		h.rest(1);
		h.waitReady();
		h.check(tile(h, center) == Terrain.GRASS && tile(h, edge) == Terrain.GRASS,
				"爆心高草与圆形边缘的踩踏高草变成矮草");
		h.check(h.get(() -> !Dungeon.level.losBlocking[center] && !Dungeon.level.losBlocking[edge]),
				"同时更新遮挡标记");
		h.check(tile(h, corner) == Terrain.HIGH_GRASS && tile(h, far) == Terrain.FURROWED_GRASS,
				"五格圆形以外的角落和远处保留原状");
		h.check(tile(h, center + 1) == Terrain.WATER, "水面不变");
		h.frames(2);
		h.screenshot("shock-grass");
		h.world("元素风暴扩大爆区", () -> {
			WandOfShockBomb.ShockMageBombTracker tracker = new WandOfShockBomb.ShockMageBombTracker();
			tracker.setPos(center, 0);
			Reflect.call(tracker, "explode", new Class<?>[0]);
			h.check(Dungeon.level.map[corner] == Terrain.GRASS && Dungeon.level.map[far] == Terrain.GRASS,
					"七格圆形内的两种高草均清除");
		});
		h.frames(2);
		h.screenshot("storm-grass");
	}

	private static int tile(H h, int cell) {
		return h.get(() -> Dungeon.level.map[cell]);
	}
}
