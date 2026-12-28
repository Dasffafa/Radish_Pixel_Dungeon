package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Web;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialStairs;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.SewerPainter;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MossExitRoomInMain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Scenario;

import java.util.ArrayList;

public class MossLanding implements Scenario {
	public String describe() { return "苔藓单向出口避开铺草、积水和陷阱，旧档更新通行及视野"; }

	private static class Coverage extends SewerPainter {
		void test(H h, RegularLevel level, int cell) {
			ArrayList<Room> rooms = new ArrayList<>();
			Room room = level.room(cell);
			h.require(room instanceof MossExitRoomInMain, "找到主线的苔藓出口房");
			rooms.add(room);
			// 在真实房间内把两种覆盖率分别拉满，避免测试依赖地图恰好刷草。
			int base = level.map[cell];
			setGrass(1, 0);
			paintGrass(level, rooms);
			h.check(level.map[cell] == Terrain.CUSTOM_DECO_EMPTY, "铺草后仍是专用地面，实际 " + level.map[cell]);
			level.map[cell] = base;
			setWater(1, 0);
			paintWater(level, rooms);
			h.check(level.map[cell] == Terrain.CUSTOM_DECO_EMPTY, "铺水后仍是专用地面，实际 " + level.map[cell]);
		}
	}

	private static void check(H h, int cell) {
		h.world("检查出口", () -> {
			Level level = Dungeon.level;
			LevelTransition t = level.requireTransition(Dungeon.mossRoute.exitLink);
			h.check(t.cell() == cell && SpecialStairs.of(level, t).oneWay
					&& t.direction == LevelTransition.Direction.UP, "保留单向出口及其位置");
			h.check(level.map[cell] == Terrain.CUSTOM_DECO_EMPTY && level.passable[cell]
					&& !level.losBlocking[cell] && !level.flamable[cell] && !level.water[cell]
					&& !level.secret[cell] && level.traps.get(cell) == null, "楼梯无草、水、残留遮挡和陷阱");
		});
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, Arena.SEED);
		h.gotoLevel(Dungeon.mossRoute.exit, null);
		int cell = h.get(() -> Dungeon.level.requireTransition(Dungeon.mossRoute.exitLink).cell());
		check(h, cell);
		h.world("正常生成及构造旧档高草", () -> {
			new Coverage().test(h, (RegularLevel) Dungeon.level, cell);
			Level.set(cell, Terrain.HIGH_GRASS);
		});
		h.saveAndReload();
		check(h, cell);
		h.world("构造旧档暗陷阱", () -> {
			Level.set(cell, Terrain.SECRET_TRAP);
			Dungeon.level.setTrap(new WornDartTrap().hide(), cell);
		});
		h.saveAndReload();
		check(h, cell);
		h.world("楼梯地形已修复，在其上织网", () -> GameScene.add(Blob.seed(cell, 30, Web.class)));
		h.saveAndReload();
		h.check(h.get(() -> Blob.volumeAt(cell, Web.class) > 0 && Dungeon.level.solid[cell]
				&& Dungeon.level.flamable[cell]), "读取正常楼梯时保留蛛网的阻挡与可燃属性");
	}
}
