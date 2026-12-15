package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.events.HeroTrampleGrassEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfRegrowth;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.Random;

import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_BarrenGrass implements Scenario {

	@Override
	public String describe() {
		return "荒芜之地按区域处理新长出的高草，包含再生法杖、复春步伐和返程";
	}

	private static int drySteps;

	private static void onStep(HeroTrampleGrassEvent event) {
		if (event.getLevel().map[event.getCell()] == Terrain.FURROWED_GRASS) drySteps++;
	}

	private static int sample(int cell, int count) {
		int dry = 0;
		for (int i = 0; i < count; i++) {
			Level.set(cell, Terrain.GRASS);
			Level.set(cell, Terrain.HIGH_GRASS);
			if (Dungeon.level.map[cell] == Terrain.FURROWED_GRASS) dry++;
		}
		return dry;
	}

	@Override
	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		int cell = Arena.c(7, 7);
		h.world("逐区抽查新增草地", () -> {
			Random.pushGenerator(20261213L);
			try {
				h.check(sample(cell, 128) == 0, "不开挑战时，高草不会无故变枯");
				Dungeon.challenges |= Challenges.NO_HERBALISM;
				for (int region = 0; region < 5; region++) {
					Dungeon.depth = 5 * (region + 1);
					int dry = sample(cell, 5000);
					h.check(Math.abs(dry - (2500 + 500 * region)) < 150,
							"第 " + Dungeon.depth + " 层枯草 " + dry + "/5000");
				}
				Dungeon.depth = 1;
				String branch = Dungeon.branchId;
				Dungeon.branchId = Branches.CONVICT;
				h.check(Math.abs(sample(cell, 5000) - 3000) < 150, "重犯支线枯草率60%");
				Dungeon.branchId = Branches.MINING;
				h.check(Math.abs(sample(cell, 5000) - 3500) < 150, "矿洞支线枯草率70%");
				Dungeon.branchId = branch;
				Buff.affect(Dungeon.hero, AscensionChallenge.class);
				int dry = sample(cell, 5000);
				h.check(Math.abs(dry - 4500) < 150, "返程一层枯草 " + dry + "/5000");
				for (int n = 0; n < 256 && Dungeon.level.map[cell] != Terrain.HIGH_GRASS; n++) sample(cell, 1);
				h.require(Dungeon.level.map[cell] == Terrain.HIGH_GRASS, "取得一格未枯萎的高草");
				for (int n = 0; n < 64; n++) Level.set(cell, Terrain.HIGH_GRASS);
				h.check(Dungeon.level.map[cell] == Terrain.HIGH_GRASS, "原地重复设置高草不重抽");
			} finally {
				Random.popGenerator();
			}
		});
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.level.map[cell] == Terrain.HIGH_GRASS), "存读档保留已有高草");
		h.world("观察踩踏前的草种类", () -> {
			Hero hero = Dungeon.hero;
			hero.talents.get(1).put(Talent.REJUVENATING_STEPS, 2);
			drySteps = 0;
			EventManager.registerSubscriber(HeroTrampleGrassEvent.class, Feedback_BarrenGrass.class, "onStep", 0);
			try {
				for (int n = 0; n < 32; n++) {
					Buff.detach(hero, Talent.RejuvenatingStepsCooldown.class);
					Level.set(hero.pos, Terrain.GRASS);
					Dungeon.level.occupyCell(hero);
				}
				h.check(drySteps >= 20 && drySteps <= 32, "复春步伐在踩踏前生成枯草 " + drySteps + "/32");
			} finally {
				EventManager.unregister(Feedback_BarrenGrass.class);
			}
		});
		WandOfRegrowth wand = h.give(new WandOfRegrowth());
		h.zap(wand, Arena.c(15, 10));
		h.check(h.get(() -> {
			for (int x = 11; x <= 14; x++) {
				if (Dungeon.level.map[Arena.c(x, 10)] == Terrain.FURROWED_GRASS) return true;
			}
			return false;
		}), "再生法杖沿施法路径可以生成枯草");
	}
}
