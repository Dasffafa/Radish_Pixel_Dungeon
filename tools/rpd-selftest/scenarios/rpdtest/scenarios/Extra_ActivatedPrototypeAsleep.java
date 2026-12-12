package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WardenPrototype;

import rpdtest.H;
import rpdtest.Probe;
import rpdtest.Scenario;

import java.util.ArrayList;
import java.util.List;

public class Extra_ActivatedPrototypeAsleep implements Scenario {

	@Override
	public String describe() {
		return "顺带发现：被典狱长激活的 DM-100 原型机应立刻投入战斗（2 回合内出手），而不是继续睡觉";
	}

	@Override
	public void run( H h ) {
		Arena.start( h );
		h.setHeroHP( 2000, 2000 );
		h.world("无声步伐 +2", () -> Dungeon.hero.talents.get(1).put(Talent.SILENT_STEPS, 2));
		WardenPrototype dm = new WardenPrototype( 100 );
		dm.HP = dm.HT = 500;
		h.spawn( dm, Arena.c( 13, 10 ) );
		h.world( "activate the DM-100 as the Warden's ally (hostile)", dm::activateByWarden );
		h.require( h.get( dm::isWardenAlly ), "原型机已被典狱长激活（敌对）" );
		h.check(h.get(() -> dm.state == dm.HUNTING), "激活后立刻进入追击，不受无声步伐影响");

		int firstAttack = -1;
		List<String> states = new ArrayList<>();
		for (int t = 1; t <= 12 && h.heroAlive(); t++) {
			h.rest( 1 );
			states.add( h.get( () -> WardenLab.stateName( dm ) ) );
			if (firstAttack < 0 && Probe.count( dm, Dungeon.hero, 0 ) > 0) firstAttack = t;
		}
		h.note( "AI state after each of the 12 turns: " + states + "; first attack on the hero: "
				+ (firstAttack < 0 ? "none within 12 turns" : "turn " + firstAttack) + "; total attacks: " + Probe.count( dm, Dungeon.hero, 0 ) );
		h.check( firstAttack >= 1 && firstAttack <= 2,
				"激活后 2 回合内出手（实际：" + (firstAttack < 0 ? "12 回合内一次都没出手" : "第 " + firstAttack + " 回合才第一次出手") + "）" );
		WardenPrototype ally = h.spawn(new WardenPrototype(175), Arena.c(8, 10));
		h.world("玩家激活", ally::activateByHero);
		h.check(h.get(() -> ally.isHeroAlly() && ally.state == ally.HUNTING && !ally.isTargeting(Dungeon.hero)),
				"玩家激活的原型机也唤醒，不锁定玩家");
	}
}
