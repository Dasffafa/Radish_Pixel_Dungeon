package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.items.MetalPart;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MultiTool;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TrapHack;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Scenario;

public class EngineerEfficiency implements Scenario {

	public String describe() { return "高效破拆的耗时、零件与天赋换代"; }

	private static int parts() {
		MetalPart metal = Dungeon.hero.belongings.getItem(MetalPart.class);
		return metal == null ? 0 : metal.quantity();
	}

	private void dismantle(H h, int cell, int turns, int energy, String label) {
		float start = h.now();
		int prev = h.get(EngineerEfficiency::parts);
		int before = Dungeon.energy;
		// 二级拆骇入陷阱不推进时间，直接核验地形和收益。
		h.use(h.get(() -> Dungeon.hero.belongings.getItem(MultiTool.class)), MultiTool.AC_DISARM);
		h.input(label, () -> GameScene.handleCell(cell));
		h.waitReady();
		h.check(h.now() == start + turns, label + " 耗时 " + (h.now() - start));
		h.check(h.get(EngineerEfficiency::parts) == prev + 1 && Dungeon.energy == before + energy,
				label + " 获得 1 个零件及 " + energy + " 点能量");
	}

	private void migration(H h) {
		Bundle old = new Bundle(), points = new Bundle(), replacements = new Bundle();
		points.put("SCROLL_VIGILANCE", 2);
		old.put("talents_tier_2", points);
		Hero engineer = new Hero();
		engineer.heroClass = HeroClasses.ENGINEER;
		Talent.restoreTalentsFromBundle(old, engineer);
		h.check(engineer.pointsInTalent(Talent.EFFICIENT_DISMANTLING) == 2
				&& !engineer.talents.get(1).containsKey(Talent.SCROLL_VIGILANCE), "工程师旧档保留二阶点数");
		replacements.put("SCROLL_VIGILANCE", Talent.IRON_STOMACH.name());
		old.put("replacements", replacements);
		points.put(Talent.IRON_STOMACH.name(), 1);
		Hero transformed = new Hero();
		transformed.heroClass = HeroClasses.ENGINEER;
		Talent.restoreTalentsFromBundle(old, transformed);
		h.check(transformed.pointsInTalent(Talent.IRON_STOMACH) == 1
				&& !transformed.talents.get(1).containsKey(Talent.EFFICIENT_DISMANTLING),
				"被蜕变的旧格子保留替换结果");
		Hero warrior = new Hero();
		warrior.heroClass = HeroClasses.WARRIOR;
		replacements = new Bundle();
		replacements.put(Talent.IRON_STOMACH.name(), "SCROLL_VIGILANCE");
		old.put("replacements", replacements);
		Talent.restoreTalentsFromBundle(old, warrior);
		h.check(warrior.pointsInTalent(Talent.SCROLL_VIGILANCE) == 2
				&& !warrior.talents.get(1).containsKey(Talent.EFFICIENT_DISMANTLING),
				"旧档其他职业蜕变来的卷藏警觉照常保留");
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.ENGINEER);
		int pos = h.heroPos(), width = Dungeon.level.width();
		h.world("天赋与继承", () -> {
			migration(h);
			h.check(Dungeon.hero.talents.get(1).containsKey(Talent.EFFICIENT_DISMANTLING)
					&& !Dungeon.hero.talents.get(1).containsKey(Talent.SCROLL_VIGILANCE), "新工程师只有高效破拆");
			Dungeon.energy = 0;
			Dungeon.hero.lvl = 12;
			Dungeon.hero.talents.get(1).put(Talent.DISMANTLE_URGE, 2);
		});
		for (int rank = 1; rank <= 2; rank++) {
			final int points = rank;
			h.world("相邻普通门、已骇入和失效陷阱", () -> {
				Dungeon.hero.talents.get(1).put(Talent.EFFICIENT_DISMANTLING, points);
				Level.set(pos - 1, Terrain.TRAP);
				Dungeon.level.setTrap(new AlarmTrap().reveal(), pos - 1);
				TrapHack.hack(Dungeon.level.traps.get(pos - 1));
				Level.set(pos + 1, Terrain.INACTIVE_TRAP);
				Dungeon.level.setTrap(new AlarmTrap().reveal(), pos + 1).active = false;
				Level.set(pos + width, Terrain.DOOR);
			});
			if (rank == 2) h.saveAndReload();
			dismantle(h, pos - 1, rank == 1 ? 2 : 0, 1, rank + "级已骇入");
			h.check(h.get(() -> Dungeon.level.traps.get(pos - 1) == null && Dungeon.hero.ready), "原陷阱已清除，立即可行动");
			dismantle(h, pos + 1, 2, 0, rank + "级失效");
			dismantle(h, pos + width, 2, 0, rank + "级门");
			DM100 enemy = h.spawn(new DM100(), pos - width + rank - 1);
			h.affect(enemy, Paralysis.class, 20);
			dismantle(h, enemy.pos, 1, 0, rank + "级机械");
		}
	}
}
