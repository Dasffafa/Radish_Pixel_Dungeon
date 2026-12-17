package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollShamanKing;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GnollKingBossLevel;
import rpdtest.H;
import rpdtest.Scenario;

public class BossOpening implements Scenario {
	public String describe() { return "双王及天狗两个阶段的触发步行动顺序"; }

	private void enter(H h, int cell, int expected, String phase) {
		h.world(phase, () -> {
			Dungeon.hero.move(cell);
			int count = 0;
			for (Mob boss : Dungeon.level.mobs) {
				if (boss instanceof Tengu || boss instanceof GnollKing || boss instanceof GnollShamanKing) {
					count++;
					h.check(boss.cooldown() == 1f, phase + boss.name() + " 首动间隔 " + boss.cooldown());
				}
			}
			h.require(count == expected, phase + " 已触发");
		});
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "BOS-SOP-ENI");
		h.gotoLevel(10, PrisonBossLevel.class);
		h.placeHero(23 * 32 + 10);
		enter(h, 24 * 32 + 10, 1, "天狗一阶段");
		h.saveAndReload();
		h.world("结束一阶段", () -> ((PrisonBossLevel)Dungeon.level).progress());
		h.placeHero(9 * 32 + 10);
		enter(h, 8 * 32 + 10, 1, "天狗二阶段");
		h.gotoLevel(15, GnollKingBossLevel.class);
		h.placeHero(182);
		enter(h, 183, 2, "豺狼双王");
	}
}
