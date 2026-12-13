package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.MetalPart;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.PulseWand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MultiTool;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TrapHack;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerDismantling implements Scenario {

	@Override
	public String describe() {
		return "军刀选格、单个拆解、目标校验、回合与读档";
	}

	private static int parts() {
		MetalPart part = Dungeon.hero.belongings.getItem(MetalPart.class);
		return part == null ? 0 : part.quantity();
	}

	private static MultiTool tool() {
		return Dungeon.hero.belongings.getItem(MultiTool.class);
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		int pos = h.heroPos();
		int width = h.get(() -> Dungeon.level.width());
		MultiTool equipped = h.get(EngineerDismantling::tool);
		h.check(h.get(() -> equipped.actions(Dungeon.hero).contains(MultiTool.AC_DISARM)), "装备的军刀提供拆解");
		h.check(h.get(() -> !Dungeon.hero.belongings.getItem(PulseWand.class).actions(Dungeon.hero)
				.contains(MultiTool.AC_DISARM)), "法杖负责施法，不能代替军刀拆解");
		h.check(h.get(() -> !equipped.info().contains("%1$")), "说明不显示未填充的格式串");
		h.useAndWait(equipped, EquipableItem.AC_UNEQUIP);
		h.saveAndReload();
		MultiTool tool = h.get(EngineerDismantling::tool);
		h.checkFatal(h.get(() -> tool != null && tool.actions(Dungeon.hero).contains(MultiTool.AC_DISARM)),
				"读档后背包中的军刀可以拆解");
		int spent = pos - 1, active = pos + 1, door = pos + width;
		h.world("脚下与邻格有多个目标", () -> {
			for (int cell : new int[]{pos, spent, spent - 1}) {
				Level.set(cell, Terrain.INACTIVE_TRAP);
				Dungeon.level.setTrap(new AlarmTrap().reveal(), cell).active = false;
			}
			Level.set(active, Terrain.TRAP);
			Dungeon.level.setTrap(new AlarmTrap().reveal(), active);
			Level.set(door, Terrain.DOOR);
			Dungeon.energy = 0;
		});
		float time = h.now();
		h.use(tool, MultiTool.AC_DISARM);
		h.input("取消拆解", GameScene::cancelCellSelector);
		h.check(h.now() == time && h.get(() -> parts() == 0), "取消不耗时也不给零件");
		for (int invalid : new int[]{spent - 1, active, door}) {
			h.use(tool, MultiTool.AC_DISARM);
			h.check(!h.tryTap(invalid) && h.now() == time && h.get(() -> parts() == 0),
					"远处陷阱、未骇入陷阱与未解锁的门不可拆 " + invalid);
		}
		h.useOn(tool, MultiTool.AC_DISARM, spent);
		h.check(h.now() - time == 3 && h.get(() -> parts() == 1 && Dungeon.energy == 0
				&& Dungeon.level.map[pos] == Terrain.INACTIVE_TRAP
				&& Dungeon.level.traps.get(spent) == null && Dungeon.level.traps.get(spent - 1) != null),
				"仅清除选中的失效陷阱，耗时三回合，获得一个零件");
		h.world("工匠骇入与门", () -> {
			TrapHack.hack(Dungeon.level.traps.get(active));
			Dungeon.hero.subClass = HeroSubClasses.CRAFTSMAN;
			Dungeon.hero.talents.get(1).put(Talent.DISMANTLE_URGE, 2);
		});
		time = h.now();
		h.useOn(tool, MultiTool.AC_DISARM, active);
		h.check(h.now() - time == 3 && h.get(() -> parts() == 3 && Dungeon.energy == 2
				&& Dungeon.level.traps.get(active) == null), "工匠拆骇入陷阱仅获得双份零件和能量");
		DM100 robot = h.spawn(new DM100(), pos - width);
		h.affect(robot, Paralysis.class, 20);
		time = h.now();
		h.useOn(tool, MultiTool.AC_DISARM, door);
		h.check(h.now() - time == 3 && h.get(() -> parts() == 5 && Dungeon.level.map[door] == Terrain.EMPTY
				&& robot.buff(Cripple.class) == null && Dungeon.level.map[pos] == Terrain.INACTIVE_TRAP),
				"相邻机械与脚下陷阱不抢目标，拆普通门耗时三回合");
		time = h.now();
		h.useOn(tool, MultiTool.AC_DISARM, robot.pos);
		h.check(h.now() - time == 2 && h.get(() -> parts() == 7 && robot.buff(Cripple.class) != null),
				"拆机械消耗两回合并施加残废");
		h.saveAndReload();
		time = h.now();
		h.use(h.get(EngineerDismantling::tool), MultiTool.AC_DISARM);
		h.check(!h.tryTap(pos - width) && h.now() == time && h.get(() -> parts() == 7
				&& Dungeon.level.findMob(pos - width).buff(Cripple.class) != null), "读档后仍残废且不可重复拆解");
	}
}
