package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicStick;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import rpdtest.H;
import rpdtest.Scenario;

public class StaffConditioning implements Scenario {

	public String describe() { return "旧短棍格斗的连用、同类杖芯和跨存读衔接"; }

	private static boolean ready() {
		return Dungeon.hero.buff(MagicStick.class) != null;
	}

	public void run(H h) {
		Arena.start(h);
		Wand wand = h.give(new WandOfMagicMissile());
		int cell = Arena.c(13, 10);
		h.world("模拟旧天赋", () -> {
			Hero hero = Dungeon.hero;
			hero.belongings.setWeapon(new MagesStaff(new WandOfMagicMissile()));
			hero.talents.get(3).put(Talent.MAGIC_STICK, 4);
		});
		h.zap(wand, cell);
		h.require(h.get(StaffConditioning::ready), "普通法杖引出机会");
		float first = h.get(() -> Dungeon.hero.buff(MagicStick.class).cooldown());
		h.zap(wand, cell);
		h.check(h.get(() -> ready() && Dungeon.hero.buff(MagicStick.class).cooldown() == first),
				"连续施法会刷新时长");
		h.saveAndReload();
		h.check(h.get(StaffConditioning::ready), "读档后机会仍在");
		MagesStaff staff = h.get(() -> (MagesStaff) Dungeon.hero.belongings.weapon);
		float before = h.get(() -> Dungeon.hero.time);
		int charges = h.get(() -> staff.wand.curCharges);
		h.use(staff, Wand.AC_ZAP);
		h.tryTap(cell);
		float after = h.get(() -> Dungeon.hero.time);
		h.check(h.get(() -> staff.wand.curCharges) == charges - 1, "零耗时的施法实际消耗一次充能");
		h.check(after == before && !h.get(StaffConditioning::ready), "同类杖芯无需事先近战即可接上，实际耗时 " + (after - before));
		h.useOn(staff, Wand.AC_ZAP, cell);
		h.check(h.get(() -> Dungeon.hero.time) == after + 1 && !h.get(StaffConditioning::ready), "后续施法正常耗时，不会自我刷新");
	}
}
