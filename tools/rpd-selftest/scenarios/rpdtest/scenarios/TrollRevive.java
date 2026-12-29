package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.BookshelfBlock;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.noosa.Game;
import rpdtest.H;
import rpdtest.Scenario;

/** 战前只剩英雄站着的一个入口邻格。无祝福复活不应选到地图外或重新生成场地。 */
public class TrollRevive implements Scenario {
	public String describe() { return "书架围住入口时战前复活可取回背包并开战"; }

	@Override
	public void run(H h) {
		TrollArena.enter(h);
		int entrance = h.get(() -> Dungeon.level.entrance());
		h.tap(entrance-1);
		if (h.get(() -> Dungeon.hero.belongings.getItem(BookshelfBlock.class) == null)) h.tap(entrance-1);
		h.world("留下左侧一条路", () -> {
			TrollGodLevel a = TrollArena.arena();
			h.require(Dungeon.hero.pos == entrance-1 && !a.locked, "取到书架，尚未开战");
			for (int pos : new int[]{entrance-21, entrance-20, entrance-19, entrance+1}) {
				h.require(a.placeShelf(pos), "堵住入口旁格 " + pos);
			}
			h.require(a.randomRespawnCell(Dungeon.hero) == -1, "普通出生点只剩英雄所站的格子");
			InterlevelScene.mode = InterlevelScene.Mode.RESURRECT;
			Game.switchScene(InterlevelScene.class);
		});
		h.waitReady();
		h.frames(6);
		h.check(h.get(() -> Dungeon.level instanceof TrollGodLevel && !Dungeon.level.locked
				&& Dungeon.level.map[entrance+1] == Terrain.BOOKSHELF
				&& Dungeon.hero.pos == entrance), "保留书架并安全回到入口");
		h.require(h.get(() -> Dungeon.level.heaps.get(entrance-1) != null
				&& Dungeon.level.heaps.get(entrance-1).peek() instanceof LostBackpack), "背包在原地");
		h.tap(entrance-1);
		if (h.get(() -> Dungeon.level.heaps.get(entrance-1) != null)) h.tap(entrance-1);
		h.check(h.get(() -> Dungeon.level.heaps.get(entrance-1) == null), "能取回背包");
		h.walkTo(entrance-2);
		h.check(h.get(() -> Dungeon.level.locked && TrollArena.clock() != null), "能从唯一通路开战");
	}
}
