package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.FloorTester;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.LevelTeleporter;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.MobPlacer;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.TestBag;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.TestItem;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.TestPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import rpdtest.H;
import rpdtest.Scenario;

public class ImpVaultTools implements Scenario {
	public String describe() { return "测试时间的宝库工具包仅在宝库内生效"; }

	private static int kitCell() {
		for (Heap heap : Dungeon.level.heaps.valueList()) {
			for (Item item : heap.items) if (item instanceof TestBag) return heap.pos;
		}
		return -1;
	}

	static boolean hasKit() {
		return kitCell() >= 0;
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "RPDTEST");
		h.world("模拟已有测试背包的存档", () -> {
			Dungeon.challenges |= Challenges.TEST_MODE;
			TestBag original = new TestBag();
			original.items.add(new LevelTeleporter());
			original.collect();
		});
		int oldSize = h.get(() -> Dungeon.hero.belongings.getItem(TestBag.class).items.size());
		ImpVault.enterFromMain(h, 19);
		h.check(h.get(() -> Dungeon.hero.belongings.getItem(TestBag.class) == null), "原测试背包已封存");
		h.saveAndReload();
		int cell = h.get(ImpVaultTools::kitCell);
		h.require(cell >= 0 && h.get(() -> Dungeon.level.adjacent(cell, Dungeon.level.entrance())), "入口旁有测试包");
		h.tap(cell);
		if (h.get(ImpVaultTools::hasKit)) h.tap(cell);
		h.check(h.get(() -> !hasKit() && Dungeon.hero.belongings.getItem(MobPlacer.class) != null), "捡起唯一一套测试工具");
		h.saveAndReload();
		h.world("检查工具和跨层限制", () -> {
			TestBag kit = Dungeon.hero.belongings.getItem(TestBag.class);
			h.require(kit != null, "读档保留临时包");
			h.check(kit.unique && kit.items.stream().allMatch(item -> item instanceof TestItem && item.unique), "工具均不能作为普通奖励带出");
			h.check(Dungeon.hero.belongings.getItem(TestPotion.class) != null, "可生成消耗品");
			h.check(Dungeon.hero.belongings.getItem(LevelTeleporter.class) == null
					&& Dungeon.hero.belongings.getItem(FloorTester.class) == null, "没有绕过水晶的跨层工具");
		});
		ImpVault.takeStatue(h);
		ImpVault.leave(h);
		h.check(h.get(() -> Dungeon.hero.belongings.getItem(LevelTeleporter.class) != null
				&& Dungeon.hero.belongings.getItem(MobPlacer.class) == null
				&& Dungeon.hero.belongings.getItem(TestBag.class).items.size() == oldSize), "返程恢复原测试包，无临时工具残留");
	}
}
