package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerTalents;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.*;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerRangedTraps implements Scenario {

	@Override
	public String describe() {
		return "骇入射击陷阱的五格方阵、掉落物、遮挡和主动索敌";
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
		int cell = h.heroPos() + 3;
		int width = h.get(() -> Dungeon.level.width());
		Rat distant = h.spawn(new Rat(), cell + 3);
		h.affect(distant, Paralysis.class, 40);
		h.world("掉落物与射击陷阱", () -> {
			Dungeon.hero.subClass = HeroSubClasses.HACKER;
			for (Trap trap : new Trap[]{new WornDartTrap(), new PoisonDartTrap(), new GrimTrap(), new DisintegrationTrap()}) {
				install(cell, trap);
				Dungeon.level.drop(new Gold(), cell);
				h.check(TrapHack.isHacked(trap), "范围外有敌人也不能用掉落物提前触发 " + trap.name());
			}
			h.check(distant.HP == distant.HT, "范围外敌人不受伤害");
			Level.set(cell, Terrain.EMPTY);
		});
		Rat enemy = h.spawn(new Rat(), cell + 2 * width + 2);
		h.affect(enemy, Paralysis.class, 40);
		h.world("隔墙不能射击", () -> {
			enemy.HP = enemy.HT = 1000;
			Level.set(cell + width + 1, Terrain.WALL);
			Trap trap = install(cell, new WornDartTrap());
			TrapHack.checkNearby(Dungeon.hero);
			h.check(trap.active, "墙壁阻挡射击时保留陷阱");
			Level.set(cell + width + 1, Terrain.EMPTY);
		});
		for (Trap trap : new Trap[]{new WornDartTrap(), new PoisonDartTrap(), new DisintegrationTrap(), new GrimTrap()}) {
			int before = h.get(() -> enemy.HP);
			h.world("五格方阵对角触发 " + trap.name(), () -> {
				if (enemy.buff(EngineerTalents.Coordinated.class) != null) {
					enemy.buff(EngineerTalents.Coordinated.class).detach();
				}
				install(cell, trap);
				TrapHack.checkNearby(Dungeon.hero);
				h.check(!trap.active, "范围边角触发 " + trap.name());
			});
			h.rest(1);
			h.check(h.get(() -> (!enemy.isAlive() || (enemy.buff(EngineerTalents.Coordinated.class) != null
					&& enemy.HP < before)) && distant.HP == distant.HT),
					"目标命中并标记，不射击范围外角色 " + trap.name());
		}
		h.world("无敌人的普通陷阱由物品触发", () -> {
			Trap alarm = install(cell, new AlarmTrap());
			Dungeon.level.pressCell(cell);
			h.check(!alarm.active, "骇客普通陷阱仍可被掉落物触发");
			Dungeon.hero.subClass = HeroSubClasses.CRAFTSMAN;
			Trap dart = install(cell, new PoisonDartTrap());
			Dungeon.level.pressCell(cell);
			h.check(!dart.active, "非骇客没有射击陷阱的空场保护");
		});
	}
}
