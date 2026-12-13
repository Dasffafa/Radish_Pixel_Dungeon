package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerTalents;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.*;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerTrapSensors implements Scenario {

	@Override
	public String describe() {
		return "骇客近距感应、踩踏陷阱、已骇入陷阱的重复触发冷却";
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
		int cell = h.heroPos() + 4;
		int width = h.get(() -> Dungeon.level.width());
		Rat rat = h.spawn(new Rat(), cell + width + 1);
		h.affect(rat, Paralysis.class, 60);
		h.world("邻格感应与普通踩踏", () -> {
			rat.HT = rat.HP = 1000;
			Trap gas = install(cell, new ToxicTrap());
			TrapHack.checkNearby(Dungeon.hero);
			h.check(gas.active, "未转职时没有感应");
			Dungeon.hero.subClass = HeroSubClasses.HACKER;
			for (Trap trap : new Trap[]{new CursingTrap(), new DisarmingTrap(), new WarpingTrap(),
					new TeleportationTrap(), new WeakeningTrap(), new FlashingTrap(), new GrippingTrap(),
					new GatewayTrap(), new AlarmTrap(), new GuardianTrap()}) {
				install(cell, trap);
				TrapHack.checkNearby(Dungeon.hero);
				h.check(TrapHack.isHacked(trap) && Dungeon.level.passable[cell] && !Dungeon.level.avoid[cell]
						&& rat.buff(EngineerTalents.Coordinated.class) == null, "只在踩踏或外力下触发 " + trap.name());
			}
			int outer = cell - width;
			Trap far = install(outer, new ToxicTrap());
			Trap near = install(cell, new ToxicTrap() {
				@Override
				public void activate() { }
			});
			TrapHack.checkNearby(Dungeon.hero);
			h.check(!near.active && far.active && rat.buff(EngineerTalents.Coordinated.class) != null,
					"三格方阵对角感应，不影响两格外的陷阱");
			Level.set(outer, Terrain.EMPTY);
			Level.set(cell, Terrain.EMPTY);
		});
		h.world("重复触发", () -> {
			install(rat.pos, new GrippingTrap());
			Dungeon.level.occupyCell(rat);
			h.check(rat.buff(Cripple.class) != null && TrapHack.isHacked(Dungeon.level.traps.get(rat.pos)),
					"首次踩中生效并保留陷阱");
			Buff.detach(rat, Cripple.class);
			Dungeon.level.occupyCell(rat);
			h.check(rat.buff(Cripple.class) == null, "同回合不重复伤害");
			Buff.detach(rat, Cripple.class);
		});
		h.rest(4);
		h.saveAndReload();
		h.rest(5);
		h.world("冷却读档", () -> {
			Rat restored = (Rat) Dungeon.level.findMob(cell + width + 1);
			Dungeon.level.pressCell(restored.pos);
			h.check(restored.buff(Cripple.class) == null, "第九回合掉落物也不能重触发");
			Buff.detach(restored, Cripple.class);
		});
		h.rest(1);
		h.world("冷却结束", () -> {
			Rat restored = (Rat) Dungeon.level.findMob(cell + width + 1);
			Dungeon.level.occupyCell(restored);
			h.check(restored.buff(Cripple.class) != null, "满十回合后再次生效");
		});
	}
}
