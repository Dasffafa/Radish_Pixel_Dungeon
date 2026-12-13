package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.*;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerRockfall implements Scenario {

	@Override
	public String describe() {
		return "落石陷阱等待英雄离开实际危险区，敌人离开后仍能触发";
	}

	private static Trap install(int cell, Trap trap) {
		Level.set(cell, Terrain.TRAP);
		Dungeon.level.setTrap(trap.reveal(), cell);
		TrapHack.hack(trap);
		return trap;
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		int pos = h.heroPos(), cell = pos + 2;
		Rat rat = h.spawn(new Rat(), cell + 1);
		h.affect(rat, Paralysis.class, 30);
		h.world("落石暂缓", () -> {
			Dungeon.hero.subClass = HeroSubClasses.HACKER;
			rat.HP = rat.HT = 200;
			Trap trap = install(cell, new RockfallTrap());
			TrapHack.checkNearby(Dungeon.hero);
			h.check(trap.active && Dungeon.hero.HP == Dungeon.hero.HT, "英雄在五格方阵边缘时不砸落");
			rat.pos = cell + 2;
			rat.sprite.place(rat.pos);
		});
		h.saveAndReload();
		h.world("英雄离开，敌人已退出感应圈", () -> {
			Dungeon.hero.pos = pos - 1;
			Dungeon.hero.sprite.place(pos - 1);
			Dungeon.level.occupyCell(Dungeon.hero);
			h.check(!Dungeon.level.traps.get(cell).active && Dungeon.hero.HP == Dungeon.hero.HT
					&& Dungeon.level.findMob(cell + 2).HP < 200, "原先的触发请求读档后仍在，离开时立即结算");
			Trap next = install(pos + 1, new RockfallTrap());
			Dungeon.level.drop(new Gold(), pos + 1);
			h.check(next.active && Dungeon.hero.HP == Dungeon.hero.HT, "危险区域内掉落物也不能使落石伤及英雄");
			Dungeon.hero.pos = pos - 2;
			Dungeon.hero.sprite.place(pos - 2);
			Dungeon.level.occupyCell(Dungeon.hero);
			h.check(!next.active, "离开后补触发一次");
		});
	}
}
