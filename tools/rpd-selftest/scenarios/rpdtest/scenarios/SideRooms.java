package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.RoomDevice;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Camera;
import rpdtest.H;
import java.util.function.BooleanSupplier;

final class SideRooms {

	static <T extends RoomDevice> T device(Class<T> type) {
		return Dungeon.level.mobs.stream().filter(type::isInstance).map(type::cast).findFirst().orElse(null);
	}

	static int visit(H h, int region, BooleanSupplier selected, Class<? extends RoomDevice> type) {
		visitFloor(h, region, selected);
		h.require(h.get(() -> device(type) != null), "自然生成机关 " + type.getSimpleName());
		return h.get(() -> device(type).pos);
	}

	static void visitFloor(H h, int region, BooleanSupplier selected) {
		h.newGame(HeroClasses.WARRIOR, Arena.SEED);
		h.setHeroHP(400, 400);
		int floor = h.get(() -> {
			int before = Dungeon.depth;
			try {
				for (int i = 2; i < Dungeon.layout.stride; i++) {
					Dungeon.depth = region * Dungeon.layout.stride + i;
					if (selected.getAsBoolean()) return Dungeon.depth;
				}
				return -1;
			} finally {
				Dungeon.depth = before;
			}
		});
		h.require(floor > 0, "找到目标房间楼层");
		h.gotoLevel(floor, null);
	}

	static int regenerate(H h, Class<? extends RoomDevice> type) {
		int floor = h.get(() -> Dungeon.depth);
		h.gotoLevel(1, null);
		h.gotoLevel(floor, null);
		h.require(h.get(() -> device(type) != null), "重新生成同一楼层的目标机关");
		return h.get(() -> device(type).pos);
	}

	static void open(H h, int cell) {
		h.input("点击机关", () -> GameScene.handleCell(cell));
		h.frames(10);
		h.require(h.findWindow(WndOptions.class) != null, "出现机关选项");
	}

	static void operate(H h, int cell) {
		open(h, cell);
		h.chooseOption(0);
		h.waitReady();
	}

	static void overview(H h, String name) {
		overview(h, name, -1);
	}

	static void overview(H h, String name, int center) {
		h.world("观察房间", () -> {
			Dungeon.observe();
			Camera.main.zoom(1.25f);
			Camera.main.snapTo(center < 0 ? Dungeon.hero.sprite.center() : DungeonTilemap.tileCenterToWorld(center));
		});
		h.frames(20);
		h.screenshot(name);
	}
}
