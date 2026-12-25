package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerTalents;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MagneticCrown;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TrapHack;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Scenario;

public class CrownLanding implements Scenario {
	public String describe() { return "磁力王冠落地、隐藏陷阱、飞行与警觉"; }

	public static class Counter extends Trap {
		@Override public String name() { return "计数陷阱"; }
		int hits;
		Char source;
		@Override public void trigger(Char ch) {
			source = ch;
			super.trigger(ch);
		}
		@Override public void activate() { hits++; }
	}

	static Counter install(int cell) {
		Level.set(cell, Terrain.SECRET_TRAP);
		Counter trap = new Counter();
		Dungeon.level.setTrap(trap.hide(), cell);
		return trap;
	}

	public void run(H h) {
		Arena.start(h);
		MagneticCrown crown = h.give(new MagneticCrown());
		h.useAndWait(crown, EquipableItem.AC_EQUIP);
		int cell = Arena.c(13, 10);
		Rat rat = Arena.dummy(h, cell + 1);
		Counter first = h.get(() -> install(cell));
		h.useOn(crown, MagneticCrown.AC_ACTIVATE, cell);
		h.check(h.get(() -> rat.pos == cell && first.hits == 1 && first.source == rat
				&& first.visible && !first.active), "被吸过来的地面敌人触发暗陷阱一次");
		h.check(h.get(() -> {
			Bundle b = new Bundle();
			crown.storeInBundle(b);
			return b.getInt("exp") == 15 && first.mcOnlyUpgrade && "2/3".equals(crown.status());
		}), "一次陷阱奖励和一次充能消耗");
		int air = Arena.c(13, 12);
		Rat bat = Arena.dummy(h, air + 1);
		Counter second = h.get(() -> {
			bat.flying = true;
			return install(air);
		});
		h.useOn(crown, MagneticCrown.AC_ACTIVATE, air);
		h.check(h.get(() -> bat.pos == air && second.hits == 0 && second.active && !second.visible
				&& !second.mcOnlyUpgrade), "飞行单位不会踩中、揭示或消耗陷阱奖励");
		int safe = Arena.c(9, 10);
		Counter third = h.get(() -> {
			Buff.affect(Dungeon.hero, EngineerTalents.Vigilance.class);
			return install(safe);
		});
		h.useOn(crown, MagneticCrown.AC_ACTIVATE, safe);
		h.check(h.get(() -> Dungeon.hero.pos == safe && third.hits == 0 && third.visible && third.active
				&& Dungeon.hero.buff(EngineerTalents.Vigilance.class) == null), "警觉仍能阻止英雄触发暗陷阱");
		h.world("正常落地与破解", () -> {
			Counter walk = install(rat.pos);
			Dungeon.level.occupyCell(rat);
			h.check(walk.hits == 0 && !walk.visible && walk.active, "普通怪物自行走过暗陷阱不触发");
			TrapHack.hack(walk);
			rat.alignment = Char.Alignment.ALLY;
			Dungeon.level.occupyCell(rat);
			h.check(walk.hits == 0 && walk.active, "已破解陷阱保留友方保护");
		});
	}
}
