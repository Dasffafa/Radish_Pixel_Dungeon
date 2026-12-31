package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.UnstableSpellbook;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.journal.BossRoute;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class GuideVault implements Scenario {
	@Override public String describe() { return "小恶魔入库前指路、装备降级与宝库实际掉落"; }

	private static void entrance() {
		Dungeon.level.activateTransition(Dungeon.hero, Dungeon.level.requireTransition("vault:main-" + Dungeon.depth));
	}

	private static boolean pay() {
		return (boolean) Reflect.call(new Imp.Quest(), "reduceReward", new Class<?>[]{});
	}

	private static boolean matches(List<Item> rewards, List<Class<?>> types, List<Integer> levels) {
		if (rewards.size() != types.size()) return false;
		for (int i=0; i<rewards.size(); i++) {
			Item item = rewards.get(i);
			if (item.getClass() != types.get(i) || item.level() != levels.get(i)-1 || item.cursed) return false;
			if (item instanceof Wand && ((Wand) item).curCharges != ((Wand) item).maxCharges) return false;
		}
		return true;
	}

	@Override public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "COIN");
		ImpVault.openEntrance(h, 20);
		GuideRewards.shot(h, WndOptions.class, "vault");
		h.require(h.get(() -> ImpVault.imp().canGuide()), "宝库未建，六件奖励已备齐");
		h.chooseOption(2);
		GuideRewards.shot(h, WndOptions.class, "imp");
		h.chooseOption(2);
		h.frames(4);
		h.chooseOption(1);
		h.check(h.get(() -> BossRoute.chosen(20) == null && ImpVault.imp().canGuide()
				&& Dungeon.gold == 108 && Dungeon.energy == 23), "取消后没有收费、封包或进库");
		h.world("检查任务失效和神器内部状态", () -> {
			String key = Dungeon.levelKey(Branches.VAULT, 1);
			Dungeon.generatedLevels.add(key);
			h.check(!ImpVault.imp().canGuide() && !pay(), "已建宝库不接受降档");
			Dungeon.generatedLevels.remove(key);
			Reflect.setStatic(Imp.Quest.class, "oldQuest", true);
			h.check(!ImpVault.imp().canGuide() && !pay(), "旧令牌委托不能降档");
			Reflect.setStatic(Imp.Quest.class, "oldQuest", false);
			Bundle before = new Bundle();
			Imp.Quest.storeInBundle(before);
			UnstableSpellbook book = new UnstableSpellbook();
			book.identify(false).upgrade(5);
			Imp.Quest.rewardOptions.set(0, book);
			List<?> pages = new ArrayList<>(Reflect.<List<?>>get(book, "scrolls"));
			Random.pushGenerator(563L);
			long expected = Random.Long();
			Random.popGenerator();
			Random.pushGenerator(563L);
			try {
				h.require(pay(), "降档魔典");
				h.check(Random.Long() == expected, "不推进主随机数流");
			} finally {
				Random.popGenerator();
			}
			UnstableSpellbook reduced = (UnstableSpellbook) Imp.Quest.rewardOptions.get(0);
			List<?> kept = Reflect.get(reduced, "scrolls");
			h.check(reduced.level() == 4 && kept.size() == pages.size()+1 && kept.subList(0, pages.size()).equals(pages),
					"降档后补回一页且保留原有卷页顺序");
			Imp.Quest.restoreFromBundle(before);
			TimekeepersHourglass glass = new TimekeepersHourglass();
			glass.identify(false).upgrade(3);
			Imp.Quest.rewardOptions.set(0, glass);
		});
		List<Class<?>> types = new ArrayList<>();
		List<Integer> levels = new ArrayList<>();
		h.world("记录原奖池并从小恶魔本人问路", () -> {
			for (Item item : Imp.Quest.rewardOptions) {
				types.add(item.getClass());
				levels.add(item.level());
			}
			Messages.setup(Languages.ENGLISH);
			ImpVault.imp().interact(Dungeon.hero);
		});
		GuideRewards.shot(h, WndOptions.class, "imp-en");
		h.chooseOption(2);
		GuideRewards.shot(h, WndOptions.class, "imp-confirm-en");
		int score = h.get(() -> Statistics.questScores[3]);
		h.chooseOption(0);
		h.frames(5);
		h.closeWindows();
		h.world("确认一次，检查奖励", () -> {
			h.check(BossRoute.chosen(20) == BossRoute.MECH && !ImpVault.imp().canGuide(), "只能确定一次");
			h.check(matches(Imp.Quest.rewardOptions, types, levels), "六件装备保留种类，各降一级，法杖仍充满");
			TimekeepersHourglass glass = (TimekeepersHourglass) Imp.Quest.rewardOptions.get(0);
			h.check(glass.sandBags == 2 && Reflect.<Integer>get(glass, "chargeCap") == 7, "沙漏砂袋和充能上限一起降级");
			h.check(Statistics.questScores[3] == score && !Imp.Quest.isCompleted() && !Imp.Quest.mirrorUsed
					&& Dungeon.gold == 108 && Dungeon.energy == 23, "不占用镜子，不结算分数，不封存财物");
			Messages.setup(Languages.CHINESE);
		});
		h.saveAndReload();
		h.world("读档后进库", () -> {
			h.check(BossRoute.chosen(20) == BossRoute.MECH && !ImpVault.imp().canGuide()
					&& matches(Imp.Quest.rewardOptions, types, levels), "重载后锁定首领，装备不再降级");
			entrance();
		});
		h.frames(5);
		ImpVault.confirmEntrance(h);
		h.world("宝库终点实物", () -> {
			h.check(Imp.Quest.rewardOptions.isEmpty(), "奖励已放入宝库");
			for (int i = 0; i < types.size(); i++) {
				boolean found = false;
				for (Heap heap : Dungeon.level.heaps.valueList()) {
					for (Item item : heap.items) {
						if (item.getClass() == types.get(i) && item.level() == levels.get(i)-1) found = true;
					}
				}
				h.check(found, "实际落地 " + types.get(i).getSimpleName());
			}
		});
	}
}
