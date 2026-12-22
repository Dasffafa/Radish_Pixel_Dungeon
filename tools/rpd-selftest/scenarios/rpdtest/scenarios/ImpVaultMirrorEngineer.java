package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.PulseWand;
import rpdtest.H;
import rpdtest.Scenario;

public class ImpVaultMirrorEngineer implements Scenario {
	public String describe() { return "工程师黑镜脉冲可实际发射，出库只恢复原件"; }

	private static PulseWand wand() {
		return Dungeon.hero.belongings.getItem(PulseWand.class);
	}

	public void run(H h) {
		h.newGame(HeroClasses.ENGINEER, "RPDTEST");
		ImpVault.enterFromMain(h, 19);
		h.check(h.get(() -> wand() == null), "原法杖被封存");
		ImpVaultMirror.claim(h);
		h.saveAndReload();
		PulseWand pulse = h.get(ImpVaultMirrorEngineer::wand);
		h.require(h.get(() -> pulse != null && pulse.curCharges == 1 && !ImpVaultMirror.canKeep(pulse)),
				"脉冲法杖有充能且不能带走");
		int pos = h.get(() -> Dungeon.hero.pos - Dungeon.level.width());
		Rat target = Arena.dummy(h, pos);
		h.use(pulse, PulseWand.AC_ZAP);
		h.selectCell(pos);
		h.waitReady();
		h.check(h.get(() -> pulse.curCharges == 0 && target.buff(Paralysis.class) != null), "脉冲消耗充能并麻痹目标");
		ImpVault.takeStatue(h);
		ImpVault.leave(h);
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.belongings.getAllItems(PulseWand.class).size() == 1
				&& wand().curCharges == 1), "返程只保留主线法杖与原充能");
	}
}
