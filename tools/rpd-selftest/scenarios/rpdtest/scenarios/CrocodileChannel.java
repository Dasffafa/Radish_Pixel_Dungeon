package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.levels.CrocodileAmbush;
import rpdtest.Reflect;
import rpdtest.H;
import rpdtest.Scenario;

import static rpdtest.scenarios.CrocodileDive.*;
import static rpdtest.scenarios.RegionBossSupport.*;

public class CrocodileChannel implements Scenario {

	public String describe() { return "弯曲水域的八向距离，同水域先按步数再按直线距离出水"; }

	@Override
	public void run(H h) {
		int step = pool(h);
		SewerCrocodile first = h.get(() -> find(SewerCrocodile.class));
		int start = first.pos;
		int w = h.get(() -> Dungeon.level.width());
		move(h, start + 4*step + w);
		h.world("其他水潭更近，当前水潭只能横向移动", () -> {
			// 只保留下面设定的水格，避免地图外围水道把两个水潭接通。
			for (int cell = 0; cell < Dungeon.level.length(); cell++) {
				if (Dungeon.level.water[cell]) Level.set(cell, Terrain.EMPTY);
			}
			Level.set(start, Terrain.WATER);
			Level.set(start + w, Terrain.WATER);
			Level.set(start + 2*step, Terrain.WATER);
			Level.set(start + 3*step, Terrain.EMPTY);
			Level.set(start + 4*step, Terrain.EMPTY);
			hit(first, 1);
			h.check(!hidden(), "相同步数，直线更近或另一片水更近都不算");
			Level.set(start + step + w, Terrain.WATER);
			Dungeon.level.heroFOV[start] = false;
			first.time = Actor.now() + .25f;
			hit(first, 1);
			h.check(hidden(), "弹道第一格干，斜向连通水格能靠近一步也下潜");
		});
		if (h.get(CrocodileDive::hidden)) {
			advance(h, 1);
			h.check(h.get(() -> CrocodileOpening.occurrences("unseen") == 0), "岸上不提示水里有动静");
			advance(h, 1);
			h.world("空坑", () -> {
				h.check(first.pos == start + 3*step + w && first.inWater(), "从新水坑冒头，实际 " + first.pos + "，预计 " + (start + 3*step + w));
				h.check(Dungeon.hero.HP == 1000 && !Dungeon.hero.rooted, "掘坑没有额外咬合");
			});
		}
		h.world("换场", () -> hit(first, 500));
		diagonal(h, resetPool(h), true);
		diagonal(h, resetPool(h), false);
		h.world("同片水域内按步数再按直线距离选点", () -> {
			Level level = Dungeon.level;
			int center = level.length() / 2 + level.width() / 4;
			boolean[] water = new boolean[level.length()];
			int diagonal = center + 3*w + 3;
			int straight = center + 4;
			for (int cell : new int[]{diagonal, straight, center+1, center+3*w}) Level.set(cell, Terrain.EMPTY);
			water[diagonal] = water[straight] = true;
			h.check(landing(water, center) == diagonal, "三步斜角优于直线四步和相邻陆地");
			water[center+3*w] = true;
			h.check(landing(water, center) == center+3*w, "同为三步时取直线较短者");
		});
	}

	private static int landing(boolean[] water, int center) {
		try {
			return (int) Reflect.method(CrocodileAmbush.class, "landing", Level.class, boolean[].class, int.class, boolean.class)
					.invoke(null, Dungeon.level, water, center, false);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private void diagonal(H h, int step, boolean forwardWet) {
		SewerCrocodile boss = h.get(() -> find(SewerCrocodile.class));
		int start = boss.pos;
		int w = h.get(() -> Dungeon.level.width());
		int near = start + step;
		int forward = near + w;
		int bank = start + 2*step + w;
		move(h, bank);
		h.world("英雄占据坑位", () -> {
			Level.set(start, Terrain.WATER);
			Level.set(near, Terrain.WATER);
			Level.set(forward, forwardWet ? Terrain.WATER : Terrain.EMPTY);
			Level.set(start + 2*step, Terrain.EMPTY);
			Level.set(start + 3*step, Terrain.EMPTY);
			Level.set(bank, Terrain.EMPTY);
			Ballistica out = new Ballistica(start, bank, Ballistica.STOP_TARGET);
			Ballistica back = new Ballistica(bank, start, Ballistica.STOP_TARGET);
			h.require(out.path.get(out.dist-1) == forward && back.path.get(1) == near, "正反向弹道取整不同");
			boss.time = Actor.now() + .25f;
			hit(boss, 1);
			h.check(hidden(), "有更近的水格，击中后立即下潜");
		});
		if (!h.get(CrocodileDive::hidden)) return;
		advance(h, 2);
		h.world("斜向掘坑", () -> {
			h.require(!hidden() && Dungeon.level.water[bank] && Actor.findChar(bank) == Dungeon.hero, "英雄没有被挤走");
			h.check(boss.pos == (forwardWet ? forward : near) && boss.inWater(),
					forwardWet ? "同为一步时优先取正邻格" : "前一格干则取同水域邻格");
			h.check(Dungeon.hero.HP == 1000 && !Dungeon.hero.rooted, "只掘坑不伏击");
			hit(boss, 500);
		});
	}
}
