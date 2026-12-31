package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.FloodGate;
import com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlink;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.FloodWellRoom;
import rpdtest.H;
import rpdtest.Scenario;

public class FloodWell implements Scenario {
	public String describe() { return "泄洪井的拦截、追赶、混堆与坠落"; }

	public static class Listener extends Rat {
		int heard = -1;
		@Override public void beckon(int cell) {
			heard = cell;
			super.beckon(cell);
		}
	}

	private int pos, dir, upper, lower;
	private void start(H h) {
		if (pos == 0) {
			pos = SideRooms.visit(h, 0, FloodWellRoom::onThisFloor, FloodGate.class);
		} else {
			int floor = h.get(() -> Dungeon.depth);
			h.gotoLevel(1, null);
			h.gotoLevel(floor, null);
			pos = h.get(() -> SideRooms.device(FloodGate.class).pos);
		}
		dir = h.get(() -> SideRooms.device(FloodGate.class).dir);
		int width = h.get(() -> Dungeon.level.width());
		upper = pos - 6 * dir - width;
		lower = pos - 6 * dir + width;
		h.placeHero(upper);
		h.world("观察水道", Dungeon::observe);
		h.require(h.get(() -> count(upper, StoneOfBlink.class) == 1 && count(lower, EnergyCrystal.class) == 1),
				"两条水道各一份物资");
	}

	private static int count(int cell, Class<? extends Item> type) {
		Heap heap = Dungeon.level.heaps.get(cell);
		if (heap == null) return 0;
		return heap.items.stream().filter(type::isInstance).mapToInt(Item::quantity).sum();
	}

	public void run(H h) {
		start(h);
		SideRooms.overview(h, "channels");
		h.placeHero(pos-dir);
		SideRooms.open(h, pos);
		h.screenshot("lever");
		float now = h.now();
		h.chooseOption(1);
		h.frames(4);
		h.check(h.now() == now, "取消不耗时");
		Listener rat = h.spawn(new Listener(), pos-5*dir);
		SideRooms.operate(h, pos);
		h.check(h.now() == now + 3, "提前放栅耗时三回合");
		h.check(rat.heard == pos, "响声引来附近的怪物");
		h.saveAndReload();
		h.placeHero(upper);
		h.tap(upper);
		h.rest(8);
		h.check(h.get(() -> count(upper, StoneOfBlink.class) == 0 && count(lower, EnergyCrystal.class) == 1),
				"提前放下后不会漂移");
		SideRooms.overview(h, "grate");

		start(h);
		h.tap(upper);
		h.require(h.get(() -> count(upper, StoneOfBlink.class) == 0 && count(lower, EnergyCrystal.class) == 1),
				"取第一件后启动水流");
		h.walkTo(pos-5*dir);
		h.check(h.get(() -> count(lower+dir, EnergyCrystal.class) == 1), "第一步朝井口漂一格");
		h.walkTo(lower + 2 * dir);
		h.check(h.get(() -> count(Dungeon.hero.pos, EnergyCrystal.class) == 1), "抄近路追上物品");
		int energy = h.get(() -> Dungeon.energy);
		h.tap(lower + 2 * dir);
		h.check(h.get(() -> Dungeon.energy == energy + 1), "捡起追上的水晶");

		start(h);
		h.world("加入同类与异类物品", () -> {
			Dungeon.level.drop(new EnergyCrystal(2), lower);
			Dungeon.level.drop(new Gold(7), lower);
			Dungeon.level.drop(new Gold(5), lower + dir);
		});
		h.saveAndReload();
		h.tap(upper);
		h.rest(1);
		h.check(h.get(() -> count(lower, EnergyCrystal.class) == 2 && count(lower, Gold.class) == 7
				&& count(lower+dir, EnergyCrystal.class) == 1 && count(lower+dir, Gold.class) == 5),
				"只移动原物资，保留玩家同堆物品");
		h.saveAndReload();
		h.placeHero(pos - dir);
		SideRooms.operate(h, pos);
		h.rest(4);
		h.check(h.get(() -> count(lower+dir, Gold.class) == 5 && count(lower+4*dir, EnergyCrystal.class) == 1),
				"漂流读档后再放栅，三回合内继续移动");
		SideRooms.overview(h, "stop");

		start(h);
		h.placeHero(lower);
		h.tap(lower);
		h.world("已拿走的格子补回同类物品", () -> Dungeon.level.drop(new EnergyCrystal(1), lower));
		h.saveAndReload();
		h.rest(7);
		h.check(h.get(() -> count(lower, EnergyCrystal.class) == 1
				&& Dungeon.droppedItems.get(Dungeon.depth+1) != null
				&& Dungeon.droppedItems.get(Dungeon.depth+1).stream().filter(StoneOfBlink.class::isInstance).count() == 1),
				"原符石坠井一次，补放的水晶不漂移");
	}
}
