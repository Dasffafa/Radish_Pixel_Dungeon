package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.KingAltars;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.GnollZealot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Shaman;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultShaman;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class CaveCityBolts implements Scenario {
	@Override public String describe() { return "三区四区普通法弹降伤，宝库和两类召唤术士保留原伤害"; }

	public static class Target extends Rat {
		int min, max;
		@Override public int defenseSkill(Char attacker) { return 0; }
		@Override public void damage(DamageInfo info) {
			min = Math.min(min, info.getBaseDamage());
			max = Math.max(max, info.getBaseDamage());
		}
	}

	private void check(H h, Target target, Mob caster, int low, int high) {
		target.min = Integer.MAX_VALUE;
		target.max = 0;
		caster.aggro(target);
		Random.pushGenerator(5420L);
		try {
			for (int n = 0; n < 512; n++) {
				Reflect.call(caster, "zap", new Class<?>[0]);
			}
		} finally {
			Random.popGenerator();
		}
		h.check(target.min == low && target.max == high, caster.getClass().getSimpleName()
				+ " 法术 " + target.min + "-" + target.max + "，预期 " + low + "-" + high);
	}

	@Override public void run(H h) {
		Arena.start(h);
		Target target = h.spawn(new Target(), Arena.c(13, 10));
		h.world("固定种子走实际施法路径并截取进入防御前的伤害", () -> {
			target.alignment = Char.Alignment.ALLY;
			check(h, target, new Shaman.RedShaman(), 5, 13);
			check(h, target, new Shaman.BlueShaman(), 5, 13);
			check(h, target, new Shaman.PurpleShaman(), 5, 13);
			check(h, target, new GnollZealot(), 5, 13);
			check(h, target, new Warlock(), 10, 16);
			check(h, target, new VaultShaman(), 6, 15);
			check(h, target, new DwarfKing.DKWarlock(), 12, 18);
			check(h, target, new KingAltars.Caster(), 12, 18);
		});
	}
}
