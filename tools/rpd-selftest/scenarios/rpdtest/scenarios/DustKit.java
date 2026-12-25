package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.SpawnMisc;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CorpseDust.DustGhostSpawner;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CorpseDust.DustWraith;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CorpseDust;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUseItem;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.ArrayList;

public class DustKit implements Scenario {
	public String describe() { return "生成测试尸尘、读档、移除副本、满包与重新拾取"; }

	private int ghosts() {
		return (int) Dungeon.level.mobs.stream().filter(DustWraith.class::isInstance).count();
	}

	private void generate(H h) {
		SpawnMisc tool = new SpawnMisc();
		Bundle data = new Bundle();
		data.put("cate_selected", 12);
		data.put("selected", 20);
		data.put("item_quantity", 1);
		tool.restoreFromBundle(data);
		Reflect.call(tool, "createItem", new Class<?>[0]);
		h.require(Dungeon.hero.belongings.getItem(CorpseDust.class) != null, "测试背包收到尸尘");
	}

	private CorpseDust restoreDust(Bundle data) {
		CorpseDust dust = new CorpseDust();
		dust.restoreFromBundle(data);
		Bag bag = new Bag();
		bag.owner = Dungeon.hero;
		dust.collect(bag);
		return dust;
	}

	public void run(H h) {
		Arena.start(h);
		Bundle old = new Bundle();
		h.world("仅迁移旧工具已鉴定且没有召唤的测试副本", () -> {
			Dungeon.challenges |= Challenges.TEST_MODE;
			new Item().identify().storeInBundle(old);
			CorpseDust legacy = restoreDust(old);
			h.check(legacy.actions(Dungeon.hero).contains(Item.AC_DROP), "旧测试副本也能放下");
			Bundle current = new Bundle();
			new CorpseDust().identify().storeInBundle(current);
			h.check(restoreDust(current).actions(Dungeon.hero).isEmpty(), "新档明确记录的原件即使鉴定也不会迁移");
		});
		h.world("旧版杂物栏也能生成真实尸尘", () -> {
			float time = Dungeon.hero.time;
			generate(h);
			h.check(Dungeon.hero.buff(DustGhostSpawner.class) != null, "生成后会召唤");
			h.check(restoreDust(old).actions(Dungeon.hero).isEmpty(), "已在召唤时不猜测旧档来源");
			h.check(time == Dungeon.hero.time, "生成本身不消耗回合");
			generate(h);
			h.check(Dungeon.hero.buffs(DustGhostSpawner.class).size() == 1, "多份只共用一个计时器");
		});
		h.rest(2);
		h.check(h.get(this::ghosts) > 0, "实际生成飞行怨灵");
		h.saveAndReload();
		CorpseDust dust = h.get(() -> Dungeon.hero.belongings.getItem(CorpseDust.class));
		h.world("生成的副本可以放下", () -> {
			h.check(dust.actions(Dungeon.hero).contains(Item.AC_DROP), "读档后测试副本仍可丢下");
			h.check(Dungeon.hero.buffs(DustGhostSpawner.class).size() == 1 && ghosts() > 0, "读档不丢失召唤");
			GameScene.show(new WndUseItem(null, dust));
		});
		h.frames(4);
		h.screenshot("test-dust");
		h.closeWindows();
		h.use(dust, Item.AC_DROP);
		h.waitReady();
		h.world("另一份仍在", () -> {
			h.check(Dungeon.hero.belongings.getAllItems(CorpseDust.class).size() == 1
					&& Dungeon.hero.buff(DustGhostSpawner.class) != null && ghosts() > 0, "放下一份不提前驱散");
			Dungeon.hero.belongings.getItem(CorpseDust.class).detach(Dungeon.hero.belongings.backpack);
			h.check(Dungeon.hero.buff(DustGhostSpawner.class) == null && ghosts() == 0, "交出最后一份才驱散");
			h.check(new CorpseDust().actions(Dungeon.hero).isEmpty(), "任务原件仍不能扔掉");
			Bag bag = Dungeon.hero.belongings.backpack;
			ArrayList<Item> filler = new ArrayList<>();
			while (bag.items.size() < bag.capacity()) {
				Item dagger = new Dagger();
				bag.items.add(dagger);
				filler.add(dagger);
			}
			CorpseDust rejected = new CorpseDust();
			h.check(!rejected.collectForTest() && Dungeon.hero.buff(DustGhostSpawner.class) == null,
					"满包时入包失败不会激活召唤");
			bag.items.removeAll(filler);
		});
		h.tap(h.heroPos());
		h.world("重新捡起测试副本", () -> {
			CorpseDust held = Dungeon.hero.belongings.getItem(CorpseDust.class);
			h.check(held == dust && held.actions(Dungeon.hero).contains(Item.AC_DROP)
					&& Dungeon.hero.buff(DustGhostSpawner.class) != null, "捡回仍能召唤并能放下");
			h.check(CorpseDust.forWandmaker(Dungeon.hero) == dust, "只有副本时仍能用来测试交付");
		});
	}
}
