package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.DesperateAdventurer;
import com.shatteredpixel.shatteredpixeldungeon.items.Blueprint;
import com.shatteredpixel.shatteredpixeldungeon.items.LiquidMetal;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Blandfruit;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity;
import com.shatteredpixel.shatteredpixeldungeon.items.remains.BowFragment;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlink;
import rpdtest.H;
import rpdtest.Scenario;

public class RegionalConsumption implements Scenario {
	@Override public String describe() {
		return "可回收符石、砸碎无味果、制造机器人成功与失败的消耗判定";
	}

	@Override public void run(H h) {
		Arena.start(h);
		DesperateAdventurer mob = h.spawn(new DesperateAdventurer(), Arena.c(5, 10));
		h.world("远处旁观", () -> mob.state = mob.PASSIVE);
		int empty = Arena.c(13, 10);
		h.throwAt(h.give(new StoneOfAggression()), empty);
		h.check(h.get(() -> Dungeon.level.heaps.get(empty).peek() instanceof StoneOfAggression
				&& mob.buff(Adrenaline.class) == null), "敌意符石落空可以捡回");
		// 紧贴的目标让闪现落到英雄自身，被占用的落点不能传送。
		Mob blocker = Arena.dummy(h, Arena.c(10, 9));
		h.throwAt(h.give(new StoneOfBlink()), blocker.pos);
		h.check(h.get(() -> Dungeon.level.heaps.get(Dungeon.hero.pos).peek() instanceof StoneOfBlink
				&& mob.buff(Adrenaline.class) == null), "闪现落点被占用时符石保留");
		h.throwAt(h.give(new StoneOfAggression()), blocker.pos);
		h.check(h.get(() -> mob.buff(Adrenaline.class) != null), "敌意符石命中才生效");
		h.world("清除激素涌动", () -> Buff.detach(mob, Adrenaline.class));
		int fruit = Arena.c(12, 13);
		h.throwAt(h.give(new Blandfruit().imbuePotion(new PotionOfPurity())), fruit);
		h.check(h.get(() -> Dungeon.level.heaps.get(fruit).peek() instanceof Blandfruit.Chunks
				&& mob.buff(Adrenaline.class) != null), "调制后的无味果砸碎时触发");
		h.world("清除激素涌动", () -> Buff.detach(mob, Adrenaline.class));
		BowFragment remnant = h.give(new BowFragment());
		h.useAndWait(remnant, BowFragment.AC_USE);
		h.check(h.get(() -> !Dungeon.hero.belongings.contains(remnant) && mob.buff(Adrenaline.class) != null),
				"一次性遗物生效后触发");
		h.world("清除激素涌动", () -> Buff.detach(mob, Adrenaline.class));
		Blueprint blueprint = h.give(new Blueprint());
		h.use(blueprint, Scroll.AC_READ);
		h.waitReady();
		h.check(h.get(() -> Dungeon.hero.belongings.contains(blueprint) && mob.buff(Adrenaline.class) == null),
				"没有液金时不消耗蓝图，不加速");
		h.give(new LiquidMetal().quantity(16));
		h.read(blueprint);
		h.world("造出一台机器人", () -> {
			h.check(!Dungeon.hero.belongings.contains(blueprint)
					&& Dungeon.hero.belongings.getItem(LiquidMetal.class).quantity() == 1
					&& Dungeon.level.mobs.stream().anyMatch(m -> m instanceof DM100), "消耗蓝图和十五液金");
			h.check(mob.buff(Adrenaline.class) != null && mob.buff(Adrenaline.class).cooldown() == 3f, "制作两回合后剩三回合");
		});
	}
}
