package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Sewage;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DemonEgg;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DemonWind;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.TrollGod;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.BookshelfBlock;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual.Skill;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class TrollFinish implements Scenario {
	public String describe() { return "击杀回血、六种破坏顺序、残余法术与胜利返程"; }

	private void recovery(H h) {
		Rat meal = Arena.dummy(h, TrollArena.c(7,9));
		Rat falling = Arena.dummy(h, TrollArena.c(7,13));
		h.world("飞拳击杀一只残血小鼠", () -> {
			TrollGod body = TrollArena.arena().part(0);
			body.HP -= 90;
			meal.HT = 73;
			meal.HP = 1;
			TrollArena.release(TrollSkills.lane(Skill.PUNCH, TrollArena.c(1,7), 1, 5));
			h.check(!meal.isAlive() && body.HP == body.HT - 53, "击杀按生命上限的一半回复，73 点回 37 点");
			falling.HT = 80;
			falling.HP = 1;
			TrollRitual.fall(falling, body);
			h.check(!falling.isAlive() && body.HP == body.HT - 13, "坠落击杀 80 点只回复一次 40 点");
			h.check(TrollArena.arena().part(1).HP == 600 && TrollArena.arena().part(2).HP == 600, "不溢出到其他部件");
		});
		h.frames(6);
	}

	@Override
	public void run(H h) {
		TrollArena.enter(h);
		int trial = 0;
		for (int[] order : new int[][]{{0,1,2},{0,2,1},{1,0,2},{2,0,1},{1,2,0},{2,1,0}}) {
			if (trial > 0) h.gotoLevel(30, TrollGodLevel.class);
			h.world("准备战场", () -> {
				TrollArena.arena().seal();
				TrollArena.hold();
				Statistics.spawnersAlive = 2;
			});
			h.frames(3);
			if (trial == 0) recovery(h);
			int before = h.get(() -> Statistics.bossScores[4]);
			for (int n = 0; n < 2; n++) {
				int slot = order[n];
				int lost = n+1;
				h.world("依次击碎 " + slot, () -> {
					TrollGodLevel a = TrollArena.arena();
					TrollGod part = a.part(slot);
					TrollBrood.hit(part, 2000);
					h.check(!part.isAlive() && a.part(slot) == null && a.partAnchor(part.pos) == -1
							&& !a.passable[part.pos-1-4*a.width()] && !a.avoid[part.pos], "已毁部件不再被选中，场外仍不可通行");
					h.check(a.locked && a.map[a.exit()] != Terrain.EXIT && Statistics.bossScores[4] == before,
							"余下部件存活时不能通关或提前计分");
					h.check(BossHealthBar.getBossCount() == 3-lost, "剩余血条 " + (3-lost));
					h.check(!a.activateTransition(Dungeon.hero, a.getTransition(a.exit())), "无法绕过残余部件");
					h.check(Actor.all().contains(TrollArena.clock()), "技能时钟继续运行");
					int[] timers = Reflect.get(TrollArena.clock(), "cooldown");
					h.check(timers[slot] > 0 && timers[order[2]] > 0, "损毁与幸存部件均保留冷却");
				});
				if (trial == 0 || trial == 2) {
					h.saveAndReload();
					h.check(h.get(() -> TrollArena.arena().locked && !TrollArena.arena().intact(slot)
							&& BossHealthBar.getBossCount() == 3-lost), "断肢重载保持状态");
				}
			}
			if (trial == 2) {
				h.world("先失左手再失身躯，污卵维持最高档", () -> {
					h.check(TrollArena.prepare(0, Skill.EGGS).targets.length == 11, "身躯击破后每次十一枚卵");
					int[] timers = Reflect.get(TrollArena.clock(), "cooldown");
					timers[0] = 1;
					TrollArena.clock().time = Actor.now();
				});
				h.rest(1);
				h.check(h.get(() -> !TrollArena.pending().isEmpty() && TrollBrood.count(true) > 0),
						"没有身躯时仍能产卵并预警下一招");
				h.screenshot("last-hand");
			}
			finish(h, order[2], before);
			trial++;
		}
		h.saveAndReload();
		h.check(h.get(() -> !Dungeon.level.locked && Dungeon.level.map[Dungeon.level.exit()] == Terrain.EXIT
				&& TrollArena.clock() == null && !BossHealthBar.isAssigned()), "已胜利读档无残余时钟与血条");
		h.frames(18);
		h.screenshot("victory");
		MapRoutes.roundTrip(h, 30);
	}

	private void finish(H h, int finalPart, int score) {
		h.world("最后一击", () -> {
			TrollGodLevel a = TrollArena.arena();
			for (int x = 1; x <= 18; x++) a.placeShelf(TrollArena.c(x,11));
			GameScene.add(Blob.seed(TrollArena.c(16,12), 500, Sewage.class));
			DemonWind.summon(TrollArena.c(1,14), 1);
			TrollGod part = a.part(finalPart);
			TrollBrood.hit(part, 2000);
			h.check(!a.locked && a.map[a.entrance()] == Terrain.ENTRANCE && a.map[a.exit()] == Terrain.EXIT,
					"首领倒下，进出口开放");
			h.check(Statistics.bossScores[4] == score+7500, "成绩只加一次");
			h.check(!BossHealthBar.isAssigned() && TrollArena.clock() == null
					&& Actor.all().stream().noneMatch(TrollRitual.class::isInstance), "血条和技能时钟全部撤销");
			h.check(a.blobs.get(Sewage.class).volume == 0 && a.mobs.stream().noneMatch(m -> m instanceof DemonWind
					|| m instanceof DemonEgg || DemonEgg.hatchling(m)), "清理妖风、卵、孵化物与污水");
			BookshelfBlock spare = new BookshelfBlock();
			h.check(spare.defaultAction() == null && !spare.actions(Dungeon.hero).contains("PLACE"),
					"胜利后不再显示无效的摆放操作");
			boolean clear = true;
			for (int tile : a.map) if (tile == Terrain.BOOKSHELF) clear = false;
			h.check(clear, "残留的书架不会困住玩家");
			part.die(Dungeon.hero);
			h.check(Statistics.bossScores[4] == score+7500, "重复死亡回调不重发奖励");
		});
		h.frames(4);
		h.closeWindows();
	}
}
