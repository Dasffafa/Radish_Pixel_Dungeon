package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import java.util.HashSet;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.*;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerTrapSummons implements Scenario {

	@Override
	public String describe() {
		return "骇客近距召唤与重构的腐化、普通召唤保留敌对";
	}

	private static Trap install(int cell, Trap trap) {
		Level.set(cell, Terrain.TRAP);
		Dungeon.level.setTrap(trap.reveal(), cell);
		TrapHack.hack(trap);
		return trap;
	}

	private static int placement() {
		for (int cell = 0; cell < Dungeon.level.length(); cell++) {
			if (!Dungeon.level.insideMap(cell) || Dungeon.level.distance(cell, Dungeon.hero.pos) < 3) continue;
			boolean clear = true;
			for (int step : PathFinder.NEIGHBOURS9) {
				int to = cell + step;
				if (!Dungeon.level.passable[to] || Dungeon.level.traps.get(to) != null || Actor.findChar(to) != null) {
					clear = false;
					break;
				}
			}
			if (clear) return cell;
		}
		throw new AssertionError("没有足够空地");
	}

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.ENGINEER, "RPDTEST");
		for (Trap trap : new Trap[]{new SummoningTrap(), new DistortionTrap(), new SummoningTrap()}) {
			int cell = h.get(EngineerTrapSummons::placement);
			h.spawn(new Rat(), cell + 1);
			h.world("检查 " + trap.name(), () -> {
				boolean hacker = !Dungeon.hero.hasSubClass(HeroSubClasses.CRAFTSMAN);
				Dungeon.hero.subClass = hacker ? HeroSubClasses.HACKER : HeroSubClasses.CRAFTSMAN;
				HashSet<Mob> prior = new HashSet<>(Dungeon.level.mobs);
				install(cell, trap);
				Random.pushGenerator(9876);
				try {
					if (hacker) TrapHack.checkNearby(Dungeon.hero);
					else Dungeon.level.pressCell(cell);
				} finally {
					Random.popGenerator();
				}
				HashSet<Mob> spawned = new HashSet<>(Dungeon.level.mobs);
				spawned.removeAll(prior);
				h.check(!trap.active && !spawned.isEmpty(), "正常生成单位 " + trap.name());
				for (Mob mob : spawned) {
					h.check((mob.buff(Corruption.class) != null) == hacker
							&& mob.alignment == (hacker ? Char.Alignment.ALLY : Char.Alignment.ENEMY),
							"腐化状态与阵营一致 " + mob.getClass().getSimpleName());
				}
				if (trap instanceof DistortionTrap) Dungeon.hero.subClass = HeroSubClasses.CRAFTSMAN;
			});
		}
	}
}
