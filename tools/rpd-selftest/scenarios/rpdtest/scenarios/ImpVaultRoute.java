package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DwarfToken;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import rpdtest.H;
import rpdtest.Scenario;

public class ImpVaultRoute implements Scenario {
	public String describe() { return "宝库根据唯一返程楼梯恢复入口，拒绝冲突的档案"; }

	private static void reject(H h, String what) {
		try {
			Imp.Quest.restoreVaultEntrance(Dungeon.level);
			h.check(false, what);
		} catch (Dungeon.IncompatibleSaveException expected) {
			h.check(Dungeon.hero.belongings.getItem(EscapeCrystal.class) != null, what);
		}
	}

	public void run(H h) {
		ImpVault.enter(h, "COIN", 20);
		int entrance = h.get(() -> Imp.Quest.entranceDepth);
		h.world("校验返程资料", () -> {
			LevelTransition exit = Dungeon.level.requireTransition("vault:main-" + entrance);
			Imp.Quest.entranceDepth = entrance == 23 ? 22 : 23;
			reject(h, "任务入口与地图冲突时禁止载入，水晶不消失");
			Imp.Quest.reset();
			Dungeon.level.transitions.add(exit);
			reject(h, "重复的返程链接不能用于恢复");
			Dungeon.level.transitions.remove(exit);
			exit.direction = LevelTransition.Direction.DOWN;
			reject(h, "返程方向不符时不能恢复");
			exit.direction = LevelTransition.Direction.UP;
			h.check(!Imp.Quest.given() && Imp.Quest.entranceDepth == 0, "拒绝时未改写委托");
		});
		h.saveAndReload();
		h.check(h.get(() -> Imp.Quest.given() && Imp.Quest.entranceDepth == entrance
				&& Dungeon.floorScalingDepth() == Dungeon.layout.rules(entrance)), "任务记录缺失时从楼梯恢复入口和区域强度");
		h.saveAndReload();
		h.give(new DwarfToken().quantity(3));
		ImpVault.leave(h);
		h.check(h.get(() -> Imp.Quest.isCompleted() && Dungeon.depth == entrance
				&& Dungeon.hero.belongings.getItem(EscapeCrystal.class) == null), "再次存读后正常交付并回到原层");
	}
}
