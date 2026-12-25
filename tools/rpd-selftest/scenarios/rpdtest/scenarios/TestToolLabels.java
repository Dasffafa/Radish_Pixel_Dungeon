package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.custom.dict.DictBook;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.*;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.SecondaryArmorSpawner;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.alive.SeedOfCard;
import com.shatteredpixel.shatteredpixeldungeon.items.alive.StoneOfCard;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Scenario;

import java.util.HashSet;

public class TestToolLabels implements Scenario {
	public String describe() { return "测试包工具名称、操作、说明和短标签"; }

	public void run(H h) {
		Arena.start(h);
		TestBag bag = h.get(TestBag::forVault);
		h.world("补全普通测试工具", () -> {
			bag.items.add(new DictBook());
			bag.items.add(new LevelTeleporter());
			bag.items.add(new CycleTestPortal());
			bag.items.add(new FloorTester());
		});
		h.world("英文", () -> Messages.setup(Languages.ENGLISH));
		inspect(h, bag);
		h.world("中文", () -> Messages.setup(Languages.CHINESE));
		inspect(h, bag);
		h.world("查看测试包", () -> {
			// 场景起始是普通局，避免测试包自动收进普通局自带的种子袋和符石袋。
			Dungeon.hero.belongings.backpack.clear();
			bag.collect();
			h.check(bag.items.stream().noneMatch(item -> item instanceof SeedOfCard || item instanceof StoneOfCard),
					"打开的测试包没有种子袋和符石袋");
			GameScene.show(new WndBag(bag));
		});
		h.frames(5);
		h.screenshot("test-tools");
		h.closeWindows();
		h.check(h.get(() -> new SecondaryArmorSpawner().name().equals("次要护甲生成器")), "中文副甲名称不回退英文");
		TerrainPlacer placer = h.get(TerrainPlacer::new);
		h.world("还原地形选择", () -> {
			Bundle saved = new Bundle();
			placer.chosen = Terrain.SECRET_DOOR;
			placer.storeInBundle(saved);
			placer.chosen = Terrain.WALL;
			placer.restoreFromBundle(saved);
			placer.execute(Dungeon.hero, "set");
		});
		h.frames(5);
		h.check(h.get(() -> placer.chosen == Terrain.SECRET_DOOR &&
				placer.desc().contains(Messages.get(placer, "secret"))), "隐藏门恢复后与墙壁区分");
		h.screenshot("terrain-tools");
		h.closeWindows();
		h.world("无效地形选择", () -> {
			Bundle saved = new Bundle();
			placer.storeInBundle(saved);
			saved.put("chosen", Terrain.TRAP);
			placer.restoreFromBundle(saved);
		});
		h.check(placer.chosen == Terrain.CHASM, "不能将空白陷阱选项恢复为地形");
		MobPlacer mobs = h.get(MobPlacer::new);
		h.world("还原精英词缀", () -> {
			Bundle saved = new Bundle();
			mobs.storeInBundle(saved);
			saved.put("elite_ops", 33);
			mobs.restoreFromBundle(saved);
			mobs.execute(Dungeon.hero, "set");
		});
		h.frames(5);
		h.check(h.get(() -> mobs.desc().contains(Messages.get(mobs, "elite_name0"))
				&& mobs.desc().contains(Messages.get(mobs, "elite_name5"))), "显示两个已选精英词缀");
		h.screenshot("mob-tools");
		h.closeWindows();
	}

	private static void inspect(H h, TestBag bag) {
		HashSet<String> labels = new HashSet<>();
		for (Item tool : bag.items) {
			String key = tool.getClass().getSimpleName();
			h.check(h.get(() -> valid(tool.name()) && valid(tool.desc())), key + " 名称和说明");
			for (String action : h.get(() -> tool.actions(Dungeon.hero))) {
				h.check(h.get(() -> valid(tool.actionName(action, Dungeon.hero))), key + " " + action);
			}
			String tag = h.get(() -> Messages.get(tool, "tool_tag"));
			h.check(valid(tag) && labels.add(tag), key + " 独立标签");
		}
		h.check(h.get(() -> valid(Messages.get(SecondaryArmorSpawner.class, "choose"))), "次要护甲选择提示");
		h.check(labels.size() == 28, "28 件工具均有不同标签");
		for (Class<?> type : new Class<?>[]{SeedOfCard.class, StoneOfCard.class}) {
			String tag = h.get(() -> Messages.get(type, "tool_tag"));
			h.check(valid(tag) && labels.add(tag), type.getSimpleName() + " 入包后标签独立");
		}
	}

	private static boolean valid(String text) {
		return text != null && !text.trim().isEmpty() && !text.contains(Messages.NO_TEXT_FOUND);
	}
}
