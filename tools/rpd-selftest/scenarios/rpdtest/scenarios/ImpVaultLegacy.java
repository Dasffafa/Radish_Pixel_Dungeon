package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DwarfToken;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfMight;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndImp;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ImpVaultLegacy implements Scenario {
	public String describe() { return "旧代币存档、新任务评分和商店门槛"; }

	public void run(H h) {
		Arena.start(h);
		h.world("读取缺少小恶魔记录的任务列表", () -> {
			Imp.Quest.entranceDepth = 17;
			Imp.Quest.pendingStatue = true;
			Imp.Quest.reward = new RingOfMight();
			Imp.Quest.restoreFromBundle(new Bundle());
			h.check(Imp.Quest.entranceDepth == 0 && !Imp.Quest.pendingStatue && Imp.Quest.reward == null,
					"没有小恶魔记录时不继承前一局的宝库、雕像和奖励");
		});
		h.world("恢复没有 old_quest 字段的旧任务", () -> {
			Bundle quests = new Bundle();
			Bundle node = new Bundle();
			node.put("spawned", true);
			node.put("given", true);
			node.put("alternative", false);
			node.put("reward", new RingOfMight());
			quests.put("demon", node);
			Imp.Quest.restoreFromBundle(quests);
		});
		h.spawn(new Imp(), Arena.c(11, 10));
		h.saveAndReload();
		h.check(h.get(() -> Imp.Quest.isOld() && Imp.Quest.given() && Imp.Quest.reward instanceof RingOfMight),
				"旧档保留原任务及戒指");
		h.give(new DwarfToken().quantity(4));
		h.world("提交四枚魔像代币", () -> ImpVault.imp().interact(Dungeon.hero));
		h.frames(45);
		WndImp old = h.findWindow(WndImp.class);
		h.require(old != null, "旧版奖励窗");
		h.get(() -> {
			Reflect.call(old, "onSelect", new Class<?>[]{int.class}, 0);
			return true;
		});
		h.waitReady();
		h.check(h.get(() -> Imp.Quest.earnedShop() && Dungeon.hero.belongings.getItem(RingOfMight.class) != null
				&& Dungeon.hero.belongings.getItem(DwarfToken.class) == null), "旧任务领取戒指且开店");
		h.world("新任务分数门槛", () -> {
			for (int score : new int[]{50, 250, 500, 950, 1000, 2000, 3000}) {
				Imp.Quest.reset();
				Reflect.setStatic(Imp.Quest.class, "spawned", true);
				Reflect.setStatic(Imp.Quest.class, "given", true);
				Statistics.questScores[3] = -100;
				Imp.Quest.complete(score);
				Imp.Quest.complete(4000);
				h.check(Imp.Quest.earnedShop() == (score >= 1000), "按原始分开店 " + score);
				h.check(Statistics.questScores[3] == score - 100, "扣分只计入排行且不重复计分 " + score);
			}
		});
	}
}
