package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DwarfToken;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import rpdtest.H;
import rpdtest.Scenario;

public class ImpVaultRetreat implements Scenario {
	public String describe() { return "只有任务物品时，撤离不被选物窗口卡住"; }

	public void run(H h) {
		ImpVault.enter(h, "COIN", 17);
		h.give(new DwarfToken().quantity(3));
		h.world("没有可带出物品", () -> Dungeon.hero.belongings.armor = null);
		h.use(h.get(() -> Dungeon.hero.belongings.getItem(EscapeCrystal.class)), EscapeCrystal.AC_USE);
		h.frames(4);
		h.chooseOption(0);
		h.waitReady();
		h.check(h.get(() -> Branches.MAIN.equals(Dungeon.branchId) && Imp.Quest.isCompleted()
				&& Dungeon.hero.belongings.getItem(EscapeCrystal.class) == null), "空手返回主线，回收水晶");
	}
}
