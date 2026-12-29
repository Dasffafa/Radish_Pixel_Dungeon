package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Scenario;

public class MobMovement implements Scenario {
	public String describe() { return "追击重算与游荡复用、宝库调查、逃跑占位和危险地形"; }

	private static int at(int x, int y) { return Arena.c(10+x, 10+y); }

	public static class Walker extends Rat {
		boolean toward(int cell) {
			fieldOfView = new boolean[Dungeon.level.length()];
			Dungeon.level.updateFieldOfView(this, fieldOfView);
			return getCloser(cell);
		}

		boolean retreat() {
			state = FLEEING;
			fieldOfView = new boolean[Dungeon.level.length()];
			Dungeon.level.updateFieldOfView(this, fieldOfView);
			return getFurther(Dungeon.hero.pos);
		}

		int remaining() { return path == null ? -1 : path.size(); }
		boolean changedRow() { return vertical; }
	}

	// H 是测试场中心的英雄。周边封墙，深渊挡路但不挡视线。
	private static void map(H h, String... rows) {
		h.world(String.join(" / ", rows), () -> {
			for (int y = -1; y <= rows.length; y++) {
				for (int x = -1; x <= rows[0].length(); x++) {
					char s = y < 0 || y >= rows.length || x < 0 || x >= rows[0].length()
							? '#' : rows[y].charAt(x);
					if (s == 'H') continue;
					int cell = at(x, y);
					Level.set(cell, s == '#' ? Terrain.WALL : s == '~' ? Terrain.CHASM
							: s == 'W' ? Terrain.WELL : Terrain.EMPTY);
					GameScene.updateMap(cell);
				}
			}
		});
	}

	private void cache(H h, boolean wandering) {
		map(h, "H.~M", ".~B.", "....");
		Walker m = h.spawn(new Walker(), at(3,0));
		Rat b = Arena.dummy(h, at(2,1));
		h.world(wandering ? "游荡保留绕路" : "追击重新寻路", () -> {
			m.state = wandering ? m.WANDERING : m.HUNTING;
			h.checkFatal(m.toward(at(0,0)) && m.pos == at(3,1) && m.changedRow()
					&& m.remaining() == 4, "同伴挡路时先向下绕行，剩四步");
			h.require(m.fieldOfView[b.pos] && m.fieldOfView[Dungeon.hero.pos]
					&& Dungeon.level.distance(m.pos, Dungeon.hero.pos) == 3, "同伴与英雄可见，直距三格");
			b.move(at(3,0));
			b.sprite.place(b.pos);
			h.check(m.toward(at(0,0)) && m.pos == at(2, wandering ? 2 : 1)
					&& m.changedRow() == wandering, wandering ? "游荡仍走左下" : "追击改为向左走捷径");
			m.banish();
			b.banish();
		});
	}

	private void investigate(H h) {
		map(h, "HBM", ".#.", ".#.", "#.#");
		Walker m = h.spawn(new Walker(), at(2,0));
		Rat b = Arena.dummy(h, at(1,0));
		h.world("宝库调查遇到临时占位", () -> {
			m.setupStealthGameplayWanderPositions(new int[]{m.pos}, 0);
			m.aggro(Dungeon.hero);
			m.state = m.WANDERING;
			m.state.act(true, true);
			h.require(m.investigatingVault(), "进入调查状态");
			h.check(!m.toward(at(0,0)) && m.pos == at(2,0), "直路两步而绕行六步，先等待同伴让路");
			m.banish();
			b.banish();
		});
	}

	private void retreat(H h) {
		map(h, "HBMC.", "###..");
		Walker m = h.spawn(new Walker(), at(2,0));
		Rat b = Arena.dummy(h, at(1,0));
		Rat c = Arena.dummy(h, at(3,0));
		h.world("前后各有同伴", () -> {
			h.check(m.retreat() && m.pos == at(3,1) && m.changedRow(),
					"普通逃跑不让身后的同伴截断距离图，正右被占再走右下");
			m.banish();
			b.banish();
			c.banish();
		});
	}

	private void fear(H h, boolean dread) {
		map(h, "H.MB...", "##.####", "##.####");
		Walker m = h.spawn(new Walker(), at(2,0));
		Rat b = Arena.dummy(h, at(3,0));
		h.world("恐惧时退路被挡，侧面仍能绕行", () -> {
			if (dread) Buff.affect(m, Dread.class).object = Dungeon.hero.id();
			else Buff.prolong(m, Terror.class, 5f).object = Dungeon.hero.id();
			h.check(m.retreat() && m.pos == at(2,1) && m.changedRow(),
					(dread ? "Dread" : "Terror") + " 重试前不截断威胁来源");
			m.banish();
			b.banish();
		});
	}

	private void terrain(H h) {
		map(h, "HB~M");
		Walker f = h.spawn(new Walker(), at(3,0));
		Rat b = Arena.dummy(h, at(1,0));
		h.world("飞行者前方有深渊和同伴", () -> {
			f.flying = true;
			f.state = f.HUNTING;
			h.check(f.toward(at(0,0)) && f.pos == at(2,0), "忽略占位所得路线首格为深渊，飞行者可先飞到该格");
			f.banish();
			b.banish();
		});
		map(h, "HWM");
		Walker m = h.spawn(new Walker(), at(2,0));
		h.world("相邻危险格", () -> {
			m.state = m.HUNTING;
			h.check(!m.toward(at(1,0)) && m.pos == at(2,0), "普通地面怪避开井口");
			Buff.prolong(m, Amok.class, 5f);
			h.check(m.toward(at(1,0)) && m.pos == at(1,0), "狂乱时允许走入井口");
			m.banish();
		});
	}

	private void border(H h) {
		h.fillTerrain(15, 10, 19, 10, Terrain.EMPTY);
		Walker m = h.spawn(new Walker(), Arena.c(17,10));
		h.world("边界外墙与走廊直接相接", () -> {
			m.state = m.HUNTING;
			h.check(!m.toward(Arena.c(20,10)) && m.pos == Arena.c(17,10),
					"目标在最外圈时不向界外寻路");
			m.banish();
		});
	}

	public void run(H h) {
		Arena.start(h);
		cache(h, false);
		cache(h, true);
		investigate(h);
		retreat(h);
		fear(h, false);
		fear(h, true);
		terrain(h);
		border(h);
	}
}
