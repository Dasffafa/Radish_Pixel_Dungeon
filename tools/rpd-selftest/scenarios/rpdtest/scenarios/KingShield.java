package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.toys.Mercury;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;
import static rpdtest.scenarios.RegionBossSupport.*;

// TIMEOUT-SECONDS: 100
public class KingShield implements Scenario {
	public String describe() { return "水银只作用英雄，国王波次盾不跟随装备或回复，旧残盾可继续"; }
	private static DwarfKing king() { return find(DwarfKing.class); }
	private static int phase() { return Reflect.get(king(), "phase"); }
	private static int made() { return Reflect.get(king(), "summonsMade"); }

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "KINGSHELTER");
		h.setHeroHP(5000, 5000);
		fight(h, false);
		fight(h, true);
	}

	private static void fight(H h, boolean strong) {
		int cap = strong ? 450 : 300;
		int wave = strong ? 6 : 4;
		h.world("选定难度", () -> {
			if (strong) Dungeon.challenges |= Challenges.STRONGER_BOSSES;
			else Dungeon.challenges &= ~Challenges.STRONGER_BOSSES;
		});
		h.gotoLevel(24, CityBossLevel.class);
		int gate = Reflect.getStatic(CityBossLevel.class, "bottomDoor");
		move(h, gate);
		h.world("进入王座，英雄持有水银", () -> {
			Dungeon.hero.move(gate - Dungeon.level.width());
			DwarfKing king = king();
			king.state = king.HUNTING;
			new Mercury().applyEffect(Dungeon.hero);
			Buff.detach(Dungeon.hero, Barrier.class);
			Barrier held = Buff.affect(Dungeon.hero, Barrier.class);
			held.setShield(40);
			held.act();
			h.check(held.shielding() == 40, "水银保留自己的护盾");
			Barrier other = Buff.affect(new Rat(), Barrier.class);
			other.setShield(40);
			other.act();
			h.check(other.shielding() == 39, "水银不保护敌人，实际 " + other.shielding());
			other.detach();
			if (strong) king.HT += 13;
			hit(king, 5000);
			h.require(phase() == 2, "进入召唤阶段");
			h.check(king.shielding() == cap, "计数盾初值为 " + cap + "，实际 " + king.shielding());
			king.state = king.PASSIVE;
		});
		advance(h, 2);
		h.check(h.get(() -> king().shielding() == cap), "国王屏障不自增");
		for (int n = 0; n < 25 && h.get(() -> phase() == 2 && made() <= wave); n++) {
			h.world("消灭来袭爪牙", () -> {
				for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
					if (mob.buff(DwarfKing.KingDamager.class) != null) mob.die(Chasm.class);
				}
			});
			advance(h, 1);
		}
		int seen = h.get(KingShield::made);
		h.check(seen > wave, "第一波后推进，已召 " + seen + "，余盾 " + h.get(() -> king().shielding()));
		h.world("结束本次对照", () -> {
			new Mercury().removeEffect(Dungeon.hero);
			king().forcedExecute(Dungeon.hero);
		});
		h.frames(10);
		h.closeWindows();
	}
}
