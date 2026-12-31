package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlagValve;
import com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import rpdtest.H;
import rpdtest.Scenario;

public class SlagFire implements Scenario {
	public String describe() { return "炉渣分拣台预警、读档、喷火和单次奖励"; }

	private void open(H h, int cell) {
		h.input("点击分拣台", () -> GameScene.handleCell(cell));
		h.frames(10);
		h.require(h.findWindow(WndOptions.class) != null, "可选阀门");
	}

	public void run(H h) {
		Arena.start(h);
		int valve = Arena.c(10, 9), start = Arena.c(10, 10), end = start + SlagValve.LENGTH;
		h.spawn(new SlagValve(), valve);
		h.fillTerrain(12, 10, 12, 10, Terrain.WATER);
		h.fillTerrain(14, 10, 14, 10, Terrain.WALL);
		open(h, valve);
		h.screenshot("valve");
		float before = h.now();
		h.chooseOption(1);
		h.frames(5);
		h.check(h.now() == before, "取消不耗时间");
		open(h, valve);
		h.chooseOption(0);
		h.waitReady();
		h.frames(6);
		h.screenshot("warning");
		h.check(h.now() == before + 1 && h.get(() -> Actor.findChar(valve) instanceof SlagValve
				&& Blob.volumeAt(start, Fire.class) == 0 && Dungeon.level.heaps.get(end) == null), "开阀仅预警");
		h.saveAndReload();
		h.frames(12);
		h.screenshot("restored");
		h.check(h.get(() -> Actor.findChar(valve) != null && Actor.findChar(valve).cooldown() == 1), "读档仍有一回合");
		h.rest(1);
		h.frames(6);
		h.screenshot("fire");
		h.check(h.get(() -> Dungeon.hero.buff(Burning.class) != null && Blob.volumeAt(start + 1, Fire.class) > 0
				&& Blob.volumeAt(start + 2, Fire.class) == 0 && Blob.volumeAt(start + 3, Fire.class) > 0
				&& Blob.volumeAt(start + 4, Fire.class) == 0), "立即点燃，跳过水和实墙");
		h.saveAndReload();
		h.check(h.get(() -> Actor.findChar(valve) == null && Dungeon.level.heaps.get(end).peek() instanceof EnergyCrystal
				&& Dungeon.level.heaps.get(end).peek().quantity() == 2), "读档机关移除，奖励一份");
	}
}
