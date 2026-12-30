package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerTalents;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.PulseWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MultiTool;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoors;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TrapHack;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap;
import rpdtest.H;
import rpdtest.Scenario;

public class EngineerTraps implements Scenario {
	@Override
	public String describe() {
		return "骇客近距陷阱索敌、新天赋无读卷加成、旧警觉与特殊门";
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		int pos = h.heroPos(), cell = pos + 1;
		PulseWand kit = h.get(() -> Dungeon.hero.belongings.getItem(PulseWand.class));
		h.world("骇客和飞镖陷阱", () -> {
			Dungeon.hero.subClass = HeroSubClasses.HACKER;
			Level.set(cell, Terrain.TRAP);
			Dungeon.level.setTrap(new WornDartTrap().reveal(), cell);
		});
		h.useOn(kit, Wand.AC_ZAP, cell);
		h.check(h.get(() -> TrapHack.isHacked(Dungeon.level.traps.get(cell))
				&& Dungeon.level.passable[cell] && !Dungeon.level.avoid[cell]), "友方靠近时安全且可寻路");
		Rat rat = h.spawn(new Rat(), cell + 1);
		h.world("固定目标", () -> rat.HP = rat.HT = 100);
		h.affect(rat, Paralysis.class, 20);
		int hp = h.get(() -> Dungeon.hero.HP);
		h.rest(2);
		h.check(h.get(() -> rat.HP < 100 && Dungeon.hero.HP == hp && !Dungeon.level.traps.get(cell).active
				&& rat.buff(EngineerTalents.Coordinated.class) != null), "敌人靠近触发飞镖，同距离英雄不被误伤");
		ScrollOfRecharging scroll = h.give(new ScrollOfRecharging());
		h.world("设置高效破拆与视野内隐藏陷阱", () -> {
			Dungeon.hero.talents.get(1).put(Talent.EFFICIENT_DISMANTLING, 2);
			Level.set(cell, Terrain.SECRET_TRAP);
			Dungeon.level.setTrap(new AlarmTrap(), cell);
		});
		h.read(scroll);
		h.check(h.get(() -> !Dungeon.level.traps.get(cell).visible
				&& Dungeon.hero.buff(EngineerTalents.Vigilance.class) == null), "高效破拆不会因读卷揭示陷阱或给予保护");
		h.world("模拟其他职业的旧蜕变天赋", () -> {
			Dungeon.hero.talents.get(1).remove(Talent.EFFICIENT_DISMANTLING);
			Dungeon.hero.talents.get(1).put(Talent.SCROLL_VIGILANCE, 2);
		});
		h.read(h.give(new ScrollOfRecharging()));
		h.check(h.get(() -> Dungeon.level.traps.get(cell).visible
				&& Dungeon.hero.buff(EngineerTalents.Vigilance.class) != null), "旧卷藏警觉仍能读卷触发");
		h.world("遭遇另一处隐藏陷阱", () -> {
			Level.set(pos, Terrain.SECRET_TRAP);
			Dungeon.level.setTrap(new AlarmTrap(), pos);
			Dungeon.level.occupyCell(Dungeon.hero);
		});
		h.check(h.get(() -> Dungeon.level.traps.get(pos).visible && Dungeon.level.traps.get(pos).active
				&& Dungeon.hero.buff(EngineerTalents.Vigilance.class) == null), "保护一次并揭示隐藏陷阱");
		h.world("再次踏入", () -> Dungeon.level.occupyCell(Dungeon.hero));
		h.check(h.get(() -> !Dungeon.level.traps.get(pos).active), "下一次正常触发");
		h.world("相邻特殊门", () -> {
			Level.set(pos, Terrain.EMPTY);
			Level.set(cell, Terrain.DOOR);
			SpecialDoors.add(Dungeon.level, cell).oneShot();
			Dungeon.hero.talents.get(1).put(Talent.DISMANTLE_URGE, 1);
		});
		float time = h.now();
		h.use(h.get(() -> Dungeon.hero.belongings.getItem(MultiTool.class)), MultiTool.AC_DISARM);
		h.tryTap(cell);
		h.check(h.now() == time && h.get(() -> Dungeon.level.map[cell] == Terrain.DOOR
				&& SpecialDoors.get(Dungeon.level, cell) != null), "特殊门不能被拆解绕过");
	}
}
