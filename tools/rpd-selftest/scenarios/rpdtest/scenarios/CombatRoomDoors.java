package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.events.HeroActEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.HeroMoveEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoors;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.CombatRoom;
import com.watabou.utils.Bundle;

import java.lang.reflect.Field;
import java.util.ArrayList;

import rpdtest.H;
import rpdtest.Scenario;

public class CombatRoomDoors implements Scenario {
	@Override
	public String describe() { return "战斗房间进入、撤退和清怪后的门状态"; }

	private static int emptyArea(RegularLevel level) {
		for (int y = 2; y + 5 < level.height(); y++) {
			for (int x = 2; x + 5 < level.width(); x++) {
				boolean occupied = false;
				for (int row = y; row <= y + 4; row++) {
					for (int col = x; col <= x + 4; col++) {
						int cell = col + row * level.width();
						if (level.findMob(cell) != null || Actor.findChar(cell) != null
								|| SpecialDoors.get(level, cell) != null) occupied = true;
					}
				}
				if (!occupied) return x + y * level.width();
			}
		}
		throw new IllegalStateException("没有可用于验证战斗门的空区域");
	}

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "combat-door-regression");
		h.world("验证战斗房间门状态", () -> {
			try {
				RegularLevel level = (RegularLevel) Dungeon.level;
				CombatRoom room = new CombatRoom();
				int start = emptyArea(level);
				int x = start % level.width();
				int y = start / level.width();
				room.set(x, y, x + 4, y + 4);
				int door = start + 2;
				boolean oldPassable = level.passable[door];
				int inside = door + level.width();
				int oldTerrain = level.map[door];
				int oldPos = Dungeon.hero.pos;
				Field field = RegularLevel.class.getDeclaredField("rooms");
				field.setAccessible(true);
				@SuppressWarnings("unchecked") ArrayList<Room> rooms = (ArrayList<Room>) field.get(level);
				ArrayList<Room> oldRooms = new ArrayList<>(rooms);
				rooms.clear();
				rooms.add(room);
				Bundle saved = new Bundle();
				room.storeInBundle(saved);
				saved.put("door_cells", new int[]{door});
				room.restoreFromBundle(saved);
				Rat guard = new Rat();
				guard.pos = inside + level.width();
				level.mobs.add(guard);
				try {
					level.map[door] = Terrain.DOOR;
					room.onLevelLoad(level);
					h.check(!SpecialDoors.isBlocking(level, door), "进入前特殊门可通行");
					Dungeon.hero.pos = door;
					CombatRoom.onHeroMove(new HeroMoveEvent(Dungeon.hero, door - level.width(), door));
					CombatRoom.onHeroAct(new HeroActEvent(Dungeon.hero));
					h.check(!SpecialDoors.isBlocking(level, door), "停在门上不会锁门");
					CombatRoom.onHeroMove(new HeroMoveEvent(Dungeon.hero, door, door - level.width()));
					h.check(!SpecialDoors.isBlocking(level, door), "从门退回不会锁门");
					Dungeon.hero.pos = inside;
					CombatRoom.onHeroMove(new HeroMoveEvent(Dungeon.hero, door, inside));
					h.check(SpecialDoors.isBlocking(level, door), "进入房间后锁门");
					level.mobs.remove(guard);
					CombatRoom.onHeroAct(new HeroActEvent(Dungeon.hero));
					h.check(SpecialDoors.get(level, door) == null && level.passable[door], "清怪后恢复普通门");
					room.onLevelLoad(level);
					h.check(SpecialDoors.get(level, door) == null, "读档后不会恢复特殊门");

					level.mobs.add(guard);
					saved.put("guard_ids", new int[]{guard.id()});
					room.restoreFromBundle(saved);
					room.onLevelLoad(level);
					CombatRoom.onHeroMove(new HeroMoveEvent(Dungeon.hero, door, inside));
					h.check(SpecialDoors.isBlocking(level, door), "登记守卫在场时正常锁门");
					guard.pos = door - level.width();
					CombatRoom.onHeroAct(new HeroActEvent(Dungeon.hero));
					h.check(SpecialDoors.get(level, door) == null, "登记守卫离开房间后不会把英雄锁死");

					guard.pos = inside + level.width();
					room.restoreFromBundle(saved);
					room.onLevelLoad(level);
					CombatRoom.onHeroMove(new HeroMoveEvent(Dungeon.hero, door, inside));
					h.check(SpecialDoors.isBlocking(level, door), "未转化的守卫锁门");
					Buff.affect(guard, ScrollOfSirensSong.Enthralled.class);
					CombatRoom.onHeroAct(new HeroActEvent(Dungeon.hero));
					h.check(SpecialDoors.get(level, door) == null && level.passable[door],
							"最后一名守卫沉沦为友军后解除封锁");
					room.onLevelLoad(level);
					h.check(SpecialDoors.get(level, door) == null, "沉沦后再进楼层不会锁门");
				} finally {
					level.mobs.remove(guard);
					SpecialDoors.remove(level, door);
					level.map[door] = oldTerrain;
					level.passable[door] = oldPassable;
					Dungeon.hero.pos = oldPos;
					rooms.clear();
					rooms.addAll(oldRooms);
				}
			} catch (ReflectiveOperationException e) {
				throw new RuntimeException(e);
			}
		});
	}
}
