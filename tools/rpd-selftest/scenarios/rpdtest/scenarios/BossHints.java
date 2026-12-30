package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import com.shatteredpixel.shatteredpixeldungeon.journal.BossHint;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndQuest;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSadGhost;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class BossHints implements Scenario {
	public String describe() { return "幽灵交付奖励、铁匠交镐、商人重复对话与首领传闻"; }

	@Override
	public void run(H h) {
		Arena.start(h);
		Ghost ghost = h.spawn(new Ghost(), Arena.c(9, 10));
		Blacksmith smith = h.spawn(new Blacksmith(), Arena.c(11, 10));
		h.world("交还幽灵任务", () -> {
			Dungeon.layout = FloorLayout.EXPANDED;
			Dungeon.branchId = Branches.MAIN;
			Dungeon.depth = Statistics.deepestFloor = 3;
			Ghost.Quest.weapon = new WornShortsword();
			Ghost.Quest.armor = new ClothArmor();
			GameScene.show(new WndSadGhost(ghost, 1));
		});
		h.frames(4);
		WndSadGhost reward = h.findWindow(WndSadGhost.class);
		h.require(reward != null, "打开奖励");
		h.world("选择奖励时才记录", () -> {
			h.check(Notes.getRecords(BossHint.class).isEmpty(), "只浏览奖励不写入");
			Reflect.call(reward, "selectReward", new Class<?>[]{Item.class}, Ghost.Quest.weapon);
			h.check(Notes.getRecords(BossHint.class).size() == 1, "幽灵留下一区线索");
			BossHint hint = Notes.getRecords(BossHint.class).get(0);
			h.check(hint.depth() == 3 && hint.title().contains("6"), "记在交任务的一层");
		});
		h.frames(5);
		h.screenshot("ghost");
		h.closeWindows();

		h.world("抵达有巨龙的矿洞", () -> {
			Dungeon.depth = Statistics.deepestFloor = 15;
			for (long s = 1; s < 128; s++) {
				Dungeon.seed = s;
				Random.pushGenerator(Dungeon.seedForDepth(18, Branches.MAIN) + 3);
				int roll = Random.Int(3);
				Random.popGenerator();
				if (roll == 0) break;
			}
			Reflect.setStatic(Blacksmith.Quest.class, "type", Blacksmith.Quest.GNOLL);
			Reflect.setStatic(Blacksmith.Quest.class, "given", false);
			smith.interact(Dungeon.hero);
		});
		h.frames(4);
		WndQuest first = h.findWindow(WndQuest.class);
		h.require(first != null, "铁匠介绍任务");
		h.world("接过镐子", first::hide);
		h.frames(4);
		WndQuest quest = h.findWindow(WndQuest.class);
		h.require(quest != null && quest != first, "铁匠交代任务");
		h.world("矿洞提示与地图生成无关", () -> {
			h.check(Dungeon.hero.belongings.getItem(Pickaxe.class) != null, "照常给镐");
			String text = Reflect.<RenderedTextBlock>get(quest, "messageBody").text();
			h.check(text.contains("带着镐子") && text.contains("巨龙"), "说明镐子会改变遭遇");
			h.check(Notes.getRecords(BossHint.class).size() == 2, "记录第二条");
			h.check(!Statistics.DM300MustBoss && !Statistics.gnollMustBoss, "不提前锁定主线首领");
			h.check(BossHint.pickaxeTalk("").equals(Notes.getRecords(BossHint.class).get(1).desc()),
					"没有第二段任务文本的旧铁匠也能单独交代传闻");
			Dungeon.depth = 13;
			h.check(BossHint.shopPrice() == 0 && BossHint.askShopkeeper().desc().contains("巨龙") && Notes.getRecords(BossHint.class).size() == 2,
					"商人与铁匠只有同一条记录");
			Dungeon.branchId = Branches.MOSS;
			h.check(BossHint.shopPrice() < 0 && BossHint.askShopkeeper() == null, "支线同号层不提示");
			Dungeon.branchId = Branches.MAIN;
			Statistics.deepestFloor = 18;
			h.check(BossHint.shopPrice() < 0 && BossHint.askShopkeeper() == null, "回头不再提示已抵达的首领");
		});
		h.screenshot("smith");
		h.closeWindows();

		h.world("验证其他地区与随机序列", () -> {
			Dungeon.depth = Statistics.deepestFloor = 19;
			Dungeon.gold = 90;
			Random.pushGenerator(2002L);
			long expected = Random.Long();
			Random.popGenerator();
			Random.pushGenerator(2002L);
			try {
				h.check(BossHint.shopPrice() == 40 && BossHint.askShopkeeper() != null && Dungeon.gold == 50, "都城打听花 40 金");
				h.check(Random.Long() == expected, "打听不推进游戏随机序列");
			} finally {
				Random.popGenerator();
			}
			Dungeon.depth = Statistics.deepestFloor = 24;
			h.check(BossHint.shopPrice() == 50 && BossHint.askShopkeeper() != null && Dungeon.gold == 0,
					"小恶魔商店打听大厅首领花 50 金");
			Dungeon.layout = FloorLayout.CLASSIC;
			Dungeon.depth = Statistics.deepestFloor = 2;
			Statistics.bigsnake_zikk = false;
			String classic = BossHint.farewell("bye");
			h.check(classic.contains("水底") && !classic.contains("毒牙"), "经典下水道尚未抽选，只给环境提示");
		});
		h.world("传闻只在对应的主线首领开战后消失", () -> {
			int all = Notes.getRecords(BossHint.class).size();
			Dungeon.depth = 5;
			Dungeon.branchId = Branches.MOSS;
			Dungeon.level.seal();
			Dungeon.level.unseal();
			h.check(Notes.getRecords(BossHint.class).size() == all, "同号支线封门保留传闻");
			Dungeon.branchId = Branches.MAIN;
			Dungeon.level.seal();
			Dungeon.level.unseal();
			h.check(Notes.getRecords(BossHint.class).size() == all - 1, "旧布局第五层只移除自身传闻");
			Dungeon.layout = FloorLayout.EXPANDED;
			Dungeon.depth = 6;
			Dungeon.level.seal();
			Dungeon.level.unseal();
			Dungeon.level.seal();
			Dungeon.level.unseal();
			com.watabou.utils.Bundle state = new com.watabou.utils.Bundle();
			Notes.storeInBundle(state);
			Notes.restoreFromBundle(state);
			h.check(Notes.getRecords(BossHint.class).size() == all - 2, "扩层第六层重复封门并读档后仍只移除一条");
			h.check(Notes.getRecords(BossHint.class).stream().anyMatch(hint -> hint.desc().contains("巨龙")),
					"保留尚未挑战的洞穴首领传闻");
		});
	}
}
