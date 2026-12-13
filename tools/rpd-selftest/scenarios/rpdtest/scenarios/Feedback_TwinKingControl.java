package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollShamanKing;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GnollKingBossLevel;

import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_TwinKingControl implements Scenario {

	@Override
	public String describe() {
		return "双王麻痹期间不新召唤守卫、不施放凝视，解除后恢复技能";
	}

	private long shadows() {
		return Dungeon.level.mobs.stream().filter(m -> m instanceof GnollKing.GnollGuardShadow).count();
	}

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "RPDTEST");
		h.setHeroHP(300, 300);
		h.gotoLevel(15, GnollKingBossLevel.class);
		h.world("双王出场时受到麻痹", () -> {
			Dungeon.level.seal();
			for (Mob mob : Dungeon.level.mobs) {
				if (mob instanceof GnollKing || mob instanceof GnollShamanKing) {
					Buff.affect(mob, Paralysis.class, 18f);
				}
			}
		});
		GnollKing king = h.get(() -> (GnollKing) Dungeon.level.mobs.stream()
				.filter(m -> m instanceof GnollKing).findFirst().get());
		GnollShamanKing shaman = h.get(() -> (GnollShamanKing) Dungeon.level.mobs.stream()
				.filter(m -> m instanceof GnollShamanKing).findFirst().get());
		h.rest(3);
		h.require(h.get(() -> shaman.paralysed > 0 && king.paralysed > 0), "双王仍处于麻痹中");
		h.check(h.get(() -> shaman.buff(GnollShamanKing.LaserAttack.class) == null), "大祭司不消耗召唤冷却");
		h.check(h.get(() -> king.buff(GnollKing.EyeAttack.class) == null), "酋长不施加凝视");
		h.check(h.get(() -> shadows() == 0), "没有召出守卫");
		h.saveAndReload();
		h.rest(1);
		h.check(h.get(() -> shadows() == 0), "读档续战也不绕过麻痹");
		h.world("解除麻痹", () -> {
			for (Mob mob : Dungeon.level.mobs) Buff.detach(mob, Paralysis.class);
		});
		h.rest(3);
		h.check(h.get(() -> shadows() == 2), "恢复行动后只召出一对守卫");
	}
}
