package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.TestArenaLevel;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Flashbang;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Scenario;

public class FlashSight implements Scenario {
	private static final int CENTER = Arena.c(14, 10);

	@Override public String describe() { return "闪光弹按爆炸时的距离和遮挡致盲、残废，覆盖睡眠与读档"; }

	@Override public void run(H h) {
		Arena.start(h);
		fresh(h, false);
		h.gotoLevel(1, TestArenaLevel.class);
		fresh(h, true);
		h.gotoLevel(1, TestArenaLevel.class);
		walls(h);
		h.gotoLevel(1, TestArenaLevel.class);
		enhanced(h);
	}

	private static Rat sleeping(H h, int cell) {
		Rat rat = new Rat();
		rat.state = rat.SLEEPING;
		rat.HT = rat.HP = 100;
		return h.spawn(rat, cell);
	}

	private static void expect(H h, Rat rat, int turns, String label) {
		Blindness blind = rat.buff(Blindness.class);
		Cripple cripple = rat.buff(Cripple.class);
		float b = blind == null ? 0 : blind.cooldown();
		float c = cripple == null ? 0 : cripple.cooldown();
		h.check(b == turns && c == turns, label + " 应致盲、残废 " + turns + " 回合，实测 " + b + "、" + c);
	}

	private static void fresh(H h, boolean reload) {
		for (int i = 0; i <= 3; i++) sleeping(h, CENTER - i);
		if (reload) h.saveAndReload();
		String step = reload ? "读档" : "入场";
		h.world(step + "后怪物尚未行动就引爆", () -> {
			Rat[] rats = new Rat[4];
			for (int i = 0; i <= 3; i++) {
				rats[i] = (Rat)Actor.findChar(CENTER-i);
				h.require(rats[i].state == rats[i].SLEEPING, "目标仍在睡觉");
			}
			new Flashbang().explode(CENTER);
			for (int i = 0; i <= 3; i++) {
				expect(h, rats[i], 16 - 4*i, step + "后距离 " + i);
				h.check((rats[i].HP < rats[i].HT) == (i <= 1), "爆炸只伤及中心和相邻格，距离 " + i);
			}
			h.check(Dungeon.hero.buff(Blindness.class) == null && Dungeon.hero.buff(Cripple.class) == null, "四格外不致盲、不残废");
		});
		h.frames(8);
		h.screenshot(reload ? "reload" : "fresh");
	}

	private static void enhanced(H h) {
		Rat edge = sleeping(h, Arena.c(14, 14));
		Rat outside = sleeping(h, Arena.c(14, 15));
		h.world("强化一级，闪光范围扩大一格", () -> {
			Flashbang bomb = new Flashbang();
			bomb.level(1);
			bomb.explode(CENTER);
			expect(h, edge, 4, "强化后距离四格");
			expect(h, outside, 0, "强化后距离五格");
			h.check(edge.HP == edge.HT && Dungeon.hero.buff(Blindness.class) != null
					&& Dungeon.hero.buff(Cripple.class) != null, "边缘只有闪光，英雄也受影响");
		});
	}

	private static void walls(H h) {
		int w = h.get(() -> Dungeon.level.width());
		Rat closed = sleeping(h, CENTER - 3*w);
		Rat opened = sleeping(h, CENTER + 3*w);
		h.setTerrain(CENTER + 2*w, Terrain.WALL);
		h.world("记录两只老鼠上一次行动时的视野", () -> {
			for (Rat rat : new Rat[]{closed, opened}) {
				rat.fieldOfView = new boolean[Dungeon.level.length()];
				Dungeon.level.updateFieldOfView(rat, rat.fieldOfView);
			}
			h.require(closed.fieldOfView[CENTER] && !opened.fieldOfView[CENTER], "北边原本能看见，南边原本被挡");
		});
		h.setTerrain(CENTER - 2*w, Terrain.WALL);
		h.setTerrain(CENTER + 2*w, Terrain.EMPTY);
		h.world("视野交换后立即爆炸", () -> {
			new Flashbang().explode(CENTER);
			expect(h, closed, 0, "刚被挡住");
			expect(h, opened, 4, "刚打开视线");
		});
	}
}
