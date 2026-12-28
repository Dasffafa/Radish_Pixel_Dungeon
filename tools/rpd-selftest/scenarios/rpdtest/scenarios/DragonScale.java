package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.AlchemyMaterial.DragonBlood;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.DragonScaleTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import rpdtest.H;
import rpdtest.Scenario;

import static com.shatteredpixel.shatteredpixeldungeon.items.AlchemyMaterial.AC_USE;

public class DragonScale implements Scenario {
	public String describe() { return "龙血不覆盖机关或特殊地形，触发、读档、受阻与地面还原"; }

	@Override public void run(H h) {
		Arena.start(h);
		int cell = h.heroPos();
		DragonBlood blood = h.give(new DragonBlood());
		h.world("不能覆盖已有陷阱", () -> {
			blood.quantity(4);
			Level.set(cell, Terrain.TRAP);
			Dungeon.level.setTrap(new AlarmTrap().reveal(), cell);
		});
		float before = h.now();
		h.use(blood, AC_USE);
		h.check(h.now() == before && blood.quantity() == 4
				&& Dungeon.level.traps.get(cell) instanceof AlarmTrap, "已有机关不能覆盖");
		h.setTerrain(cell, Terrain.WATER);
		h.use(blood, AC_USE);
		h.check(h.now() == before && blood.quantity() == 4 && Dungeon.level.water[cell], "水面不能覆盖");
		h.setTerrain(cell, Terrain.EMPTY_DECO);
		h.useAndWait(blood, AC_USE);
		h.check(h.now() == before+1 && blood.quantity() == 3 && Dungeon.level.traps.get(cell) instanceof DragonScaleTrap,
				"耗一回合、一份龙血");
		h.saveAndReload();
		h.world("检视和走入", () -> {
			Trap trap = Dungeon.level.traps.get(cell);
			h.require(trap instanceof DragonScaleTrap && trap.visible && trap.active, "龙鳞保留");
			h.check(!trap.desc().contains("!!!") && !trap.name().contains("!!!"), "名称和说明可读");
			Dungeon.level.occupyCell(Dungeon.hero);
			h.check(trap.active && Dungeon.level.passable[cell] && !Dungeon.level.avoid[cell], "安全寻路及自身免触发");
		});
		h.tap(cell-1);
		h.screenshot("scale");
		Rat visitor = Arena.dummy(h, cell);
		h.world("触发条件", () -> {
			Trap trap = Dungeon.level.traps.get(cell);
			visitor.alignment = Char.Alignment.ALLY;
			Dungeon.level.occupyCell(visitor);
			h.check(trap.active, "友军安全");
			visitor.alignment = Char.Alignment.ENEMY;
			visitor.flying = true;
			Dungeon.level.occupyCell(visitor);
			h.check(trap.active, "飞行怪不触发");
			visitor.flying = false;
			Dungeon.level.occupyCell(visitor);
			h.check(Dungeon.level.traps.get(cell) == null && Dungeon.level.map[cell] == Terrain.EMPTY_DECO,
					"触发后还原地面，不留机关残骸");
		});
		h.rest(1);
		h.check(visitor.pos == cell+2 && visitor.HP == visitor.HT, "远离英雄两格，不额外造成撞击伤害");

		DragonBlood next = Dungeon.hero.belongings.getItem(DragonBlood.class);
		h.useAndWait(next, AC_USE);
		h.tap(cell-2);
		h.setTerrain(cell+1, Terrain.WALL);
		Rat blocked = Arena.dummy(h, cell-1);
		h.world("第二格是墙", () -> Dungeon.level.occupyCell(blocked));
		h.rest(1);
		h.check(blocked.pos == cell && blocked.HP == blocked.HT, "墙前停下");
		h.useAndWait(next, AC_USE);
		h.tap(cell-3);
		Rat stop = Arena.dummy(h, cell-1);
		Rat first = Arena.dummy(h, cell-2);
		h.world("第一格是角色", () -> Dungeon.level.occupyCell(first));
		h.rest(1);
		h.check(first.pos == cell-2 && Actor.findChar(cell-1) == stop && Dungeon.level.traps.get(cell-2) == null,
				"角色挡住落点，不穿过、不重复触发");
	}
}
