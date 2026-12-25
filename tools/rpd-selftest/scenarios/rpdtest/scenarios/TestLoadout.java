package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.custom.ch.ChallengeBag;
import com.shatteredpixel.shatteredpixeldungeon.custom.dict.DictBook;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.TestBag;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.SpawnMisc;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.TestPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.alive.SeedOfCard;
import com.shatteredpixel.shatteredpixeldungeon.items.alive.StoneOfCard;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.VelvetPouch;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Scenario;

public class TestLoadout implements Scenario {
	public String describe() { return "各职业测试与普通开局物品、图鉴和背包重载"; }

	public void run(H h) {
		Arena.start(h);
		TestBag kit = h.get(() -> {
			Hero original = Dungeon.hero;
			int flags = Dungeon.challenges;
			try {
				for (HeroClass type : HeroClasses.ALL) {
					checkKit(h, type, false);
					checkKit(h, type, true);
				}
				return Dungeon.hero.belongings.getItem(TestBag.class);
			} finally {
				Dungeon.hero = original;
				Dungeon.challenges = flags;
			}
		});
		h.world("查看开局工具", () -> {
			// 场景起始是普通局，避免测试包自动收进普通局自带的种子袋和符石袋。
			Dungeon.hero.belongings.backpack.clear();
			kit.collect();
			h.check(kit.items.stream().noneMatch(item -> item instanceof SeedOfCard || item instanceof StoneOfCard),
					"打开的测试包没有种子袋和符石袋");
			GameScene.show(new WndBag(kit));
		});
		h.frames(5);
		h.screenshot("kit");
		h.closeWindows();
		h.require(h.get(() -> Dungeon.hero.belongings.getItem(DictBook.class) != null), "测试包可直接取出神秘指南");
		h.world("打开神秘指南", () -> Dungeon.hero.belongings.getItem(DictBook.class).execute(Dungeon.hero, "read"));
		h.frames(5);
		h.screenshot("guide");
		h.closeWindows();
	}

	private static long count(Bag bag, Class<?> type) {
		return bag.items.stream().filter(type::isInstance).count();
	}

	private static void checkKit(H h, HeroClass type, boolean test) {
		Dungeon.challenges = test ? Challenges.TEST_MODE : 0;
		Dungeon.LimitedDrops.reset();
		Dungeon.quickslot.reset();
		Hero hero = Dungeon.hero = new Hero();
		hero.live();
		type.initHero(hero);
		HeroClass base = type == HeroClasses.JUMBLE ? hero.jumbleLoadout : type;
		boolean pouch = test || base != HeroClasses.RECTOR && base != HeroClasses.MOONLIGHT;
		Bag pack = hero.belongings.backpack;
		String label = type.name() + (test ? " 测试" : " 普通");
		h.check(count(pack, VelvetPouch.class) == (pouch ? 1 : 0)
				&& Dungeon.LimitedDrops.VELVET_POUCH.dropped() == pouch, label + " 绒布袋与商店标记");
		h.check(count(pack, ChallengeBag.class) == 0 && count(pack, TestBag.class) == (test ? 1 : 0), label + " 容器");
		h.check(count(pack, SeedOfCard.class) == (test ? 0 : 1)
				&& count(pack, StoneOfCard.class) == (test ? 0 : 1), label + " 种子袋与符石袋");
		if (!test) return;
		TestBag kit = hero.belongings.getItem(TestBag.class);
		h.check(kit != null && count(kit, SpawnMisc.class) == 1 && count(kit, TestPotion.class) == 0, label + " 单一杂物生成器");
		h.check(count(kit, SeedOfCard.class) == 0 && count(kit, StoneOfCard.class) == 0, label + " 无重复工具");
		Bundle data = new Bundle();
		data.put("kit", kit);
		TestBag loaded = (TestBag) data.get("kit");
		h.check(count(kit, DictBook.class) == 1 && count(loaded, DictBook.class) == 1
				&& loaded.items.size() == kit.items.size(), label + " 重载保留指南与工具");
	}
}
