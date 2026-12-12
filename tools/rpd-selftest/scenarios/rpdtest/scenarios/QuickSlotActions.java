package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MagneticCrown;
import rpdtest.H;
import rpdtest.Scenario;

public class QuickSlotActions implements Scenario {
	@Override
	public String describe() {
		return "同一神器的不同动作随存档保留，背包内磁力王冠显示充能";
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.WARRIOR, "RPDTEST");
		MagneticCrown crown = h.give(new MagneticCrown());
		h.check(h.get(() -> "3/3".equals(crown.status())), "背包内已鉴定王冠显示充能");
		DriedRose rose = h.give(new DriedRose());
		h.world("分配神器快捷动作", () -> {
			Dungeon.quickslot.setSlot(2, rose, DriedRose.AC_SUMMON);
			Dungeon.quickslot.setSlot(3, rose, DriedRose.AC_OUTFIT);
			Dungeon.quickslot.setSlot(4, rose, DriedRose.AC_SUMMON);
		});
		h.check(h.get(() -> Dungeon.quickslot.getItem(2) == null), "同动作移到新格");
		h.saveAndReload();
		h.check(h.get(() -> {
			DriedRose loaded = Dungeon.hero.belongings.getItem(DriedRose.class);
			return loaded != null && loaded != rose
					&& Dungeon.quickslot.getItem(3) == loaded && Dungeon.quickslot.getItem(4) == loaded
					&& DriedRose.AC_OUTFIT.equals(Dungeon.quickslot.getAction(3))
					&& DriedRose.AC_SUMMON.equals(Dungeon.quickslot.getAction(4));
		}), "读档后两个快捷动作指向同一件背包物品");
	}
}
