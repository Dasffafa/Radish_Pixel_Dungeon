package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.*;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerTrapAlarms implements Scenario {

	@Override
	public String describe() {
		return "警报、守卫者陷阱的狂乱范围、时长与友军排除";
	}

	private static Trap install(int cell, Trap trap) {
		Level.set(cell, Terrain.TRAP);
		Dungeon.level.setTrap(trap.reveal(), cell);
		TrapHack.hack(trap);
		return trap;
	}

	private static int amok(Char mob) {
		return mob.buff(Amok.class) == null ? 0 : Math.round(mob.buff(Amok.class).cooldown());
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		int cell = h.heroPos() - 4;
		int width = h.get(() -> Dungeon.level.width());
		Rat near = h.spawn(new Rat(), cell + 2 + 2 * width);
		Rat border = h.spawn(new Rat(), cell + 3 + 3 * width);
		Rat outside = h.spawn(new Rat(), cell + 4 + 4 * width);
		Rat ally = h.spawn(new Rat(), cell + 1);
		h.world("警报的敌我判定", () -> {
			ally.alignment = Char.Alignment.ALLY;
			install(cell, new AlarmTrap()).trigger();
			h.check(amok(near) == 0, "非骇客的警报没有附加狂乱");
			Dungeon.hero.subClass = HeroSubClasses.HACKER;
			install(cell, new AlarmTrap()).trigger();
			h.check(amok(near) == 10 && amok(border) == 0 && amok(outside) == 0,
					"警报只对五格方阵内敌人施加十回合狂乱");
			h.check(amok(ally) == 0 && amok(Dungeon.hero) == 0, "不对友方施加狂乱");
			int depth = Dungeon.depth;
			try {
				Dungeon.depth = 10;
				Dungeon.hero.pos += 1;
				Dungeon.hero.sprite.place(Dungeon.hero.pos);
				install(cell, new GuardianTrap()).trigger();
				h.check(amok(border) == 10 && amok(outside) == 0 && amok(ally) == 0,
						"守卫者陷阱的七格方阵边界");
				h.check(Dungeon.level.mobs.stream().anyMatch(m -> m instanceof GuardianTrap.Guardian && amok(m) == 50),
						"新生守卫获得五十回合狂乱");
			} finally {
				Dungeon.depth = depth;
			}
		});
	}
}
