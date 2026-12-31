package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Piranha;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.FishFeeder;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Camera;
import rpdtest.H;
import rpdtest.Scenario;

public class BaitBay implements Scenario {

	public String describe() { return "诱饵湾的投饵、引导和读档"; }

	private FishFeeder feeder() {
		return (FishFeeder)Dungeon.level.mobs.stream().filter(FishFeeder.class::isInstance).findFirst().orElse(null);
	}

	private void open(H h, int cell) {
		h.input("点击投饵器", () -> GameScene.handleCell(cell));
		h.frames(10);
		h.require(h.findWindow(WndOptions.class) != null, "投饵确认");
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, Arena.SEED);
		h.setHeroHP(400, 400);
		for (int i = 2; i < Dungeon.layout.stride; i++) {
			h.gotoLevel(i, null);
			if (h.get(() -> feeder() != null)) break;
		}
		h.require(h.get(() -> feeder() != null), "生成诱饵湾");
		int cell = h.get(() -> feeder().pos);
		int bait = h.get(() -> feeder().bait);
		int id = h.get(() -> feeder().fishId);
		int dir = Integer.signum(bait - 2 * h.get(() -> Dungeon.level.width()) - cell);
		h.placeHero(cell - dir);
		h.world("望向水湾", Dungeon::observe);
		h.saveAndReload();
		h.world("全景", () -> Camera.main.zoom(1.5f));
		h.frames(20);
		h.screenshot("room");
		open(h, cell);
		h.screenshot("offer");
		h.chooseOption(1);
		h.frames(6);
		h.check(h.get(() -> feeder() != null && feeder().fishId == id && Actor.findById(id) instanceof Piranha), "取消保留原鱼和装置");
		open(h, cell);
		h.chooseOption(0);
		h.waitReady();
		h.check(h.get(() -> feeder() == null && ((Piranha)Actor.findById(id)).buff(Piranha.BayBait.class) != null), "投饵后向下湾移动");
		h.saveAndReload();
		for (int i = 0; i < 5 && h.get(() -> ((Piranha)Actor.findById(id)).pos != bait); i++) h.rest(1);
		h.require(h.get(() -> ((Piranha)Actor.findById(id)).pos == bait), "绕过石墙到达饵点");
		h.world("投饵后", () -> Camera.main.zoom(1.5f));
		h.frames(20);
		h.screenshot("feeding");
		float left = h.get(() -> ((Piranha)Actor.findById(id)).buff(Piranha.BayBait.class).cooldown());
		h.check(left >= 7 && left <= 8, "到达开始计八回合 " + left);
		h.rest(3);
		h.saveAndReload();
		h.check(h.get(() -> ((Piranha)Actor.findById(id)).pos == bait && feeder() == null
				&& ((Piranha)Actor.findById(id)).buff(Piranha.BayBait.class).cooldown() == left - 3), "进食读档不延长");
		h.rest(6);
		h.check(h.get(() -> ((Piranha)Actor.findById(id)).buff(Piranha.BayBait.class) == null), "进食结束");
	}
}
