package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.TestArenaLevel;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class GnollThrows implements Scenario {
	private static final int AIM = Arena.c(10, 10);
	private static final int EAST = Arena.c(13, 10);
	private static final int NORTH = Arena.c(10, 7);
	private static final int DIAGONAL = Arena.c(7, 7);
	private static final int CASTER = Arena.c(7, 12);

	@Override public String describe() { return "地卜师与工兵投石的停手、读档、交叠路径、拆石和拦截"; }

	@Override public void run(H h) {
		Arena.start(h);
		geomancer(h);
		h.gotoLevel(1, TestArenaLevel.class);
		sapper(h);
		h.gotoLevel(1, TestArenaLevel.class);
		dash(h);
		h.gotoLevel(1, TestArenaLevel.class);
		cleared(h);
		h.gotoLevel(1, TestArenaLevel.class);
		opposite(h);
	}

	private static void aim(H h, Mob caster, float delay) {
		h.world("只启用投石", () -> {
			caster.aggro(Dungeon.hero);
			caster.timeToNow();
			Reflect.set(caster, "abilityCooldown", 0);
			Reflect.set(caster, "lastAbilityWasRockfall", true);
		});
		advance(h, delay);
	}

	private static void verify(H h, String step, int... sources) {
		h.frames(5);
		h.world(step, () -> {
			Set<Integer> expected = new HashSet<>();
			for (int source : sources) {
				Ballistica path = new Ballistica(source, AIM, Ballistica.STOP_SOLID);
				expected.addAll(path.subPath(0, path.dist));
			}
			expected.removeIf(cell -> !Dungeon.level.heroFOV[cell]);
			Set<Integer> actual = new HashSet<>();
			int count = 0;
			List<Gizmo> members = Reflect.get(Dungeon.hero.sprite.parent, "members");
			for (Gizmo g : members) {
				if (!(g instanceof TargetedCell) || !g.alive || !g.visible) continue;
				TargetedCell mark = (TargetedCell)g;
				count++;
				actual.add(Math.round(mark.x / DungeonTilemap.SIZE)
						+ Dungeon.level.width() * Math.round(mark.y / DungeonTilemap.SIZE));
			}
			h.check(actual.equals(expected) && count == expected.size(), step + "，应见 " + expected.size()
					+ " 格，实见 " + count + " 格，不同位置 " + actual.size());
		});
	}

	private static void waitAndReload(H h, String label, int... sources) {
		verify(h, label + " 首次瞄准", sources);
		float now = h.get(() -> Game.timeTotal);
		h.require(h.waitUntil(() -> Game.timeTotal - now > 2.5f, 600), "已超过默认红框的两秒淡出时间");
		verify(h, label + " 停手", sources);
		h.screenshot(label + "-wait");
		h.saveAndReload();
		verify(h, label + " 读档", sources);
		h.screenshot(label + "-reload");
	}

	private static void geomancer(H h) {
		for (int cell : new int[]{EAST, NORTH, DIAGONAL}) h.setTerrain(cell, Terrain.MINE_BOULDER);
		GnollGeomancer geo = h.spawn(new GnollGeomancer(), CASTER);
		h.world("地卜师在末阶段一次投三石", () -> geo.HP = 40);
		aim(h, geo, 2.25f);
		h.require(h.get(() -> {
			int[] from = Reflect.get(geo, "throwingRocksFromPos");
			return from != null && Arrays.stream(from).distinct().count() == 3
					&& Arrays.stream(from).allMatch(p -> p == EAST || p == NORTH || p == DIAGONAL)
					&& (int)Reflect.get(geo, "throwingRockToPos") == AIM && geo.cooldown() == 0.75f;
		}), "三条弹道共同瞄准英雄，2.25 回合后仍有 0.75 回合");
		waitAndReload(h, "geomancer", EAST, NORTH, DIAGONAL);
		h.setTerrain(NORTH, Terrain.EMPTY);
		verify(h, "挖掉北侧石块只撤一条红线，交会格仍在", EAST, DIAGONAL);
		h.saveAndReload();
		verify(h, "读档不恢复已拆的投石", EAST, DIAGONAL);
		move(h, Arena.c(8, 12));
		Rat near = Arena.dummy(h, Arena.c(9, 9));
		Rat far = Arena.dummy(h, Arena.c(8, 10));
		verify(h, "射线仍经过原瞄准格，不追踪移走的英雄", EAST, DIAGONAL);
		advance(h, 1);
		h.world("实际命中按出手时的碰撞，空瞄准格后的角色也能中招", () -> {
			for (Rat target : new Rat[]{near, far}) {
				int loss = target.HT - target.HP;
				h.check(loss >= 6 && loss <= 12 && target.buff(Paralysis.class) != null, "每条弹道伤害并麻痹一名角色，实伤 " + loss);
			}
			h.check(Dungeon.hero.HP == Dungeon.hero.HT && Dungeon.level.map[EAST] == Terrain.EMPTY
					&& Dungeon.level.map[DIAGONAL] == Terrain.EMPTY && marks() == 0, "两颗石头均出手，避开的英雄无伤且红框清空");
		});
	}

	private static void dash(H h) {
		h.setTerrain(EAST, Terrain.MINE_BOULDER);
		GnollGeomancer geo = h.spawn(new GnollGeomancer(), CASTER);
		h.world("临近换阶段，冲刺终点有一块石头", () -> {
			geo.HP = 51;
			Reflect.set(geo, "sapperSpawns", new int[]{EAST, -1, -1});
		});
		aim(h, geo, 2.25f);
		verify(h, "冲刺前已锁定东石", EAST);
		h.world("换阶段时冲刺清走了蓄力中的石头", () -> {
			geo.damage(DamageInfo.of(6, DamageType.PHYSICAL_NO_ARMOR, Dungeon.hero, Dungeon.hero));
			h.require(geo.pos == EAST && Dungeon.level.map[EAST] == Terrain.EMPTY_DECO, "地卜师确实冲到了原石块的位置");
		});
		verify(h, "冲刺毁掉源石时撤掉整条红线");
	}

	private static void cleared(H h) {
		int west = AIM - 1, east = AIM + 2;
		h.setTerrain(west, Terrain.MINE_BOULDER);
		h.setTerrain(east, Terrain.MINE_BOULDER);
		GnollGeomancer geo = h.spawn(new GnollGeomancer(), CASTER);
		h.world("投石前将挖开东侧通路", () -> geo.HP = 40);
		aim(h, geo, 2.25f);
		move(h, east - 1);
		h.require(h.get(() -> {
			int[] from = Reflect.get(geo, "throwingRocksFromPos");
			return from != null && from[0] == west && from[1] == east && !WarningTurns.marked(east + 1);
		}), "东石尚未挖开，挡住先出手的西石");
		h.setTerrain(east, Terrain.EMPTY_DECO);
		h.frames(5);
		verify(h, "挖开东石后，西石预警立即延长到新通路", west);
		h.screenshot("cleared");
		h.saveAndReload();
		verify(h, "只剩西石，读档不改变预警", west);
	}

	private static void opposite(H h) {
		int west = AIM - 1, east = AIM + 2;
		h.setTerrain(west, Terrain.MINE_BOULDER);
		h.setTerrain(east, Terrain.MINE_BOULDER);
		GnollGeomancer geo = h.spawn(new GnollGeomancer(), CASTER);
		h.world("投出两块相向的石头", () -> geo.HP = 40);
		aim(h, geo, 2.25f);
		h.require(h.get(() -> {
			int[] from = Reflect.get(geo, "throwingRocksFromPos");
			return from != null && from[0] == west && from[1] == east;
		}), "先选取距英雄更近的西石");
		move(h, east + 1);
		h.check(h.get(() -> !WarningTurns.marked(east + 1)), "西石仍会被尚未离地的东石挡住");
		move(h, west - 1);
		h.check(h.get(() -> WarningTurns.marked(west - 1)), "西石先离地，东石能越过它原来的位置");
		h.screenshot("opposite");
		h.saveAndReload();
		h.frames(5);
		h.check(h.get(() -> WarningTurns.marked(west - 1)), "读档后西石后方仍有危险");
		int hp = h.get(() -> Dungeon.hero.HP);
		advance(h, 1);
		h.check(h.get(() -> Dungeon.hero.HP < hp && Dungeon.level.map[west] == Terrain.EMPTY
				&& Dungeon.level.map[east] == Terrain.EMPTY), "英雄确实会在西石后方被东石击中");
	}

	private static void sapper(H h) {
		h.setTerrain(EAST, Terrain.MINE_BOULDER);
		GnollSapper unit = h.spawn(new GnollSapper(), CASTER);
		aim(h, unit, 2.25f);
		h.require(h.get(() -> unit.throwingRockFromPos == EAST && unit.throwingRockToPos == AIM && unit.cooldown() == 0.75f),
				"工兵锁定单石，蓄力向上取整");
		waitAndReload(h, "sapper", EAST);
		h.setTerrain(EAST, Terrain.EMPTY);
		verify(h, "石块被挖走立即撤销工兵预警");
		advance(h, 1);
		h.check(h.get(() -> find(GnollSapper.class).throwingRockFromPos == -1 && Dungeon.hero.HP == Dungeon.hero.HT && marks() == 0),
				"无石时不投掷也不卡回合");
		h.setTerrain(EAST, Terrain.MINE_BOULDER);
		aim(h, h.get(() -> find(GnollSapper.class)), 6f);
		h.check(h.get(() -> find(GnollSapper.class).throwingRockFromPos == EAST && Dungeon.hero.HP == Dungeon.hero.HT),
				"六回合长动作后仍给玩家一次躲避机会");
		verify(h, "长动作后的投石路径", EAST);
		h.world("移除投石者", () -> find(GnollSapper.class).banish());
		verify(h, "移除工兵后红框清空");
	}
}
