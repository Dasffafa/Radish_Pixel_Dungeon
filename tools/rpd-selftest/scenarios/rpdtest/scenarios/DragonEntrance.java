package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.Arrays;

import static rpdtest.scenarios.RegionBossSupport.*;

public class DragonEntrance implements Scenario {
	public String describe() { return "龙窟入口补给、近核旧档的预警与开战后的点火"; }

	private static boolean safeLanding() {
		Level level = Dungeon.level;
		int up = level.entrance(), count = 0;
		boolean[] visible = new boolean[level.length()];
		for (Mob mob : level.mobs) if (mob instanceof DragonCore) {
			count++;
			level.updateFieldOfView(mob, visible);
			if (level.distance(up, mob.pos) <= 10) return false;
			for (int y = -2; y <= 2; y++) for (int x = -2; x <= 2; x++) {
				if (visible[up + x + y * level.width()]) return false;
			}
		}
		return count == 8 && !level.locked;
	}

	private static int aim() { return Reflect.get(find(DragonCore.class), "aim"); }

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "CORESTAIR");
		h.give(new Pickaxe());
		// 旧版这些种子有龙核能直接看见入口补给区。
		for (long seed : new long[]{11, 15, 20}) {
			h.world("选择龙窟种子", () -> Dungeon.seed = seed);
			h.gotoLevel(18, DragonBossLevel.class);
			h.check(h.get(DragonEntrance::safeLanding), "八核视野避开补给及外侧一圈 " + seed);
		}
		int up = h.heroPos(), w = h.get(() -> Dungeon.level.width());
		for (int cell : new int[]{up - 1, up - w, up - w + 1, up + 1}) {
			h.require(h.get(() -> Dungeon.level.heaps.get(cell) != null), "入口补给在位 " + cell);
			h.walkTo(cell);
			if (h.get(() -> Dungeon.level.heaps.get(cell) != null)) h.tap(cell);
			h.check(h.get(() -> Dungeon.level.heaps.get(cell) == null && marks() == 0
					&& Blob.volumeAt(cell, Fire.class) == 0), "正常拾取，脚下未被点燃 " + cell);
		}
		h.screenshot("supplies");

		// 重建旧图中龙核正对楼梯、边上的补给恰好在视野内的情况。
		int dir = up % w >= 10 ? -1 : 1;
		int edge = up + dir, outside = up + 2 * dir, source = up + 9 * dir;
		h.world("移除原生龙核", () -> {
			for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) if (m instanceof DragonCore) m.banish();
		});
		h.fillTerrain(Math.min(edge, source) % w, up / w - 1,
				Math.max(edge, source) % w, up / w + 1, Terrain.EMPTY);
		DragonCore core = h.spawn(new DragonCore(), source);
		move(h, edge);
		h.world("模拟旧档里已经瞄准补给的预警", () -> {
			boolean[] visible = new boolean[Dungeon.level.length()];
			Dungeon.level.updateFieldOfView(core, visible);
			h.require(visible[edge], "旧图侧面确实暴露");
			Reflect.set(core, "aim", edge);
			Reflect.set(core, "targets", new int[]{up, edge, outside});
		});
		h.saveAndReload();
		h.check(h.get(() -> marks() == 0), "旧预警中心在保护区内，没有火源可扩散");
		advance(h, 1);
		h.check(h.get(() -> Blob.volumeAt(up, Fire.class) == 0 && Blob.volumeAt(edge, Fire.class) == 0
				&& Blob.volumeAt(outside, Fire.class) == 0), "旧预警不烧入口，也不会从外侧凭空起火");
		advance(h, 4);
		h.check(h.get(() -> aim() == -1 && marks() == 0), "等待不会重新瞄准补给区");
		h.walkTo(outside);
		h.check(h.get(() -> aim() == outside && Arrays.stream((int[])Reflect.get(find(DragonCore.class), "targets"))
				.noneMatch(c -> Dungeon.level.distance(up, c) <= 1)), "离开入口恢复瞄准，地火不波及补给区");
		h.walkTo(edge);
		h.world("攻击巨龙使其苏醒", () -> hit(find(CaveDragon.class), 1));
		for (int i = 0; i < 3 && h.get(() -> aim() == -1); i++) advance(h, 1);
		h.require(h.get(() -> Dungeon.level.locked && aim() == edge), "封门后入口也能被龙核瞄准");
		advance(h, 1);
		h.check(h.get(() -> Blob.volumeAt(edge, Fire.class) > 0), "开战后入口不再免受地火");
	}
}
