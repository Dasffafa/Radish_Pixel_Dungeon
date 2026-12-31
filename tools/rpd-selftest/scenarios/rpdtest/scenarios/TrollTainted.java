package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.dicemage.spells.InfinitySpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Sewage;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DemonEgg;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual.Cast;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual.Skill;
import java.util.Arrays;
import java.util.HashSet;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class TrollTainted implements Scenario {

	public String describe() { return "喷吐污卵的分档、预警、孵化权重和旧档"; }

	private static Cast plan(H h, int eggs, int volume) {
		TrollGodLevel a = TrollArena.arena();
		Cast c = TrollArena.prepare(0, Skill.EGGS);
		h.require(c.targets.length == eggs && c.volume == volume && c.pools.length == 3, "污卵 " + eggs + "，每处污水 " + volume);
		HashSet<Integer> cells = new HashSet<>();
		for (int p : c.targets) cells.add(p);
		for (int p : c.pools) {
			boolean near = false;
			for (int egg : c.targets) if (a.adjacent(egg,p)) near = true;
			h.check(near && cells.add(p) && Actor.findChar(p) == null && a.passable[p], "污水起点与恶魔卵相邻且互不重叠");
		}
		h.check(cells.equals(new HashSet<>(TrollRitual.area(a, c))), "预警包含卵与污水的所有起点");
		return c;
	}

	private static void settle(H h, Cast c, int n, int v) {
		TrollArena.pending().remove(c);
		c.active = false;
		TrollArena.release(c);
		Sewage gas = (Sewage) Dungeon.level.blobs.get(Sewage.class);
		h.check(TrollBrood.count(true) == n && gas.volume == v*3, "实放 " + n + " 枚和三份 " + v + " 污水");
		for (int p : c.pools) h.check(gas.cur[p] == v, "污水与预告位置及每处数量相符");
		gas.fullyClear();
		for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) if (m instanceof DemonEgg) m.banish();
	}

	public void run(H h) {
		TrollArena.start(h);
		h.world("核对四阶段孵化权重", () -> {
			float[][] expected = {{4,1,0,0,0},{3,1,1,0,0},{2,1,2,0,0},{1,1,1,1,1}};
			float[][] actual = Reflect.getStatic(DemonEgg.class, "HATCH_WEIGHTS");
			h.check(Arrays.deepEquals(expected, actual), "四档各五份，按原案逐个核对");
			TrollArena.hold();
			TrollGodLevel a = TrollArena.arena();
			boolean[] open = a.passable.clone();
			try {
				Cast near = new Cast();
				near.skill = Skill.EGGS;
				near.targets = new int[]{TrollArena.c(2,3), TrollArena.c(5,3), TrollArena.c(8,3),
						TrollArena.c(11,3), TrollArena.c(7,8)};
				Arrays.fill(a.passable, false);
				for (int egg : near.targets) a.passable[egg] = true;
				for (int i = 1; i < 4; i++) a.passable[TrollArena.c(7 + i%2,8 + i/2)] = true;
				Reflect.call(TrollArena.clock(), "planPools", new Class<?>[]{TrollGodLevel.class,Cast.class}, a, near);
				h.check(near.pools.length == 3 && Arrays.stream(near.pools).distinct().count() == 3,
						"只有一枚卵旁有空位时也布满三处污水");
			} finally {
				System.arraycopy(open, 0, a.passable, 0, open.length);
			}
			plan(h, 5, 250);
		});
		h.frames(12);
		h.screenshot("pool-warnings");
		Cast before = h.get(() -> TrollArena.pending().get(0));
		h.saveAndReload();
		h.world("读档重现预告位置，按断手数升档", () -> {
			TrollGodLevel a = TrollArena.arena();
			Cast load = TrollArena.pending().get(0);
			h.check(Arrays.equals(load.targets,before.targets) && Arrays.equals(load.pools,before.pools)
					&& load.volume == 250, "读档不重抽卵位和污水位置");
			settle(h, load, 5, 250);
			TrollBrood.hit(a.part(1), 2000);
			settle(h, plan(h, 8, 500), 8, 500);
			TrollBrood.hit(a.part(2), 2000);
			settle(h, plan(h, 11, 750), 11, 750);
		});
		h.gotoLevel(30, TrollGodLevel.class);
		h.world("身躯先倒下与更新前预警", () -> {
			TrollGodLevel a = TrollArena.arena();
			a.seal();
			TrollArena.hold();
			TrollBrood.hit(a.part(0), 2000);
			h.check(TrollBrood.count(true) == 33 && a.broodStage() == 3, "跨过三条血线分别追加一次十一枚");
			Sewage gas = (Sewage)a.blobs.get(Sewage.class);
			h.check(gas.volume == 3*3*750, "立即追加的三批也各带三处污水");
			gas.fullyClear();
			Cast legacy = new Cast();
			legacy.skill = Skill.SEWAGE;
			legacy.targets = new int[]{TrollArena.c(4,5),TrollArena.c(6,5),TrollArena.c(8,5)};
			TrollArena.release(legacy);
			h.check(gas.volume == 1500, "身躯死亡时旧独立污水保持每处五百");
			plan(h, 11, 750);
		});
		h.gotoLevel(30, TrollGodLevel.class);
		h.world("无限直接处决满血身躯", () -> {
			TrollGodLevel a = TrollArena.arena();
			a.seal();
			TrollArena.hold();
			Reflect.call(new InfinitySpell(), "executeKill", new Class<?>[]{Char.class, Hero.class}, a.part(0), Dungeon.hero);
			h.require(!a.intact(0) && a.intact(1) && a.intact(2), "处决只击破身躯");
			h.check(a.broodStage() == 3, "处决后使用死亡阶段孵化池");
			h.check(TrollBrood.count(true) == 33, "处决与等量致命伤一样，三条血线各结算一次");
			Reflect.set(TrollArena.clock(), "broodStage", 0);
		});
		h.saveAndReload();
		h.check(h.get(() -> TrollArena.arena().broodStage() == 3 && TrollBrood.count(true) == 33),
				"旧处决存档按死亡阶段孵化，读档不补放污卵");
	}
}
