package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ShadowTablet;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.ShadowDoor;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoors;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ShadowRoom;
import rpdtest.H;
import rpdtest.Scenario;

public class ShadowTrail implements Scenario {

	public String describe() { return "借影窟的三步延迟、重新触碑、停步、读档和永久开门"; }

	private static ShadowDoor gate() {
		return (ShadowDoor)SpecialDoors.get(Dungeon.level, SideRooms.device(ShadowTablet.class).gate);
	}

	public void run(H h) {
		int tablet = SideRooms.visit(h, 4, ShadowRoom::onThisFloor, ShadowTablet.class);
		int plate = h.get(() -> gate().plate), cell = h.get(() -> gate().cell);
		int dir = Integer.signum(cell - plate), start = plate - 3*dir;
		h.placeHero(start);
		h.world("点亮房间观察影碑", () -> {
			Buff.affect(Dungeon.hero, Light.class, 200f);
			Dungeon.observe();
		});
		h.require(h.get(() -> gate().locked() && !Dungeon.level.passable[cell] && gate().shadow < 0), "铁门初始关闭");
		h.world("冲击波按压铁门", () -> Dungeon.level.pressCell(cell));
		h.check(h.get(() -> Dungeon.level.map[cell] == Terrain.DOOR && !Dungeon.level.passable[cell]), "冲击波不能替影子开门");
		SideRooms.open(h, tablet);
		h.chooseOption(1);
		h.waitReady();
		h.check(h.get(() -> gate().shadow < 0), "取消不留影");
		SideRooms.operate(h, tablet);
		h.check(h.get(() -> gate().shadow == start), "触碑后在脚下留影");
		h.walkTo(start+dir);
		h.walkTo(start);
		h.walkTo(start-dir);
		h.walkTo(start);
		h.check(h.get(() -> gate().shadow == start+dir), "走回原点，影子仍循旧路线");
		SideRooms.operate(h, tablet);
		h.check(h.get(() -> gate().shadow == start), "重新触碑清空足迹");
		for (int i = 1; i <= 3; i++) h.walkTo(start+i*dir);
		h.check(h.get(() -> gate().locked() && gate().shadow == start && Dungeon.hero.pos == plate), "英雄踩板不代替影子开门");
		h.rest(3);
		h.check(h.get(() -> gate().locked() && gate().shadow == start), "等待不推进脚步");
		h.world("相邻传送往返", () -> {
			h.require(ScrollOfTeleportation.teleportToLocation(Dungeon.hero, plate+dir, false), "传送到相邻格");
			h.require(ScrollOfTeleportation.teleportToLocation(Dungeon.hero, plate, false), "传送回踏板");
			h.check(gate().shadow == start, "邻格传送不算脚步");
		});
		h.walkTo(plate+dir);
		h.check(h.get(() -> gate().shadow == start+dir && Actor.findChar(start+dir) == null), "影子晚三步且不占格");
		h.saveAndReload();
		h.walkTo(plate+2*dir);
		h.check(h.get(() -> gate().locked() && gate().shadow == plate-dir && Dungeon.level.heroFOV[plate-dir]), "读档后第二步仍关门");
		SideRooms.overview(h, "trail", plate+dir);
		h.walkTo(plate+3*dir);
		h.check(h.get(() -> gate().unlocked && gate().shadow == plate && Dungeon.level.passable[cell]
				&& Dungeon.level.map[cell] == Terrain.OPEN_DOOR), "踏板后三步准时开门");
		SideRooms.overview(h, "open", plate+dir);
		h.walkTo(cell);
		h.walkTo(cell+dir);
		h.check(h.get(() -> Dungeon.level.map[cell] == Terrain.OPEN_DOOR && Dungeon.hero.pos == cell+dir), "走过铁门仍保持开启");
		h.saveAndReload();
		h.walkTo(cell-dir);
		h.check(h.get(() -> gate().unlocked && Dungeon.level.map[cell] == Terrain.OPEN_DOOR
				&& Dungeon.hero.pos == cell-dir), "开门后读档、反向穿门均不落锁");
	}
}
