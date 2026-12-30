package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Jailer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ShopRoom;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class ShopPatrol implements Scenario {
	public String describe() { return "商店不作为游荡目标，巡警避开商店前的入口房，其他楼层保留原路线"; }

	private void destinations(H h, boolean shop) {
		h.world("抽查两类游荡目标", () -> {
			RegularLevel level = (RegularLevel) Dungeon.level;
			Room entrance = level.room(level.entrance());
			boolean hasShop = false;
			for (Room room : level.rooms()) {
				if (room instanceof ShopRoom) {
					hasShop = true;
					h.check(!room.charPlaceablePoints(level).isEmpty(), "不影响传送落点列表");
				}
			}
			h.require(entrance != null && shop == hasShop, "正确的入口和商店");
			for (Mob mob : new Mob[]{new Jailer(), new Skeleton()}) {
				int shops = 0, spawn = 0, other = 0;
				Random.pushGenerator(7878);
				try {
					for (int n = 0; n < 512; n++) {
						int cell = level.randomDestination(mob);
						if (cell < 0) continue;
						Room room = level.room(cell);
						if (room instanceof ShopRoom) shops++;
						else if (room == entrance) spawn++;
						else other++;
					}
				} finally {
					Random.popGenerator();
				}
				String label = Dungeon.layout + " " + Dungeon.depth + " " + mob.name();
				h.note(label + " 商店 " + shops + " 入口 " + spawn + " 其他 " + other);
				h.check(shops == 0, label + " 不去商店");
				h.check((mob instanceof Jailer && shop) ? spawn == 0 : spawn > 0, label + " 仅商店层巡警避开入口");
				h.check(other > 0, label + " 其他目标正常");
			}
		});
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "RPDTEST");
		for (FloorLayout layout : new FloorLayout[]{FloorLayout.EXPANDED, FloorLayout.CLASSIC}) {
			h.world("楼层方案", () -> Dungeon.layout = layout);
			h.gotoLevel(layout.at(6), null);
			destinations(h, true);
			h.saveAndReload();
			destinations(h, true);
			h.gotoLevel(layout.at(7), null);
			destinations(h, false);
		}
	}
}
