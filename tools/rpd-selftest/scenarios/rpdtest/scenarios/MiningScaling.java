package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector.RectorSkills;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.Druid;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldenMimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class MiningScaling implements Scenario {
	public String describe() { return "矿洞的持续伤害和毒镖按铁匠入口强度，存档仍为矿洞一层"; }

	private int burns() {
		Burning fire = new Burning();
		Reflect.set(fire, "left", 20f);
		Random.pushGenerator(32);
		try {
			return fire.remainingDamage();
		} finally {
			Random.popGenerator();
		}
	}

	private static class Victim extends Rat {
		int tick;
		@Override public void damage(DamageInfo info) { tick = info.getDamage(); }
	}

	static void checkHazards(H h, int depth) {
		int cell = -1;
		outer: for (int c = 0; c < Dungeon.level.length(); c++) {
			if (!Dungeon.level.insideMap(c) || !Dungeon.level.passable[c] || Dungeon.level.pit[c]) continue;
			for (Char ch : Actor.chars()) if (Dungeon.level.distance(c, ch.pos) <= 1) continue outer;
			cell = c;
			break;
		}
		h.require(cell >= 0, "独立的毒气试验格");
		Victim rat = new Victim();
		rat.pos = cell;
		Actor.add(rat);
		try {
			ToxicGas gas = new ToxicGas();
			gas.seed(Dungeon.level, cell, 40);
			gas.act();
			h.check(rat.tick == 1 + depth / 5, "毒气每回合 " + (1 + depth / 5) + "，实际 " + rat.tick);
		} finally {
			Actor.remove(rat);
		}
		Random.pushGenerator(57);
		try {
			Mimic mimic = Mimic.spawnAt(cell, GoldenMimic.class, false);
			h.check(mimic.HT == (1 + Math.round(depth * 1.33f)) * 6, "诅咒法杖召出的金宝箱怪生命上限 " + mimic.HT);
		} finally {
			Random.popGenerator();
		}
		h.check(Druid.maxEnergy(Dungeon.hero) == Dungeon.hero.lvl + depth + 10, "自然能量上限按入口层");
		h.check(RectorSkills.LIGHTIMUEE.baseVitae(false) == 8 * (depth / 5), "光能灌注按入口层");
	}

	private void check(H h, int entry, int mainDamage) {
		h.check(Dungeon.depth == 1 && Branches.MINING.equals(Dungeon.branchId)
				&& Blacksmith.Quest.entranceDepth() == entry && Dungeon.ruleDepth() == 1, "任务与楼梯保留分支内部编号");
		h.check(Dungeon.currentRegion() == 3 && Dungeon.scalingDepth() == 14
				&& Dungeon.floorScalingDepth() == 14, "洞穴入口的规则深度，实际 " + Dungeon.scalingDepth());
		checkHazards(h, 14);
		int total = burns();
		h.check(total == mainDamage, "固定种子燃烧，入口 " + mainDamage + " 矿洞 " + total);
		Victim rat = new Victim();
		rat.pos = Dungeon.hero.pos;
		Ooze ooze = new Ooze();
		ooze.target = rat;
		ooze.set(10);
		ooze.act();
		h.check(rat.tick == 3, "淤泥基础伤害应为3，实际 " + rat.tick);
		PoisonDartTrap trap = new PoisonDartTrap();
		trap.set(Dungeon.hero.pos);
		h.require(Dungeon.level.traps.get(trap.pos) == null, "矿洞入口无陷阱");
		Dungeon.level.traps.put(trap.pos, trap);
		try {
			h.check(Reflect.<Integer>call(trap, "poisonAmount", new Class<?>[0]) == 17, "固定毒镖按入口强度");
			Buff.affect(Dungeon.hero, AscensionChallenge.class);
			h.check(Dungeon.scalingDepth() == 26 && Reflect.<Integer>call(trap, "poisonAmount", new Class<?>[0]) == 17,
					"登顶挑战只改变动态强度");
		} finally {
			Dungeon.level.traps.remove(trap.pos);
			Buff.detach(Dungeon.hero, AscensionChallenge.class);
		}
	}

	public void run(H h) {
		MiningPickaxe.accept(h);
		int entry = Dungeon.depth;
		h.require(Dungeon.layout == FloorLayout.EXPANDED && entry == 16, "扩层入口位于主线16层");
		int total = h.get(this::burns);
		MiningPickaxe.enter(h);
		h.world("首次进入", () -> check(h, entry, total));
		h.saveAndReload();
		h.world("矿洞内读档", () -> check(h, entry, total));
		h.world("两种楼层与缺失入口的旧档", () -> {
			FloorLayout saved = Dungeon.layout;
			try {
				for (FloorLayout layout : FloorLayout.values()) {
					Dungeon.layout = layout;
					for (int d = layout.at(12); d < layout.at(15); d++) {
						Reflect.setStatic(Blacksmith.Quest.class, "entranceDepth", d);
						h.check(Dungeon.floorScalingDepth() == Math.min(14, d - (layout == FloorLayout.EXPANDED ? 2 : 0)),
								layout + " 铁匠入口 " + d);
					}
				}
				Reflect.setStatic(Blacksmith.Quest.class, "entranceDepth", -1);
				h.check(Dungeon.floorScalingDepth() == 1, "缺失入口不杜撰任务层");
			} finally {
				Reflect.setStatic(Blacksmith.Quest.class, "entranceDepth", entry);
				Dungeon.layout = saved;
			}
		});
	}
}
