package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WaterValve;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SpillwayRoom;
import rpdtest.H;
import rpdtest.Scenario;

public class Spillway implements Scenario {

	public String describe() { return "漏水石槽的火带、开关阀、手动灭火与断点读档"; }

	private static boolean lit(int cell) {
		return Blob.volumeAt(cell, Fire.class) > 0;
	}

	public void run(H h) {
		int valve = SideRooms.visit(h, 0, SpillwayRoom::onThisFloor, WaterValve.class);
		int dir = h.get(() -> SideRooms.device(WaterValve.class).dir);
		int edge = valve + h.get(() -> Dungeon.level.width());
		int near = edge + dir, far = edge + 5 * dir, chest = edge + 7 * dir;
		h.placeHero(edge);
		h.world("观察石槽", Dungeon::observe);
		h.rest(6);
		h.check(h.get(() -> lit(near) && lit(far) && !lit(edge) && Dungeon.hero.buff(Burning.class) == null),
				"火带保持，岸上安全");
		SideRooms.overview(h, "room");
		SideRooms.open(h, valve);
		h.screenshot("valve");
		float before = h.now();
		h.chooseOption(1);
		h.frames(5);
		h.check(h.now() == before && h.get(() -> lit(far)), "取消不动水火");
		SideRooms.operate(h, valve);
		h.check(h.now() == before + 1 && h.get(() -> Dungeon.level.water[far] && !lit(far) && lit(far-dir)),
				"第一回合只灭远端一格");
		h.rest(1);
		SideRooms.operate(h, valve);
		h.world("手动灭火", () -> Fire.extinguish(near));
		h.rest(3);
		h.saveAndReload();
		h.rest(1);
		h.check(h.get(() -> !lit(near) && lit(near + dir) && lit(near + 2 * dir)
				&& !lit(far-dir) && Dungeon.level.water[far-dir]), "关阀停止，手动灭火后不复燃");
		SideRooms.overview(h, "closed");
		h.world("一口气熄灭余火", () -> {
			Fire.extinguish(near + dir);
			Fire.extinguish(near + 2 * dir);
		});
		h.saveAndReload();
		h.rest(1);
		h.check(h.get(() -> !lit(near + dir) && !lit(near + 2 * dir)), "整条火带被扑灭后，空火场读档安全");
		SideRooms.operate(h, valve);
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.level.water[near + 2 * dir] && !Dungeon.level.water[near + dir]), "开阀进度读档保留");
		h.rest(2);
		h.check(h.get(() -> Dungeon.level.water[near] && Dungeon.level.water[near+dir] && !lit(near+dir)),
				"断点接续到脚边");
		SideRooms.overview(h, "clear");
		h.walkTo(chest-dir);
		SideRooms.overview(h, "chest");
		h.check(h.get(() -> Dungeon.hero.pos == chest-dir && Dungeon.hero.buff(Burning.class) == null
				&& Dungeon.level.heaps.get(chest).type == Heap.Type.CHEST
				&& Dungeon.level.heaps.get(chest).peek() instanceof Potion), "通过水槽到达药剂箱");
	}
}
