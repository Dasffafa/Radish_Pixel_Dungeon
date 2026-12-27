package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.PathFinder;
import rpdtest.H;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class DragonStones implements Scenario {
	public String describe() { return "巨龙落石可覆盖浅水，避开角色、物品、楼梯和最后的退路"; }

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "DRAGONRSH");
		h.give(new Pickaxe());
		h.gotoLevel(18, DragonBossLevel.class);
		int c = h.get(() -> find(CaveDragon.class).pos);
		int w = h.get(() -> Dungeon.level.width());
		h.fillTerrain(c % w - 6, c / w - 6, c % w + 6, c / w + 6, Terrain.EMPTY);
		int p = c + 4, water = c + 2 * w, item = water - 1;
		move(h, p);
		h.world("石雨中保留退路", () -> {
			DragonBossLevel level = (DragonBossLevel) Dungeon.level;
			while (find(CaveDragon.class).cores() > 0) find(DragonCore.class).banish();
			for (int d : PathFinder.NEIGHBOURS8) Level.set(p + d, Terrain.WALL);
			Level.set(p - 1, Terrain.WATER);
			Level.set(p, Terrain.WATER);
			Level.set(water, Terrain.WATER);
			Level.set(item, Terrain.WATER);
			level.drop(new Gold(1), item);
			int up = level.entrance(), stair = level.map[up];
			level.rockfall(new int[]{water, item, p, p - 1, up});
			h.check(level.map[water] == Terrain.MINE_BOULDER && !level.water[water] && level.solid[water], "普通浅水覆盖为岩石");
			h.check(level.water[item] && level.heaps.get(item) != null, "水中物品未被掩埋");
			h.check(level.water[p] && level.water[p - 1] && level.passable[p - 1], "英雄所在格和仅有出口仍能通行");
			h.check(level.map[up] == stair && level.entrance() == up, "楼梯保留");
		});
		h.saveAndReload();
		h.world("读档后开凿", () -> {
			DragonBossLevel level = (DragonBossLevel) Dungeon.level;
			h.check(level.map[water] == Terrain.MINE_BOULDER && !level.water[water] && level.passable[p - 1], "重新进入仍是岩石且有退路");
			level.excavate(water, 0);
			h.check(level.passable[water] && !level.water[water], "岩石开凿后通行且没有残留水标记");
		});
	}
}
