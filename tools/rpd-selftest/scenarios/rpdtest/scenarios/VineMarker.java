package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.SceneDetails;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class VineMarker implements Scenario {
	public String describe() { return "仅实际设陷阱的枯草显示藤蔓"; }

	public void run(H h) {
		Arena.start(h);
		h.fillTerrain(8, 9, 12, 9, Terrain.FURROWED_GRASS);
		int cell = Arena.c(10, 9);
		h.world("放置藤蔓", () -> {
			Dungeon.plantVineTrap(cell);
			SceneDetails fx = GameScene.details();
			Reflect.call(fx, "scan", new Class<?>[0]);
			h.check((int)Reflect.get(fx, "vineCount") == 1, "五格枯草只有一格带标记");
			h.check(Reflect.<int[]>get(fx, "vines")[0] == cell, "标记位置正确");
		});
		h.frames(30);
		h.screenshot("vine-marker");
		h.world("移除", () -> {
			Dungeon.level.heroFOV[cell] = false;
			SceneDetails fx = GameScene.details();
			h.check(!Reflect.<Boolean>call(fx, "hasVine", new Class<?>[]{int.class}, cell), "离开视野立即隐藏");
			Dungeon.level.heroFOV[cell] = true;
			Dungeon.level.plants.get(cell).wither();
			h.check(!Reflect.<Boolean>call(fx, "hasVine", new Class<?>[]{int.class}, cell), "藤蔓消失立即隐藏");
		});
	}
}
