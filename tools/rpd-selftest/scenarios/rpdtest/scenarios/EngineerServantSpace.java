package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM200;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerServantSpace implements Scenario {
	@Override
	public String describe() {
		return "忠诚仆从跨层时为大型机械保留可容纳它的落脚点，狭窄格留给小型随从";
	}

	private static boolean fits(DM200 machine) {
		Level level = Dungeon.level;
		return level.findMob(machine.pos) == machine && level.openSpace[machine.pos]
				&& level.distance(Dungeon.hero.pos, machine.pos) == 3;
	}

	private static void transfer() {
		Level level = Dungeon.level;
		Mob.holdAllies(level, LevelTransition.regularExit(level, Dungeon.hero.pos));
		Mob.restoreAllies(level, Dungeon.hero.pos);
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		int pos = h.heroPos();
		DM200 machine = h.spawn(new DM200(), pos - 4);
		h.world("模拟新楼层入口旁只有一条窄道", () -> {
			Dungeon.hero.subClass = HeroSubClasses.HACKER;
			Dungeon.hero.talents.get(3).put(Talent.LOYAL_SERVANTS, 4);
			Buff.affect(machine, ScrollOfSirensSong.Enthralled.class);
			for (int y = -2; y <= 2; y++) {
				for (int x = -2; x <= 2; x++) {
					if (y != 0 || x < 0) Level.set(pos + x + y * Dungeon.level.width(), Terrain.WALL);
				}
			}
		});
		h.checkFatal(h.get(() -> !Dungeon.level.openSpace[pos + 1] && !Dungeon.level.openSpace[pos + 2]
				&& Dungeon.level.openSpace[pos + 3]), "入口前两格仅可通行小型单位，第三格为开阔地");
		h.world("仅携带大型机械", EngineerServantSpace::transfer);
		h.note(h.get(() -> "英雄 " + pos + "，大型机械 " + machine.pos + "，开阔 " + Dungeon.level.openSpace[machine.pos]));
		h.check(h.get(() -> fits(machine)), "大型机械跳过相邻的窄格，落在最近的开阔地");
		Rat small = h.spawn(new Rat(), pos - 4);
		h.world("同时携带小型与大型随从", () -> {
			Buff.affect(small, ScrollOfSirensSong.Enthralled.class);
			transfer();
		});
		h.check(h.get(() -> Dungeon.level.findMob(pos + 1) == small && fits(machine)),
				"小型随从占用邻格，大型机械使用开阔地，彼此不重叠");
	}
}
