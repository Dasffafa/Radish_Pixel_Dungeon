package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Guard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.RollBell;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Camera;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.Runestone;
import rpdtest.H;
import rpdtest.Scenario;

public class RollCall implements Scenario {

	public String describe() { return "夜间点名、引路与读档"; }

	private RollBell bell() {
		return (RollBell)Dungeon.level.mobs.stream().filter(RollBell.class::isInstance).findFirst().orElse(null);
	}

	private void open(H h, int cell) {
		h.input("点击铃铛", () -> GameScene.handleCell(cell));
		h.frames(10);
		h.require(h.findWindow(WndOptions.class) != null, "拉铃确认");
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, Arena.SEED);
		h.setHeroHP(400, 400);
		for (int i = 2; i < Dungeon.layout.stride; i++) {
			h.gotoLevel(Dungeon.layout.stride + i, null);
			if (h.get(() -> bell() != null)) break;
		}
		h.require(h.get(() -> bell() != null), "生成夜间点名");
		int cell = h.get(() -> bell().pos);
		int id = h.get(() -> bell().guardId);
		int post = h.get(() -> ((Guard)Actor.findById(id)).pos);
		int width = h.get(() -> Dungeon.level.width());
		int dir = Integer.signum(post - cell);
		int chest = post + dir;
		h.placeHero(cell - dir);
		h.world("从入口观察石墙", Dungeon::observe);
		h.saveAndReload();
		h.frames(12);
		h.check(h.get(() -> !Dungeon.level.heroFOV[post] && Dungeon.level.heaps.get(chest).type == Heap.Type.CHEST
				&& Dungeon.level.heaps.get(chest).peek() instanceof Runestone), "无灵视时石墙挡住狱卒和身后的符石箱");
		open(h, cell);
		h.screenshot("offer");
		h.chooseOption(1);
		h.frames(5);
		h.check(h.get(() -> bell() != null && bell().guardId == id), "取消不消耗铃铛");
		open(h, cell);
		h.chooseOption(0);
		h.waitReady();
		h.check(h.get(() -> bell() == null && ((Guard)Actor.findById(id)).pos < post), "上廊应铃");
		h.walkTo(cell + width);
		h.walkTo(cell + 2 * width + dir);
		// 避开上廊尽头能瞥到的墙角，排除狱卒正常发现英雄的随机结果。
		h.walkTo(cell + 2 * width + 2 * dir);
		h.saveAndReload();
		h.world("灵视核对狱卒的位置", () -> {
			Buff.affect(Dungeon.hero, MindVision.class, 20f);
			Dungeon.observe();
			Camera.main.zoom(1.25f);
		});
		h.frames(15);
		h.screenshot("route");
		h.rest(2);
		h.check(h.get(() -> ((Guard)Actor.findById(id)).pos == cell - width * 2), "上方铃点");
		for (int turn = 0; turn < 7; turn++) {
			h.rest(1);
			h.check(h.get(() -> !((Guard)Actor.findById(id)).fieldOfView[Dungeon.hero.pos]), "返程视野外 " + turn);
		}
		h.check(h.get(() -> {
			Guard guard = (Guard)Actor.findById(id);
			h.note("guard " + guard.pos + " post " + post + " state " + guard.state);
			return guard.pos == post && guard.state == guard.SLEEPING && guard.buff(RollBell.Patrol.class) == null;
		}), "未发现英雄则原路回岗");
	}
}
