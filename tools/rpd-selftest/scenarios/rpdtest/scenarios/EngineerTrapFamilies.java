package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.*;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerTrapFamilies implements Scenario {

	@Override
	public String describe() {
		return "骇客各类陷阱的感应距离、重复触发、友军和入格时机";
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
		int center = h.heroPos() + 4;
		Rat rat = h.spawn(new Rat(), center + 1);
		h.world("逐类感应，隔离陷阱自身的伤害与地形变化", () -> {
			Dungeon.hero.subClass = HeroSubClasses.HACKER;
			int[] count = {0};
			for (Trap trap : new Trap[]{
					new ToxicTrap() { @Override public void activate() { count[0]++; } },
					new ConfusionTrap() { @Override public void activate() { count[0]++; } },
					new CorrosionTrap() { @Override public void activate() { count[0]++; } },
					new BlazingTrap() { @Override public void activate() { count[0]++; } },
					new BurningTrap() { @Override public void activate() { count[0]++; } },
					new ChillingTrap() { @Override public void activate() { count[0]++; } },
					new ExplosiveTrap() { @Override public void activate() { count[0]++; } },
					new FrostTrap() { @Override public void activate() { count[0]++; } },
					new OozeTrap() { @Override public void activate() { count[0]++; } },
					new PitfallTrap() { @Override public void activate() { count[0]++; } },
					new ShockingTrap() { @Override public void activate() { count[0]++; } },
					new StormTrap() { @Override public void activate() { count[0]++; } },
					new GeyserTrap() { @Override public void activate() { count[0]++; } },
					new FlockTrap() { @Override public void activate() { count[0]++; } },
					new SummoningTrap() { @Override public void activate() { count[0]++; } },
					new DistortionTrap() { @Override public void activate() { count[0]++; } },
					new RockfallTrap() { @Override public void activate() { count[0]++; } }}) {
				String name = trap.getClass().getSuperclass().getSimpleName();
				count[0] = 0;
				install(center, trap);
				rat.alignment = Char.Alignment.ALLY;
				Dungeon.level.occupyCell(rat);
				h.check(trap.active && count[0] == 0, name + " 友军靠近不触发");
				rat.alignment = Char.Alignment.ENEMY;
				Dungeon.level.occupyCell(rat);
				h.check(!trap.active && count[0] == 1, name + " 敌人入格立即触发一次");
			}
			for (Trap trap : new Trap[]{
					new GatewayTrap() { @Override public void activate() { count[0]++; } },
					new GrippingTrap() { @Override public void activate() { count[0]++; } },
					new FlashingTrap() { @Override public void activate() { count[0]++; } }}) {
				count[0] = 0;
				install(center, trap);
				Dungeon.level.pressCell(center);
				Dungeon.level.pressCell(center);
				h.check(trap.active && count[0] == 1 && trap.desc().contains("10"),
						trap.getClass().getSuperclass().getSimpleName() + " 冷却中不会再次触发，详情显示剩余回合");
			}
			Level.set(center, Terrain.EMPTY);
		});
	}
}
