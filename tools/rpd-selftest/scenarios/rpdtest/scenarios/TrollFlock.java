package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Wheelchair;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfFlock;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class TrollFlock implements Scenario {
	public String describe() { return "封门前的羊群不能占位，轮椅不能跳出场地"; }

	public void run(H h) {
		Arena.start(h, HeroClasses.MOONLIGHT);
		h.world("扩层", () -> Dungeon.layout = FloorLayout.EXPANDED);
		h.gotoLevel(30, TrollGodLevel.class);
		TrollGodLevel m = TrollArena.arena();
		h.world("向首行投羊群符石", () -> {
			Reflect.call(new StoneOfFlock(), "activate", new Class<?>[]{int.class}, TrollArena.c(10,1));
			h.require(Actor.findChar(TrollArena.c(10,1)) != null, "内场确实产生羊群");
			h.check(Actor.findChar(m.anchor(0)) == null, "羊群不挤占身躯位置");
			Rat stray = new Rat();
			stray.pos = m.anchor(0);
			GameScene.add(stray);
			m.seal();
			h.check(m.passable[stray.pos] && stray.isAlive() && Actor.findChar(stray.pos) == stray,
					"战前已有的占位者移回内场");
			h.check(m.part(0) != null && Actor.findChar(m.anchor(0)) == m.part(0), "封门后身躯独占锚点");
			TrollArena.hold();
		});
		h.frames(4);
		int from = TrollArena.c(1,1);
		h.placeHero(from);
		h.use(h.get(() -> Wheelchair.equippedOn(Dungeon.hero)), Wheelchair.AC_RIDE);
		h.input("跳向巨手内部", () -> GameScene.handleCell(from-2*m.width()));
		h.frames(5);
		h.check(h.findWindow(WndOptions.class) == null && h.heroPos() == from, "轮椅不会把巨手当成可跳入的深渊");
		h.closeWindows();
	}
}
