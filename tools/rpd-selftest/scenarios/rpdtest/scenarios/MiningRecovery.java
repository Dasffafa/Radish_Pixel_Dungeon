package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Scenario;

public class MiningRecovery implements Scenario {
	public String describe() { return "矿洞旧档没有实体镐子时仍能挖矿、取消离开和正常结算"; }

	public void run(H h) {
		MiningPickaxe.accept(h);
		MiningPickaxe.enter(h);
		h.world("模拟旧版已消耗的任务镐子", () -> {
			Dungeon.hero.belongings.getItem(Pickaxe.class).detachAll(Dungeon.hero.belongings.backpack);
		});
		h.saveAndReload();
		MiningPickaxe.exit(h);
		h.screenshot("lost-pick");
		h.chooseOption(1);
		h.waitReady();
		h.check(h.get(() -> Dungeon.level instanceof MiningLevel && !Blacksmith.Quest.completed()), "取消后留在矿洞");
		int cell = h.heroPos() + 1;
		h.world("相邻墙壁有暗金", () -> {
			Level.set(cell, Terrain.WALL_DECO);
			GameScene.updateMap(cell);
		});
		h.tap(cell);
		h.waitReady();
		h.check(h.get(() -> Dungeon.hero.belongings.getItem(DarkGold.class) != null
				&& Dungeon.level.map[cell] == Terrain.EMPTY_DECO), "无镐旧档可以继续挖矿");
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.belongings.getItem(Pickaxe.class) == null), "挖矿未生成额外装备");
		MiningPickaxe.exit(h);
		h.chooseOption(0);
		h.waitReady();
		h.closeWindows();
		h.saveAndReload();
		h.check(h.get(() -> Blacksmith.Quest.completed() && Dungeon.depth == Blacksmith.Quest.entranceDepth()
				&& Blacksmith.Quest.favor == 50 && Statistics.questScores[2] == 50), "回到铁匠所在楼层并按实际进度结算");
		h.check(h.get(() -> Blacksmith.Quest.pickaxe == null && Pickaxe.miningTool(Dungeon.hero) == null
				&& Dungeon.hero.belongings.getItem(DarkGold.class) == null), "无重复回购、临时镐子或多余的暗金");
	}
}
