package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DwarfToken;
import rpdtest.H;
import rpdtest.Scenario;

public class ImpVaultPartial implements Scenario {
	public String describe() { return "不带雕像提前撤离"; }

	public void run(H h) {
		ImpVault.enter(h, "DWARF", 20);
		h.give(new DwarfToken().quantity(3));
		ImpVault.leave(h);
		h.check(h.get(() -> Imp.Quest.isCompleted() && !Imp.Quest.pendingStatue && !Imp.Quest.earnedShop()),
				"低分没有商店和雕像选项");
		h.saveAndReload();
		h.check(h.get(() -> Imp.Quest.isCompleted() && !Imp.Quest.earnedShop()), "撤离结果已保存");
	}
}
