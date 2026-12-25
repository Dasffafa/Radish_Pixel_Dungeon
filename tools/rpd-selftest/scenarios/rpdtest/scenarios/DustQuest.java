package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Wandmaker;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.TestPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CorpseDust;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CorpseDust.DustGhostSpawner;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndWandmaker;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class DustQuest implements Scenario {
	public String describe() { return "测试副本先入包时老杖匠优先收任务尸尘，避免留下无法丢弃的原件"; }

	static Wandmaker prepare(H h, Hero hero) {
		Wandmaker maker = h.spawn(new Wandmaker(), Arena.c(11, 10));
		h.world("接受任务并用旧工具生成测试副本", () -> {
			Dungeon.challenges |= Challenges.TEST_MODE;
			Wandmaker.Quest.type = 1;
			Reflect.setStatic(Wandmaker.Quest.class, "spawned", true);
			Wandmaker.Quest.wand1 = new WandOfFrost();
			Wandmaker.Quest.wand2 = new WandOfFireblast();
			Reflect.setStatic(Wandmaker.Quest.class, "given", true);
			TestPotion tool = new TestPotion();
			Bundle data = new Bundle();
			data.put("cate_selected", 11);
			data.put("selected", 13);
			data.put("item_quantity", 1);
			tool.restoreFromBundle(data);
			Reflect.call(tool, "createItem", new Class<?>[0]);
			h.check(hero.buff(DustGhostSpawner.class) != null, "旧工具也会激活召唤");
		});
		return maker;
	}

	public void run(H h) {
		Arena.start(h);
		Hero hero = h.get(() -> Dungeon.hero);
		Wandmaker maker = prepare(h, hero);
		CorpseDust original = new CorpseDust();
		h.world("放置任务原件", () -> Dungeon.level.drop(original, hero.pos));
		CorpseDust copy = h.get(() -> hero.belongings.getItem(CorpseDust.class));
		h.require(copy != null, "已生成测试副本");
		h.tap(h.heroPos());
		h.world("持两份尸尘交任务", () -> {
			h.require(hero.belongings.getAllItems(CorpseDust.class).size() == 2, "两份均已入包");
			h.check(original.actions(hero).isEmpty() && copy.actions(hero).contains(Item.AC_DROP), "仅测试副本能放下");
			maker.interact(hero);
		});
		h.frames(6);
		WndWandmaker dialog = h.findWindow(WndWandmaker.class);
		h.require(dialog != null, "老杖匠打开交付窗口");
		h.screenshot("handover");
		h.world("领取奖励", () -> {
			h.check(Reflect.get(dialog, "questItem") == original, "优先收原件");
			Reflect.call(dialog, "selectReward", new Class<?>[]{Item.class}, Wandmaker.Quest.wand1);
		});
		h.waitReady();
		h.check(h.get(() -> hero.belongings.getItem(WandOfFrost.class) != null
				&& hero.belongings.getItem(CorpseDust.class) == copy
				&& hero.buff(DustGhostSpawner.class) != null), "交付后留下可移除的测试副本并继续召唤");
		h.require(h.get(() -> hero.belongings.contains(copy)), "测试副本仍在背包中");
		h.use(copy, Item.AC_DROP);
		h.waitReady();
		h.check(h.get(() -> hero.belongings.getItem(CorpseDust.class) == null
				&& hero.buff(DustGhostSpawner.class) == null), "放下测试副本可正常结束召唤");
	}
}
