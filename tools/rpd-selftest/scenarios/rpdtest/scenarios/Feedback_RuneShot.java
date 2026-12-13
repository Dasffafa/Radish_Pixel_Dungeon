package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deviloon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deviloon.BlastRune;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import java.util.ArrayList;

import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_RuneShot implements Scenario {

	@Override
	public String describe() {
		return "火印恶魔蓄力锁定原格，空地、遮挡与深渊都按实际落点布印";
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		int origin = Arena.c(6, 10), target = Arena.c(10, 10);
		cast(h, origin);
		h.placeHero(Arena.c(10, 14));
		h.world("落点周围只留三块地", () -> {
			for (int dx = -1; dx <= 1; dx++) {
				Level.set(target + dx + Arena.W, Terrain.CHASM);
				if (dx != 0) Level.set(target + dx - Arena.W, Terrain.WALL);
			}
			Level.set(target, Terrain.GRASS);
		});
		h.saveAndReload();
		h.check(h.get(() -> ((Deviloon) Actor.findChar(origin)).blastCharged), "读档仍在蓄力");
		h.rest(1);
		h.world("原目标已离开，检查落点", () -> {
			h.check(!((Deviloon) Actor.findChar(origin)).blastCharged, "释放后结束蓄力");
			h.check(Dungeon.level.map[target] != Terrain.GRASS, "空地也沿弹道焚草");
			ArrayList<Heap> runes = runes();
			h.check(runes.size() == 3, "三块可用地各落一个印，实际 " + runes.size());
			for (Heap heap : runes) {
				h.check(Dungeon.level.adjacent(target, heap.pos) && !Dungeon.level.pit[heap.pos]
						&& !Dungeon.level.solid[heap.pos], "火印环绕原落点且避开墙和深渊 " + heap.pos);
			}
		});
		h.screenshot("dodged");
		h.rest(1);
		h.check(h.get(() -> runes().size() == 3), "空地上的火印不自行爆炸");
	}

	static void cast(H h, int origin) {
		Deviloon caster = h.spawn(new Deviloon(), origin);
		h.world("火印恶魔锁定英雄", () -> {
			caster.state = caster.HUNTING;
			caster.aggro(Dungeon.hero);
		});
		h.rest(1);
		h.require(h.get(() -> caster.blastCharged), "实战第一回合蓄力");
	}

	static ArrayList<Heap> runes() {
		ArrayList<Heap> result = new ArrayList<>();
		for (Heap heap : Dungeon.level.heaps.valueList()) {
			for (Item item : heap.items) if (item instanceof BlastRune) result.add(heap);
		}
		return result;
	}
}
