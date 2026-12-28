package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import java.util.List;
import rpdtest.H;
import rpdtest.HarnessLogger;
import rpdtest.Scenario;

public class BranchArrival implements Scenario {
	public String describe() { return "经同一座楼梯首访、折返、读档和重访，区分支线与主线最深层"; }

	private void cross(H h, String branch, int depth, boolean first) {
		int stair = h.get(() -> {
			for (LevelTransition t : Dungeon.level.transitions) {
				if (branch.equals(t.destBranch) && t.destDepth == depth) return t.cell();
			}
			return -1;
		});
		h.require(stair >= 0, "找到通往 " + branch + " " + depth + " 的楼梯");
		h.placeHero(stair);
		int before = HarnessLogger.gameLineCount();
		h.tap(stair);
		h.waitReady();
		h.closeWindows();
		h.require(h.get(() -> branch.equals(Dungeon.branchId) && depth == Dungeon.depth), "到达目标楼层");
		List<String> lines = HarnessLogger.gameLines();
		String log = String.join("\n", lines.subList(before, lines.size()));
		String wanted = arrival(first ? "descend" : "return", branch, depth);
		String wrong = arrival(first ? "return" : "descend", branch, depth);
		h.check(log.contains(wanted) && !log.contains(wrong), "过场只显示本次提示 " + wanted + " 实际 " + log);
	}

	private String arrival(String key, String branch, int depth) {
		if (Branches.MAIN.equals(branch)) return Messages.get(GameScene.class, key, depth);
		return Messages.get(GameScene.class, key + "_branch", Branches.get(branch).getLocalizedName(), depth);
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "RPDTEST");
		h.setHeroHP(500, 500);
		h.gotoLevel(9, null);
		cross(h, Branches.CONVICT, 1, true);
		h.screenshot("first-side");
		cross(h, Branches.MAIN, 9, false);
		h.saveAndReload();
		cross(h, Branches.CONVICT, 1, false);
		h.screenshot("repeat-side");
		cross(h, Branches.MAIN, 9, false);
		cross(h, Branches.MAIN, 10, true);
		cross(h, Branches.MAIN, 9, false);
		cross(h, Branches.MAIN, 10, false);
	}
}
