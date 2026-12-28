package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.levels.SmallGrassMiniLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.MossRoute;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialStairs;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Gizmo;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.List;

public class MossRouteCase implements Scenario {
	public String describe() { return "新局苔藓入口与出口逐端配对，读档、回头、取消和确认离开"; }

	private static void cross(H h, String branch, int depth) {
		int stair = h.get(() -> {
			for (LevelTransition t : Dungeon.level.transitions) {
				if (branch.equals(t.destBranch) && t.destDepth == depth) return t.cell();
			}
			return -1;
		});
		h.require(stair >= 0, "找到通往 " + branch + " " + depth + " 的楼梯");
		h.placeHero(stair);
		h.tap(stair);
		h.waitReady();
		h.require(h.findWindow(WndOptions.class) == null, "其他楼梯不弹离开确认");
		h.closeWindows();
		h.check(h.get(() -> branch.equals(Dungeon.branchId) && depth == Dungeon.depth), "实际到达 " + branch + " " + depth);
	}

	private static void choose(H h, String key) {
		WndOptions window = h.findWindow(WndOptions.class);
		h.require(window != null, "离开选择可见");
		Feedback_ChallengeTouch.tap(h, h.get(() -> {
			String text = Messages.get(SmallGrassMiniLevel.class, key);
			List<Gizmo> controls = Reflect.get(window, "members");
			for (Gizmo control : controls) {
				if (control instanceof RedButton && ((RedButton) control).text().equals(text)) {
					RedButton button = (RedButton) control;
					h.check(button.active && button.reqHeight() <= button.height(), "按钮完整可点 " + text);
					return button.camera().cameraToScreen(button.centerX(), button.centerY());
				}
			}
			throw new AssertionError("缺少选项 " + key);
		}));
		h.frames(8);
		h.waitReady();
	}

	static void leave(H h, MossRoute route) {
		int stair = h.get(() -> Dungeon.level.requireTransition(route.exitLink).cell());
		h.placeHero(stair);
		float now = h.get(Actor::now);
		h.input("踩在单向出口选择离开", () -> GameScene.handleCell(stair));
		h.frames(12);
		h.screenshot("moss-confirm");
		choose(h, "exit_no");
		h.check(h.get(() -> Actor.now() == now && Dungeon.depth == 2 && Branches.MOSS.equals(Dungeon.branchId)
				&& Dungeon.hero.pos == stair) && h.findWindow(WndOptions.class) == null, "留在原位且不消耗回合");
		h.saveAndReload();
		h.input("重载后再次选择楼梯", () -> GameScene.handleCell(stair));
		h.frames(12);
		choose(h, "exit_yes");
		h.closeWindows();
		h.require(h.get(() -> Dungeon.depth == route.exit && Branches.MAIN.equals(Dungeon.branchId)), "返回入口下一层");
		h.check(h.get(() -> {
			LevelTransition t = Dungeon.level.requireTransition(route.exitLink);
			return t.destDepth == 2 && Branches.MOSS.equals(t.destBranch)
					&& SpecialStairs.of(Dungeon.level, t).oneWay && t.cell() == Dungeon.hero.pos;
		}), "到达配对落点，仍是单向门");
		h.saveAndReload();
		h.tryTap(h.heroPos());
		h.check(h.get(() -> Dungeon.depth == route.exit && Branches.MAIN.equals(Dungeon.branchId))
				&& h.findWindow(WndOptions.class) == null, "重载后落点不能反向进入");
	}

	static void journey(H h, MossRoute route) {
		long seed = 141839;
		while (MossRoute.forSeed(seed) != route) seed++;
		h.newGame(HeroClasses.WARRIOR, DungeonSeed.convertToCode(seed));
		h.setHeroHP(500, 500);
		h.check(h.get(() -> Dungeon.mossRoute == route && Dungeon.mossRoute == MossRoute.forSeed(Dungeon.seed)),
				"新局路线由种子确定 " + route.entrance);
		h.gotoLevel(route.entrance, null);
		h.saveAndReload();
		h.require(h.get(() -> Dungeon.mossRoute == route && Dungeon.level.requireTransition(route.entranceLink).destDepth == 1),
				"读档后入口指向苔藓一层");
		cross(h, Branches.MOSS, 1);
		h.saveAndReload();
		cross(h, Branches.MAIN, route.entrance);
		cross(h, Branches.MOSS, 1);
		cross(h, Branches.MOSS, 2);
		leave(h, route);
	}

	public void run(H h) {
		Bundle old = new Bundle();
		h.check(MossRoute.read(old) == MossRoute.SECOND, "经典档无记录沿用第二层");
		FloorLayout.EXPANDED.store(old);
		h.check(MossRoute.read(old) == MossRoute.SECOND, "扩层旧档无记录仍沿用第二层");
		for (MossRoute route : MossRoute.values()) {
			route.store(old);
			h.check(MossRoute.read(old) == route && route.exit == route.entrance + 1,
					"保存路线 " + route.entrance + " 到 " + route.exit);
		}
		journey(h, MossRoute.FOURTH);
	}
}
