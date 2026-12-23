package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Crab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Headcrab;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband.StolenTracker;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.remains.RemainsItem;
import rpdtest.H;
import rpdtest.Scenario;

public class HeadcrabLoot implements Scenario {
	public String describe() { return "猎头蟹等级上限内外、读档与偷取后的肉和遗物掉落"; }

	private void kill(H h, Crab crab, int level, boolean stolen, int expected, int relic) {
		h.world("击杀螃蟹", () -> {
			Dungeon.hero.lvl = level;
			if (stolen) Buff.affect(crab, StolenTracker.class).setItemStolen(true);
			crab.damage(DamageInfo.trueDamage(100, Dungeon.hero));
			Heap heap = Dungeon.level.heaps.get(crab.pos);
			int meat = 0, remains = 0;
			if (heap != null) {
				for (Item item : heap.items) {
					if (item instanceof MysteryMeat) meat += item.quantity();
					if (item instanceof RemainsItem) remains += item.quantity();
				}
			}
			String label = crab.getClass().getSimpleName() + " " + level + " 级，已偷取 " + stolen;
			h.check(meat == expected, label + " 生肉 " + meat);
			h.check(remains == relic, label + " 遗物 " + remains);
		});
	}

	public void run(H h) {
		Arena.start(h);
		kill(h, h.spawn(new Headcrab(), Arena.c(11, 10)), 11, false, 2, 1);
		kill(h, h.spawn(new Headcrab(), Arena.c(13, 10)), 12, false, 1, 1);
		kill(h, h.spawn(new Headcrab(), Arena.c(13, 12)), 11, true, 0, 1);
		kill(h, h.spawn(new Headcrab(), Arena.c(13, 8)), 12, true, 0, 1);
		kill(h, h.spawn(new Crab(), Arena.c(10, 12)), 12, false, 0, 0);
		int cell = Arena.c(14, 14);
		h.spawn(new Headcrab(), cell);
		h.saveAndReload();
		kill(h, h.get(() -> (Headcrab) Dungeon.level.findMob(cell)), 30, false, 1, 1);
	}
}
