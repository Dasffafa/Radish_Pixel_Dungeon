package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deviloon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deviloon.BlastRune;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;

import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_RuneContact implements Scenario {

	@Override
	public String describe() {
		return "不同恶魔分开引爆，脚下接触、连锁和已触发印记的读档";
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		int first = Arena.c(6, 10), second = Arena.c(10, 16), intercept = Arena.c(13, 16);
		Feedback_RuneShot.cast(h, first);
		h.rest(1);
		h.world("第一名施法者停止行动", () -> passive(first));
		h.placeHero(Arena.c(16, 16));
		Feedback_RuneShot.cast(h, second);
		Rat blocker = Arena.dummy(h, intercept);
		h.world("第二发被截住，只留相邻的三个落点", () -> {
			for (int dx = -1; dx <= 1; dx++) Level.set(intercept + dx + Arena.W, Terrain.WALL);
			Level.set(intercept - 1, Terrain.CHASM);
			Level.set(intercept + 1, Terrain.WALL);
		});
		h.rest(1);
		h.world("两组印记同时存在", () -> {
			passive(second);
			h.check(Feedback_RuneShot.runes().size() == 6, "两个恶魔共留下六枚印记");
			for (int n = -1; n <= 1; n++) {
				Heap heap = Dungeon.level.heaps.get(intercept - Arena.W + n);
				h.check(heap != null && heap.peek() instanceof BlastRune, "印记按实际截击点落下 " + n);
			}
			h.check(blocker.HP == blocker.HT, "印记落地不直接伤害拦截者");
		});
		h.saveAndReload();
		h.world("第一名施法者死亡", () -> ((Deviloon) Actor.findChar(first)).die(this));
		h.rest(1);
		h.world("另一组没有被引爆", () -> {
			boolean separate = Feedback_RuneShot.runes().size() == 3;
			for (Heap heap : Feedback_RuneShot.runes()) separate &= Dungeon.level.adjacent(intercept, heap.pos);
			h.check(separate, "跨存档仍能分清两组印记");
		});
		h.placeHero(intercept - Arena.W - 1);
		h.world("踩到火印后重复触发，立即存档", () -> {
			Dungeon.level.occupyCell(Dungeon.hero);
			Dungeon.level.occupyCell(Dungeon.hero);
		});
		h.saveAndReload();
		h.rest(1);
		h.check(h.get(() -> Feedback_RuneShot.runes().isEmpty() && Dungeon.hero.HP < 300
				&& Actor.findChar(intercept).HP < 500), "读档后脚下印记连锁引爆，英雄和拦截者都受伤");
		h.world("印记落入深渊", () -> {
			int pit = Arena.c(8, 8);
			Level.set(pit, Terrain.CHASM);
			Dungeon.level.drop(new BlastRune(), pit);
			h.check(Dungeon.level.heaps.get(pit) == null && Dungeon.droppedItems.get(Dungeon.depth + 1) == null,
					"深渊不留悬空堆，下一层也不收到印记");
		});
	}

	private void passive(int cell) {
		Deviloon caster = (Deviloon) Actor.findChar(cell);
		caster.state = caster.PASSIVE;
	}
}
