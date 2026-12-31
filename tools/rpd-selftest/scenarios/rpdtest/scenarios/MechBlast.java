package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfPsionicBlast;
import rpdtest.H;
import rpdtest.Scenario;

public class MechBlast implements Scenario {

	public String describe() { return "满血机甲实际承受灵爆"; }

	public void run(H h) {
		MechBattle.enter(h);
		DwarfMech mech = h.get(() -> RegionBossSupport.find(DwarfMech.class));
		h.require(h.get(() -> Dungeon.level.heroFOV[mech.pos] && mech.HP == mech.HT && mech.shielding() == 0),
				"满血无盾机甲处于灵爆范围");
		h.useAndWait(h.give(new ScrollOfPsionicBlast()), Scroll.AC_READ);
		h.check(h.get(() -> mech.HT - mech.HP == 300 && mech.exposed()),
				"灵爆受首领抗性后只应用单次上限，实际扣血 " + (mech.HT - mech.HP));
		h.screenshot("psionic");
	}
}
