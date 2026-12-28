package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Noisemaker;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.RegrowthBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfRegrowth;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class MechShell implements Scenario {
	public String describe() { return "击退弹的自伤、草丛、先推后爆、玩家引信与再生植物"; }

	private static DwarfMech mech() { return find(DwarfMech.class); }

	private static void prepare() {
		Buff.detach(mech(), DwarfMech.ShellCooldown.class);
		Buff.prolong(mech(), DwarfMech.BombCooldown.class, 30f);
		mech().aggro(Dungeon.hero);
	}

	private static boolean special() {
		for (Plant p : Dungeon.level.plants.valueList()) {
			if (p instanceof WandOfRegrowth.Dewcatcher || p instanceof WandOfRegrowth.Seedpod) return true;
		}
		return false;
	}

	@Override
	public void run(H h) {
		MechBattle.enter(h);
		int w = h.get(() -> Dungeon.level.width());
		int start = h.get(() -> mech().pos);
		int center = start + 2*w;
		int grass = center+1;
		h.world("瞄准限制和高草", () -> {
			prepare();
			int aimed = 0;
			for (int i = 0; i < 100; i++) {
				int cell = Reflect.call(mech(), "shellCenter", new Class[]{int.class}, start+w);
				if (cell == start || Dungeon.level.solid[cell]) aimed++;
			}
			h.check(aimed == 0, "贴身时不会瞄准机甲脚下或地形障碍");
			Level.set(grass, Terrain.HIGH_GRASS);
			Level.set(grass+1, Terrain.HIGH_GRASS);
			Level.set(grass-2, Terrain.FURROWED_GRASS);
			Level.set(grass-3, Terrain.FURROWED_GRASS);
			GameScene.updateMap(grass);
			GameScene.updateMap(grass+1);
			GameScene.updateMap(grass-2);
			GameScene.updateMap(grass-3);
		});
		advance(h, 1);
		h.require(h.get(() -> pending(mech()).equals("SHELL")), "炮弹蓄力");
		h.world("将机甲置于边缘", () -> MechWeapons.shellAt(start+w));
		advance(h, 1);
		h.check(h.get(() -> mech().pos == start - w && mech().HP < mech().HT),
				"场上没有预热炸弹，机甲先向前走一步踩到落点，随后远离英雄退两格");
		h.check(h.get(() -> Dungeon.level.map[grass] == Terrain.GRASS && Dungeon.level.map[grass+1] == Terrain.HIGH_GRASS),
				"范围内高草变草地，相邻范围外保留");
		h.check(h.get(() -> Dungeon.level.map[grass-2] == Terrain.GRASS
				&& Dungeon.level.map[grass-3] == Terrain.FURROWED_GRASS
				&& !Dungeon.level.losBlocking[grass-2] && Dungeon.level.losBlocking[grass-3]),
				"范围内枯萎高草也压平并恢复视线，范围外仍挡视线");
		h.screenshot("grass");

		move(h, center+1);
		h.world("重新装填", MechShell::prepare);
		Bomb lit = h.give(new Bomb());
		h.useOn(lit, Bomb.AC_LIGHTTHROW, center+1+w);
		h.require(h.get(() -> pending(mech()).equals("SHELL") && lit.fuse != null
				&& Dungeon.level.heaps.get(center+1+w).items.contains(lit)), "玩家已点燃并投出炸弹，引信尚未到时");
		Bomb cold = new Bomb();
		h.world("放置闪光炸弹与未点燃炸弹", () -> {
			MechWeapons.shellAt(center);
			PrimedBomb flash = new PrimedBomb();
			Reflect.set(flash, "payload", PrimedBomb.Payload.FLASH);
			flash.pos = center-1;
			GameScene.add(flash, 1);
			Dungeon.level.drop(cold, center+1-w);
			h.check(Dungeon.level.heroFOV[flash.pos] && Dungeon.level.distance(flash.pos, Dungeon.hero.pos) == 2,
					"击退前在闪光弹有效范围内");
		});
		h.frames(6);
		h.screenshot("loaded");
		advance(h, 1);
		h.world("落地后引爆", () -> {
			h.check(Dungeon.hero.pos == center+4 && Dungeon.hero.buff(Blindness.class) == null
					&& Actor.findChar(center-1) == null && mech().buff(Blindness.class) != null,
					"英雄先被推离，闪光弹只致盲留在范围内的机甲");
			h.check(lit.fuse == null && Dungeon.level.heaps.get(center+1+w) == null, "玩家点燃的炸弹也被提前引爆");
			h.check(Dungeon.level.heaps.get(center+1-w).items.contains(cold), "炮弹不会直接点燃未使用的炸弹");
		});
		h.screenshot("landed");
		MechBattle.reenter(h);
		h.world("再生弹与鞭炮", () -> {
			Noisemaker firecracker = new Noisemaker();
			firecracker.fuse = new Noisemaker.NoisemakerFuse().ignite(firecracker);
			Actor.addDelayed(firecracker.fuse, 2f);
			Dungeon.level.drop(firecracker, center+3);
			Bomb.detonateLit(center+3);
			h.check(firecracker.fuse == null && Dungeon.level.heaps.get(center+3) == null, "刚点燃的鞭炮也能直接引爆");
			Random.pushGenerator(3768L);
			try {
				PrimedBomb green = new PrimedBomb();
				green.pos = center-4;
				Reflect.set(green, "payload", PrimedBomb.Payload.REGROWTH);
				GameScene.add(green, 1);
				green.detonate();
				h.check(!Dungeon.level.plants.valueList().isEmpty() && !special(), "预热再生弹仍种植物，排除露珠草和种子荚");
				new RegrowthBomb().explode(center+4);
				h.check(special(), "玩家的再生炸弹仍能长出特殊植物");
			} finally {
				Random.popGenerator();
			}
		});
	}
}
