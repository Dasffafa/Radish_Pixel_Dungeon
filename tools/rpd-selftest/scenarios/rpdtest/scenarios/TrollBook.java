package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.BookshelfBlock;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Scenario;

/** 点击背包道具后的选格入口，不直接修改角色的行动时间。 */
public class TrollBook implements Scenario {
	public String describe() { return "拾取、连续摆书架、打断取消、用尽、重载"; }

	private static BookshelfBlock stack() {
		return Dungeon.hero.belongings.getItem(BookshelfBlock.class);
	}

	private static void cell(H h, int pos) {
		h.input("点击地格 " + pos, () -> GameScene.handleCell(pos));
	}

	@Override
	public void run(H h) {
		TrollArena.enter(h);
		int remaining = TrollArena.STARTING_SHELVES - 3;
		int in = h.get(() -> Dungeon.level.entrance());
		h.tap(in-1);
		if (h.get(() -> stack() == null)) h.tap(in-1);
		h.require(h.get(() -> stack() != null && stack().quantity() == TrollArena.STARTING_SHELVES && !Dungeon.level.locked),
				"拾取整摞且未封门");
		BookshelfBlock first = h.get(TrollBook::stack);
		h.check(h.get(() -> "PLACE".equals(first.defaultAction()) && first.actions(Dungeon.hero).contains("PLACE")),
				"备战与战斗阶段可用摆放操作");
		float t = h.get(Actor::now);
		h.use(first, "PLACE");
		cell(h, in);
		cell(h, TrollArena.arena().anchor(1));
		h.check(h.get(() -> stack().quantity() == TrollArena.STARTING_SHELVES && !GameScene.defaultCellSelection()),
				"入口与部件不可放置，数量不变，可继续摆放");
		int middle = TrollArena.c(10,9);
		cell(h, middle);
		cell(h, middle);
		cell(h, middle-20);
		cell(h, middle+20);
		h.frames(6);
		h.check(h.get(() -> stack().quantity() == remaining && Actor.now() == t && !GameScene.defaultCellSelection()
				&& Dungeon.level.solid[middle] && Dungeon.level.losBlocking[middle] && Dungeon.level.flamable[middle]),
				"放三格只扣三个，不耗时，可燃且阻挡视线");
		h.screenshot("placing");
		cell(h, h.heroPos());
		h.check(h.get(() -> GameScene.defaultCellSelection() && stack().quantity() == remaining && Actor.now() == t),
				"点击英雄退出，无消耗");
		h.saveAndReload();
		h.require(h.get(() -> stack() != null && stack().quantity() == remaining
				&& Dungeon.level.map[middle] == Terrain.BOOKSHELF && !Dungeon.level.locked),
				"读档后地形和道具数量不变");
		h.use(h.get(TrollBook::stack), "PLACE");
		h.input("返回退出", GameScene::cancel);
		h.check(h.get(() -> GameScene.defaultCellSelection() && stack().quantity() == remaining), "取消不扣书架");
		h.world("战前保留通往场内的最后一步", () -> {
			TrollGodLevel a = TrollArena.arena();
			for (int x = 8; x <= 12; x++) h.require(a.placeShelf(TrollArena.c(x,14)), "铺墙 " + x);
			h.require(a.placeShelf(in-2), "堵左侧");
			h.check(!a.placeShelf(in+2), "拒绝堵住最后的出口");
			for (int x = 8; x <= 12; x++) a.breakShelf(TrollArena.c(x,14));
			a.breakShelf(in-2);
			a.seal();
		});
		float next = h.get(Actor::now);
		h.use(h.get(TrollBook::stack), "PLACE");
		for (int n = 0; n < remaining; n++) cell(h, TrollArena.c(2 + n%15, 5 + n/15));
		h.check(h.get(() -> stack() == null && GameScene.defaultCellSelection() && Actor.now() == next
				&& TrollArena.pending().isEmpty()), "用尽自动退出且不推进战斗时钟");
		h.screenshot("built");
		h.rest(1);
		h.check(h.get(() -> Actor.now() == next+1 && TrollArena.clock().time == Actor.now()
				&& TrollArena.pending().isEmpty()), "直接封门未消耗行动，时钟与英雄同刻时英雄先动");
		h.rest(4);
		h.check(h.get(() -> TrollArena.pending().isEmpty()), "前四回合尚未蓄力");
		h.rest(1);
		h.check(h.get(() -> !TrollArena.pending().isEmpty()), "第五回合首次蓄力");
	}
}
