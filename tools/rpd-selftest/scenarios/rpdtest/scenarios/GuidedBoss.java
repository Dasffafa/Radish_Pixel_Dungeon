package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.BigSnake_Zikk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.journal.BossHint;
import com.shatteredpixel.shatteredpixeldungeon.journal.BossRoute;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GnollKingBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class GuidedBoss implements Scenario {
	@Override public String describe() { return "任务指路优先于抽签，保留旧档、强制关卡与镐子限制"; }

	private static void prepare(int boss) {
		Dungeon.branchId = Branches.MAIN;
		Statistics.bigsnake_zikk = Statistics.DM300MustBoss = Statistics.gnollMustBoss = false;
		Dungeon.depth = Statistics.deepestFloor = Dungeon.layout.at(boss-4);
		Dungeon.generatedLevels.remove(Dungeon.levelKey(Branches.MAIN, Dungeon.layout.at(boss)));
		BossRoute.reset();
		Notes.reset();
	}

	@Override public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "GUIDEBOSS");
		h.setHeroHP(1000, 1000);
		h.world("选择限制、传闻和旧档", () -> {
			prepare(5);
			h.check(BossRoute.options(5).size() == 3 && BossRoute.options(10).isEmpty(), "只有本区可选择");
			Dungeon.branchId = Branches.MINING;
			h.check(BossRoute.options(5).isEmpty(), "支线不出售");
			Dungeon.branchId = Branches.MAIN;
			Statistics.bigsnake_zikk = true;
			h.check(BossRoute.options(5).isEmpty(), "大蛇已锁定不收费");
			prepare(10);
			Dungeon.gold = 100;
			BossHint clue = BossHint.askShopkeeper();
			h.require(clue != null, "已向商人打听监狱首领");
			BossRoute newBoss = clue.desc().equals(Messages.get(BossHint.class, "tengu")) ? BossRoute.WARDEN : BossRoute.TENGU;
			h.check(!newBoss.choose(() -> false) && BossRoute.chosen(10) == null, "支付失败不生效");
			Random.pushGenerator(130);
			long expected = Random.Long();
			Random.popGenerator();
			Random.pushGenerator(130);
			try {
				h.check(newBoss.choose(() -> true) && Random.Long() == expected, "指路本身不扰动随机序列");
			} finally {
				Random.popGenerator();
			}
			h.check(clue.desc().equals(Messages.get(BossHint.class, newBoss == BossRoute.TENGU ? "tengu" : "warden"))
					&& Notes.getRecords(BossHint.class).size() == 1 && BossHint.shopPrice() == 0, "原传闻同步更新，重复询问不收费");
			h.check(!newBoss.choose(() -> { throw new AssertionError("重复支付"); }), "选路只可支付一次");
			BossRoute.restore(new Bundle());
			h.check(BossRoute.chosen(10) == null, "无字段的旧档清除上局选路");
			Statistics.deepestFloor = 12;
			h.check(BossRoute.options(10).isEmpty(), "抵达过首领层不可改");
			Statistics.deepestFloor = 7;
			Dungeon.generatedLevels.add(Dungeon.levelKey(Branches.MAIN, 12));
			h.check(BossRoute.options(10).isEmpty(), "已生成的主线层不可改");
			prepare(15);
			Statistics.gnollMustBoss = true;
			h.check(BossRoute.options(15).isEmpty(), "双王锁定保留");
			Statistics.gnollMustBoss = false;
			h.check(!BossRoute.DRAGON.choose(() -> { throw new AssertionError("无镐扣费"); }), "无实体镐不能指定巨龙");
			prepare(25);
			h.check(BossRoute.options(25).isEmpty(), "五区不选路");
			Dungeon.layout = FloorLayout.CLASSIC;
			prepare(20);
			h.check(BossRoute.options(20).isEmpty(), "经典都城没有第二个首领");
			prepare(15);
			h.check(BossRoute.options(15).size() == 2 && !BossRoute.options(15).contains(BossRoute.DRAGON), "经典矿洞无龙窟");
			prepare(5);
			h.require(BossRoute.options(5).size() == 2 && BossRoute.GOO.choose(() -> true), "经典下水道可选粘咕");
			Random.pushGenerator(48);
			for (int i = 0; i < 40; i++) Random.Float();
			long next = Random.Long();
			Random.popGenerator();
			Random.pushGenerator(48);
			boolean goo = true;
			try {
				for (int i = 0; i < 40; i++) goo &= SewerBossLevel.classic(BossRoute.chosen(5)).sewerBoss() instanceof Goo;
				h.check(goo && Random.Long() == next, "经典粘咕保留抽取次数，只覆盖首领");
			} finally {
				Random.popGenerator();
			}
			prepare(5);
			h.require(BossRoute.SERPENT.choose(() -> true), "经典大蛇指路");
			Dungeon.depth = 5;
			h.check(BossRoute.forLevel(new SewerBossLevel()) == SewerBossLevel.class
					&& SewerBossLevel.classic(BossRoute.chosen(5)).sewerBoss() instanceof BigSnake_Zikk, "经典档使用同一房间生成指定大蛇");
			Dungeon.layout = FloorLayout.EXPANDED;
			prepare(15);
		});
		Pickaxe pick = h.give(new Pickaxe());
		h.world("选择巨龙后丢下实体镐", () -> {
			for (long seed = 1; seed <= 100; seed++) {
				Dungeon.seed = seed;
				Random.pushGenerator(Dungeon.seedForDepth(18, Branches.MAIN) + 3);
				int roll = Random.Int(3);
				Random.popGenerator();
				if (roll == 0) break;
			}
			Blacksmith.Quest.favor = 500;
			Reflect.setStatic(Blacksmith.Quest.class, "entranceDepth", 13);
			h.require(BossRoute.DRAGON.choose(() -> { Blacksmith.Quest.favor -= 500; return true; }), "持镐能选龙窟");
			pick.detachAll(Dungeon.hero.belongings.backpack);
		});
		BossHint guide = h.get(() -> Notes.getRecords(BossHint.class).get(0));
		h.gotoLevel(18, null);
		h.world("失镐后按实际建图刷新传闻", () -> {
			h.check((Dungeon.level instanceof CavesBossLevel || Dungeon.level instanceof GnollKingBossLevel)
					&& Blacksmith.Quest.favor == 500 && BossRoute.chosen(15) == null, "首次入层无镐走原路线，退还费用");
			h.check(guide.desc().equals(Messages.get(BossHint.class,
					Dungeon.level instanceof GnollKingBossLevel ? "gnolls" : "machine")), "种子本可遇龙，失镐后传闻不再提示巨龙");
			h.check(BossRoute.forLevel(new CavesBossLevel()) == null && Blacksmith.Quest.favor == 500, "只退一次");
		});
		h.give(new Pickaxe());
		Class<?>[] expected = {SewerBossLevel.class, SewerBossLevel.Serpent.class, SewerBossLevel.Crocodile.class,
				PrisonBossLevel.class, WardenBossLevel.class, CavesBossLevel.class, GnollKingBossLevel.class,
				DragonBossLevel.class, CityBossLevel.class, CityBossLevel.Mech.class};
		for (BossRoute route : BossRoute.values()) {
			if (route == BossRoute.WARDEN) h.gotoLevel(Dungeon.layout.at(6), null);
			h.world("指定首领 " + route, () -> {
				prepare(route.boss);
				h.require(route.choose(() -> true), "完成指路 " + route);
			});
			if (route == BossRoute.WARDEN) {
				h.saveAndReload();
				h.check(h.get(() -> BossRoute.chosen(10) == route), "指路后未进首领层，读档仍保留");
			}
			h.gotoLevel(Dungeon.layout.at(route.boss), null);
			h.check(h.get(() -> Dungeon.level.getClass() == expected[route.ordinal()]), "建图兑现 " + route);
			if (route == BossRoute.DRAGON) {
				h.saveAndReload();
				h.world("龙窟读档后重置", () -> {
					Pickaxe item = Dungeon.hero.belongings.getItem(Pickaxe.class);
					item.detachAll(Dungeon.hero.belongings.backpack);
					h.check(BossRoute.forLevel(new CavesBossLevel()) == DragonBossLevel.class, "已建龙窟不再检查镐子");
				});
			}
		}
		h.world("指定关卡优先", () -> {
			prepare(20);
			h.require(BossRoute.MECH.choose(() -> true), "选机甲");
		});
		h.gotoLevel(24, CityBossLevel.class);
		h.check(h.get(() -> Dungeon.level.getClass() == CityBossLevel.class), "测试工具仍可强制指定");
		h.world("经典档已向幽灵问大蛇的路", () -> {
			Dungeon.layout = FloorLayout.CLASSIC;
			prepare(5);
			h.require(BossRoute.SERPENT.choose(() -> true), "经典档确认大蛇指路");
		});
		h.gotoLevel(5, SewerBossLevel.class);
		h.check(h.get(() -> Dungeon.level.mobs.stream().anyMatch(m -> m instanceof Goo)
				&& BossRoute.chosen(5) == BossRoute.SERPENT && Dungeon.forcedLevelClass == null),
				"升降器本次指定粘咕，不覆盖大蛇指路");
		h.gotoLevel(5, null);
		h.check(h.get(() -> Dungeon.level.mobs.stream().anyMatch(m -> m instanceof BigSnake_Zikk)),
				"正常生成仍兑现大蛇指路");
	}
}
