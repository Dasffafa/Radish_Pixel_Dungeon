package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.journal.Journal;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SeedPoolRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.BaitBayRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ArchiveRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.StonePressRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SlagRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ClockHallRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.LostPropertyRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.RollCallRoom;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.LostProperty;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.RollBell;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.EchoGalleryRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.BalanceRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SearchlightRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.FloodWellRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SpillwayRoom;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.EchoStone;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.DimAltarRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.FrayingBridgeRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ShadowRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.BrazierRoom;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ShadowTablet;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ReturnBrazier;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.RegionalSideRoom;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DimAltar;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.BridgeSign;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ArchiveDesk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.StonePress;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlagValve;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ClockHand;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.RoomDevice;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SeedSluice;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.FishFeeder;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.RegionalLayoutRoom;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;
import com.watabou.utils.Bundle;
import com.watabou.utils.Point;
import rpdtest.H;
import rpdtest.Scenario;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

public class RegionalLayouts implements Scenario {

	public String describe() { return "五区固定地形、两套楼层、普通房配额与门内通路"; }

	public void run(H h) {
		h.get(() -> {
			Badges.loadGlobal();
			Journal.loadGlobal();
			GamesInProgress.curSlot = 1;
			GamesInProgress.selectedClass = HeroClasses.WARRIOR;
			Dungeon.daily = Dungeon.dailyReplay = false;
			SPDSettings.challenges(0);
			for (FloorLayout layout : FloorLayout.values()) {
				SPDSettings.customSeed(DungeonSeed.convertToCode(451763));
				Dungeon.init();
				Dungeon.layout = layout;
				Set<Integer> seen = new HashSet<>();
				int wells = 0, troughs = 0, shadows = 0, braziers = 0;
				int bells = 0, bays = 0, valves = 0, clocks = 0, presses = 0, pools = 0, desks = 0, altars = 0, bridges = 0, galleries = 0, counters = 0;
				for (int d = 1; d <= layout.last; d++) {
					Dungeon.depth = d;
					if (layout.boss(d) || d == layout.last) {
						h.check(RegionalLayoutRoom.forFloor() == null, "首领层和终点不加地形 " + d);
						continue;
					}
					RegularLevel level = (RegularLevel) Dungeon.newLevel();
					int count = 0;
					if (ShadowRoom.onThisFloor()) {
						shadows++;
						h.check(layout.region(d) == 4 && !layout.first(d)
								&& level.rooms().stream().filter(ShadowRoom.class::isInstance).count() == 1
								&& level.mobs.stream().filter(ShadowTablet.class::isInstance).count() == 1, "借影窟与影碑 " + d);
					}
					if (BrazierRoom.onThisFloor()) {
						braziers++;
						h.check(layout.region(d) == 4 && !layout.first(d)
								&& level.rooms().stream().filter(BrazierRoom.class::isInstance).count() == 1
								&& level.mobs.stream().filter(ReturnBrazier.class::isInstance).count() == 1
								&& level.mobs.stream().filter(ReturnBrazier.Cord.class::isInstance).count() == 1, "火盆与引火绳 " + d);
					}
					if (FrayingBridgeRoom.onThisFloor()) {
						bridges++;
						h.check(layout.region(d) == 4 && !layout.first(d) && !DimAltarRoom.onThisFloor()
								&& level.rooms().stream().filter(FrayingBridgeRoom.class::isInstance).count() == 1
								&& level.mobs.stream().filter(BridgeSign.class::isInstance).count() == 1, "栈道独立楼层 " + d);
					}
					if (DimAltarRoom.onThisFloor()) {
						altars++;
						h.check(layout.region(d) == 4 && !layout.first(d)
								&& level.rooms().stream().filter(DimAltarRoom.class::isInstance).count() == 1
								&& level.mobs.stream().filter(DimAltar.class::isInstance).count() == 1, "地狱唯一噬光供桌 " + d);
					}
					if (EchoGalleryRoom.onThisFloor()) {
						galleries++;
						h.check(layout.region(d) == 2 && !layout.first(d)
								&& level.rooms().stream().filter(EchoGalleryRoom.class::isInstance).count() == 1
								&& level.mobs.stream().filter(EchoStone.class::isInstance).count() == 1
								&& level.mobs.stream().filter(EchoStone.Vein.class::isInstance).count() == 3
								&& level.mobs.stream().filter(m -> m instanceof EchoStone.Vein && ((EchoStone.Vein)m).rich).count() == 1,
								"听石廊三处矿脉，仅一处有水晶 " + d);
					}
					if (BalanceRoom.onThisFloor()) {
						h.check(level.rooms().stream().filter(BalanceRoom.class::isInstance).count() == 1, "跷板牢门 " + d);
					}
					if (SearchlightRoom.onThisFloor()) {
						h.check(level.rooms().stream().filter(SearchlightRoom.class::isInstance).count() == 1, "追光囚室 " + d);
					}
					if (RollCallRoom.onThisFloor()) {
						bells++;
						h.check(layout.region(d) == 1 && !layout.first(d) && !LostPropertyRoom.onThisFloor()
								&& level.rooms().stream().filter(RollCallRoom.class::isInstance).count() == 1
								&& level.mobs.stream().filter(RollBell.class::isInstance).count() == 1, "点名铃独立楼层 " + d);
					}
					if (LostPropertyRoom.onThisFloor()) {
						counters++;
						h.check(layout.region(d) == 1 && !layout.first(d)
								&& level.rooms().stream().filter(LostPropertyRoom.class::isInstance).count() == 1
								&& level.mobs.stream().filter(LostProperty.class::isInstance).count() == 1, "监狱唯一失物窗口 " + d);
					}
					if (ClockHallRoom.onThisFloor()) {
						clocks++;
						h.check(layout.region(d) == 3 && !layout.first(d) && !ArchiveRoom.onThisFloor()
								&& !StonePressRoom.onThisFloor() && !SlagRoom.onThisFloor()
								&& level.rooms().stream().filter(ClockHallRoom.class::isInstance).count() == 1
								&& level.mobs.stream().filter(ClockHand.class::isInstance).count() == 1, "钟廊独立楼层 " + d);
					}
					if (SlagRoom.onThisFloor()) {
						valves++;
						h.check(layout.region(d) == 3 && !layout.first(d) && !ArchiveRoom.onThisFloor()
								&& !StonePressRoom.onThisFloor()
								&& level.rooms().stream().filter(SlagRoom.class::isInstance).count() == 1
								&& level.mobs.stream().filter(SlagValve.class::isInstance).count() == 1, "分拣台独立楼层 " + d);
					}
					if (StonePressRoom.onThisFloor()) {
						presses++;
						h.check(layout.region(d) == 3 && !layout.first(d) && !ArchiveRoom.onThisFloor()
								&& level.rooms().stream().filter(StonePressRoom.class::isInstance).count() == 1
								&& level.mobs.stream().filter(StonePress.class::isInstance).count() == 1, "工坊与阅卷台错层 " + d);
					}
					if (ArchiveRoom.onThisFloor()) {
						desks++;
						h.check(layout.region(d) == 3 && !layout.first(d)
								&& level.rooms().stream().filter(ArchiveRoom.class::isInstance).count() == 1
								&& level.mobs.stream().filter(ArchiveDesk.class::isInstance).count() == 1, "城邦唯一阅卷台 " + d);
					}
					if (SpillwayRoom.onThisFloor()) {
						troughs++;
						h.check(layout.region(d) == 0 && !layout.first(d)
								&& level.rooms().stream().filter(SpillwayRoom.class::isInstance).count() == 1, "漏水石槽 " + d);
					}
					if (FloodWellRoom.onThisFloor()) {
						wells++;
						h.check(layout.region(d) == 0 && !layout.first(d)
								&& level.rooms().stream().filter(FloodWellRoom.class::isInstance).count() == 1, "泄洪井 " + d);
					}
					if (BaitBayRoom.onThisFloor()) {
						bays++;
						h.check(layout.region(d) == 0 && !layout.first(d) && !SeedPoolRoom.onThisFloor()
								&& level.rooms().stream().filter(BaitBayRoom.class::isInstance).count() == 1
								&& level.mobs.stream().filter(FishFeeder.class::isInstance).count() == 1, "诱饵湾独立楼层 " + d);
					}
					if (SeedPoolRoom.onThisFloor()) {
						pools++;
						h.check(d > 1 && d < layout.stride
								&& level.rooms().stream().filter(SeedPoolRoom.class::isInstance).count() == 1
								&& level.mobs.stream().filter(SeedSluice.class::isInstance).count() == 1, "主线下水道唯一分流闸 " + d);
					}
					for (Room room : level.rooms()) {
						if (room instanceof RegionalSideRoom) {
							h.check(room.connected.size() == 1 && connected(level, room, null), "支路单门且机关旁可达 " + d);
						}
						if (!(room instanceof RegionalLayoutRoom)) continue;
						count++;
						Bundle saved = new Bundle();
						room.storeInBundle(saved);
						int plan = saved.getInt("plan");
						h.check(plan / 2 == layout.region(d) && seen.add(plan), "区域匹配且没有重复 " + d);
						RegionalLayoutRoom loaded = new RegionalLayoutRoom();
						loaded.restoreFromBundle(saved);
						h.check(loaded.sizeFactor() == 2 && loaded.width() == loaded.minWidth()
								&& loaded.height() == loaded.minHeight(), "读档保留朝向和大型房间配额");
						if (layout.region(d) == 2) {
							int stones = 0;
							for (int x : new int[]{room.left + 1, room.right - 1}) {
								for (int y : new int[]{room.top + 1, room.bottom - 1}) {
									int tile = level.map[x + y * level.width()];
									if (tile == Terrain.STATUE) stones++;
									h.check((Terrain.flags[tile] & Terrain.SOLID) == 0 || tile == Terrain.STATUE,
											"洞穴装饰不改写固定地形的内角 " + d);
								}
							}
							h.check(stones == (plan == 5 ? 2 : 0), "保留石笋泉眼的两根对角石笋");
						}
						h.check(connected(level, room, loaded), "所有入口与落脚点四向可达 " + layout + " " + d);
					}
					h.check(count <= 1, "每层最多一间 " + d);
					h.check(level.rooms().stream().filter(RegionalSideRoom.class::isInstance).count() <= 1,
							"机关错层 " + d);
				}
				h.check(galleries == 1, "每局一次听石廊 " + layout);
				h.check(counters == 1, "每局一次失物窗口 " + layout);
				h.check(shadows <= 1 && braziers <= 1 && shadows + braziers == layout.stride - 4, "地狱后两种机关按布局分配 " + layout);
				h.check(bridges == 1, "每局一次剥落栈道 " + layout);
				h.check(altars == 1, "每局一次噬光供桌 " + layout);
				h.check(bells == 1, "每局一次夜间点名 " + layout);
				h.check(wells <= 1 && troughs <= 1 && wells + troughs == layout.stride - 4, "下水道后两种机关按布局分配 " + layout);
				h.check(bays == 1, "每局一次诱饵湾 " + layout);
				h.check(valves <= 1 && clocks <= 1 && valves + clocks == layout.stride - 4, "城邦后两种机关按布局分配 " + layout);
				h.check(presses == 1, "每局一次铸印工坊 " + layout);
				h.check(desks == 1, "每局一次阅卷台 " + layout);
				h.check(pools == 1, "每局一次淘种池 " + layout);
				h.check(seen.size() == 10, "每区两种地形均能生成 " + layout);
				Dungeon.depth = 1;
				Dungeon.branchId = Branches.VAULT;
				h.check(RegionalLayoutRoom.forFloor() == null, "不进入支线");
				for (int d = 2; d < layout.stride; d++) {
					Dungeon.depth = d;
					h.check(!BaitBayRoom.onThisFloor() && !SeedPoolRoom.onThisFloor() && !FloodWellRoom.onThisFloor() && !SpillwayRoom.onThisFloor(), "支线不加淘种池 " + d);
					Dungeon.depth += layout.stride;
					h.check(!RollCallRoom.onThisFloor() && !LostPropertyRoom.onThisFloor(), "支线不加失物窗口 " + d);
					Dungeon.depth += layout.stride;
					h.check(!EchoGalleryRoom.onThisFloor(), "支线不加听石廊 " + d);
					Dungeon.depth += layout.stride;
					h.check(!ClockHallRoom.onThisFloor() && !SlagRoom.onThisFloor() && !StonePressRoom.onThisFloor() && !ArchiveRoom.onThisFloor(), "支线不加城邦机关 " + d);
					Dungeon.depth += layout.stride;
					h.check(!FrayingBridgeRoom.onThisFloor() && !DimAltarRoom.onThisFloor()
							&& !ShadowRoom.onThisFloor() && !BrazierRoom.onThisFloor(), "支线不加地狱机关 " + d);
				}
				Dungeon.branchId = Branches.MAIN;
			}
			return null;
		});
	}

	private boolean connected(Level level, Room room, RegionalLayoutRoom loaded) {
		if (room.connected.isEmpty()) return false;
		Set<Integer> floor = new HashSet<>();
		for (int x = room.left + 1; x < room.right; x++) {
			for (int y = room.top + 1; y < room.bottom; y++) {
				int p = x + y * level.width();
				if ((Terrain.flags[level.map[p]] & Terrain.PASSABLE) != 0) floor.add(p);
			}
		}
		if (room instanceof RegionalSideRoom) {
			for (Mob mob : level.mobs) {
				if (mob instanceof RoomDevice) floor.remove(mob.pos);
			}
		}
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		for (Room.Door door : room.connected.values()) {
			if (loaded != null && !loaded.canConnect(door)) return false;
			Point inside = room.pointInside(door, 1);
			int entry = level.pointToCell(inside);
			if (!floor.contains(entry)) return false;
			if (queue.isEmpty()) queue.add(entry);
		}
		int[] offsets = {1, -1, level.width(), -level.width()};
		while (!queue.isEmpty()) {
			int here = queue.remove();
			if (floor.remove(here)) {
				for (int offset : offsets) if (floor.contains(here + offset)) queue.add(here + offset);
			}
		}
		return floor.isEmpty();
	}
}
