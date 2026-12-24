package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.levels.BranchStairsVisual;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.watabou.noosa.Tilemap;
import com.watabou.utils.PathFinder;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class BranchArt implements Scenario {
	public String describe() { return "副本上下楼梯、传送阵角标与旧档重建"; }

	private int inspect(H h, String link, int frame, String tag) {
		int cell = h.get(() -> Dungeon.level.requireTransition(link).cell());
		int near = h.get(() -> {
			Level level = Dungeon.level;
			for (int n : PathFinder.NEIGHBOURS8) {
				if (level.passable[cell + n] && Actor.findChar(cell + n) == null) return cell + n;
			}
			return cell;
		});
		h.placeHero(near);
		h.frames(16);
		h.world(tag, () -> {
			Level level = Dungeon.level;
			LevelTransition gate = level.requireTransition(link);
			int count = 0;
			for (CustomTilemap tile : level.customTiles) {
				if (!(tile instanceof BranchStairsVisual) || tile.tileY * level.width() + tile.tileX != cell) continue;
				Tilemap vis = Reflect.get(tile, "vis");
				int[] data = Reflect.get(vis, "data");
				h.check(data[0] == frame && gate.direction == (frame % 2 == 0
						? LevelTransition.Direction.UP : LevelTransition.Direction.DOWN),
						tag + " 贴图 " + data[0] + " 和方向 " + gate.direction);
				count++;
			}
			h.check(count == 1, "每格只有一个方向标记");
		});
		h.screenshot(tag);
		return cell;
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, Arena.SEED);
		h.setHeroHP(500, 500);
		h.gotoLevel(2, null);
		inspect(h, "moss:main-2", 3, "moss-down");
		h.gotoLevel(3, null);
		inspect(h, "moss:main-3", 2, "one-way");
		h.saveAndReload();
		inspect(h, "moss:main-3", 2, "one-way-restored");
		h.gotoLevel(9, null);
		int stair = inspect(h, "convict:main-9", 1, "convict-down");
		h.placeHero(stair);
		h.tap(stair);
		h.waitReady();
		h.closeWindows();
		h.require(h.get(() -> Branches.CONVICT.equals(Dungeon.branchId)), "进入重犯牢房");
		inspect(h, "convict:main-9", 0, "convict-up");
		h.saveAndReload();
		inspect(h, "convict:main-9", 0, "convict-up-restored");
	}
}
