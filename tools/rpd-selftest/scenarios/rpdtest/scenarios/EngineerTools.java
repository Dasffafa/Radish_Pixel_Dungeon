package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.items.MetalPart;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.PulseWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MultiTool;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TrapHack;
import rpdtest.H;
import rpdtest.Scenario;

public class EngineerTools implements Scenario {
	@Override
	public String describe() {
		return "工程师开局、脉冲骇入与军刀拆卸、工匠产量、机械敌人防重复拆解";
	}

	private static int parts() {
		MetalPart part = Dungeon.hero.belongings.getItem(MetalPart.class);
		return part == null ? 0 : part.quantity();
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		PulseWand wand = h.get(() -> Dungeon.hero.belongings.getItem(PulseWand.class));
		h.checkFatal(wand != null && h.get(() -> wand.curCharges == 1), "开局发放充满的脉冲法杖");
		int pos = h.heroPos(), cell = pos + 2;
		h.world("布设警报陷阱", () -> {
			Level.set(cell, Terrain.TRAP);
			Dungeon.level.setTrap(new AlarmTrap().reveal(), cell);
		});
		h.useOn(wand, Wand.AC_ZAP, cell);
		h.check(h.get(() -> TrapHack.isHacked(Dungeon.level.traps.get(cell))), "脉冲命中可骇入陷阱");
		h.saveAndReload();
		h.check(h.get(() -> TrapHack.isHacked(Dungeon.level.traps.get(cell))
				&& Dungeon.level.passable[cell] && !Dungeon.level.avoid[cell]), "读档保留骇入与安全寻路");
		MultiTool tool = h.get(() -> Dungeon.hero.belongings.getItem(MultiTool.class));
		h.world("移至陷阱检查友方安全", () -> {
			Dungeon.hero.pos = cell;
			Dungeon.hero.sprite.place(cell);
			Dungeon.level.occupyCell(Dungeon.hero);
		});
		h.check(h.get(() -> Dungeon.level.traps.get(cell).active), "工程师不会踩响已骇入陷阱");
		int energy = h.get(() -> Dungeon.energy);
		h.useOn(tool, MultiTool.AC_DISARM, cell);
		h.check(h.get(() -> parts() == 1 && Dungeon.energy == energy + 1 && Dungeon.level.traps.get(cell) == null),
				"拆除已骇入的活动陷阱获得零件与炼金能量");
		h.world("工匠拆解失效陷阱", () -> {
			Dungeon.hero.subClass = HeroSubClasses.CRAFTSMAN;
			Level.set(cell, Terrain.INACTIVE_TRAP);
			Dungeon.level.setTrap(new AlarmTrap().reveal(), cell).active = false;
		});
		h.useOn(tool, MultiTool.AC_DISARM, cell);
		h.check(h.get(() -> parts() == 3 && Dungeon.energy == energy + 1), "工匠拆除失效陷阱得双份零件");
		DM100 machine = h.spawn(new DM100(), cell + 1);
		h.world("拆解欲望", () -> {
			Dungeon.hero.talents.get(1).put(Talent.DISMANTLE_URGE, 2);
			Dungeon.hero.HP = Dungeon.hero.HT = 1000;
		});
		h.useOn(tool, MultiTool.AC_DISARM, machine.pos);
		h.check(h.get(() -> parts() == 5 && machine.buff(Cripple.class) != null), "机械被拆后残废且工匠得双份零件");
		float time = h.now();
		h.use(tool, MultiTool.AC_DISARM);
		h.tryTap(machine.pos);
		h.check(h.get(() -> parts() == 5) && h.now() == time, "同一机械不能重复拆解刷零件");
		h.world("击杀机械", () -> machine.die(Dungeon.hero));
		h.check(h.get(() -> Dungeon.level.heaps.get(machine.pos) != null &&
				Dungeon.level.heaps.get(machine.pos).items.stream().anyMatch(i -> i instanceof MetalPart && i.quantity() == 2)),
				"工匠击杀机械掉落双份零件");
	}
}
