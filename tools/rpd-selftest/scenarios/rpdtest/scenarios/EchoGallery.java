package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.EchoStone;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.EchoStone.Vein;
import com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import rpdtest.H;
import rpdtest.Scenario;

public class EchoGallery implements Scenario {
	public String describe() { return "听石廊回响、矿脉、消耗和读档"; }

	public static class Listener extends Rat {
		int heard = -1;
		@Override public void beckon(int cell) { heard = cell; }
	}

	private int find(Class<?> type, boolean rich) {
		for (Mob mob : Dungeon.level.mobs) {
			if (type.isInstance(mob) && (!(mob instanceof Vein) || ((Vein)mob).rich == rich)) return mob.pos;
		}
		return -1;
	}

	private void open(H h, int pos) {
		h.placeHero(pos + (Actor.findChar(pos+Dungeon.level.width()) instanceof EchoStone ? 1 : Dungeon.level.width()));
		h.world("观察矿脉", Dungeon::observe);
		h.input("点击机关", () -> GameScene.handleCell(pos));
		h.frames(12);
		h.require(h.findWindow(WndOptions.class) != null, "显示选择");
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, Arena.SEED);
		h.setHeroHP(600, 600);
		for (int i = 2; i < Dungeon.layout.stride; i++) {
			h.gotoLevel(2 * Dungeon.layout.stride + i, null);
			if (h.get(() -> find(EchoStone.class, false) != -1)) break;
		}
		int stone = h.get(() -> find(EchoStone.class, false));
		int rich = h.get(() -> find(Vein.class, true));
		int poor = h.get(() -> find(Vein.class, false));
		h.require(stone >= 0 && rich >= 0 && poor >= 0, "找到矿脉和听音石");
		h.placeHero(stone + Dungeon.level.width());
		h.world("观察房间", Dungeon::observe);
		h.saveAndReload();
		h.frames(40);
		h.screenshot("veins");
		h.check(h.get(() -> find(Vein.class, true) == rich), "保存真矿脉");
		open(h, poor);
		h.screenshot("dig");
		h.chooseOption(1);
		h.check(h.get(() -> Actor.findChar(poor) instanceof Vein), "离开不耗矿脉");
		open(h, poor);
		h.chooseOption(0);
		h.waitReady();
		h.check(h.get(() -> Actor.findChar(poor) == null && Dungeon.level.heaps.get(poor) == null), "空矿脉无掉落");
		Listener listener = new Listener();
		listener.state = listener.PASSIVE;
		h.spawn(listener, stone + 2 * Dungeon.level.width());
		open(h, stone);
		h.screenshot("offer");
		h.chooseOption(0);
		h.waitReady();
		h.frames(6);
		h.screenshot("echo");
		h.check(listener.heard == stone, "附近敌人听见响声");
		h.check(h.get(() -> Actor.findChar(stone) == null && find(Vein.class, true) == rich), "敲击不消耗真矿脉");
		open(h, rich);
		h.chooseOption(0);
		h.waitReady();
		h.saveAndReload();
		h.check(h.get(() -> {
			Heap reward = Dungeon.level.heaps.get(rich);
			return find(Vein.class, true) < 0 && find(Vein.class, false) < 0 && find(EchoStone.class, false) < 0
					&& reward != null && reward.peek() instanceof EnergyCrystal && reward.peek().quantity() == 2;
		}), "读档无重复奖励，真矿脉留下两点能量");
		h.spawn(new EchoStone(), stone);
		Vein direct = new Vein();
		direct.rich = true;
		h.spawn(direct, poor);
		open(h, poor);
		h.chooseOption(0);
		h.waitReady();
		h.check(h.get(() -> find(EchoStone.class, false) < 0 && Dungeon.level.heaps.get(poor) != null),
				"不敲石也能挖到水晶，此后不能再敲");
	}
}
