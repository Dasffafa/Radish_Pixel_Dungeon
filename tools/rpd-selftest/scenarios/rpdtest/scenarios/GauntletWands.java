package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.TridentGauntlet;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning;
import rpdtest.H;
import rpdtest.Scenario;

public class GauntletWands implements Scenario {
	public String describe() { return "三叉护手的冰、雷、火法杖直伤，排除后续燃烧"; }

	public static class Target extends Rat {
		int direct;
		@Override public void damage(DamageInfo info) {
			int before = HP;
			super.damage(info);
			if (info.getSource() instanceof Wand) direct = before - HP;
		}
	}

	public void run(H h) {
		Arena.start(h);
		Target rat = h.spawn(new Target(), h.heroPos()+3);
		h.affect(rat, Paralysis.class, 100);
		h.world("穿戴护手", () -> {
			Dungeon.hero.belongings.secondaryArmor = new TridentGauntlet();
			Dungeon.hero.STR = 14;
			rat.HP = rat.HT = 2000;
		});
		for (Wand wand : new Wand[]{
				new WandOfLightning(){ @Override public int damageRoll(){ return 80; } },
				new WandOfFrost(){ @Override public int damageRoll(){ return 80; } },
				new WandOfFireblast(){ @Override public int damageRoll(){ return 80; } }}) {
			h.give(wand);
			h.world("重置直伤", () -> rat.direct = 0);
			h.useOn(wand, Wand.AC_ZAP, rat.pos);
			h.check(rat.direct == 96, wand.getClass().getSuperclass().getSimpleName()+" 80点直伤应提升至96，实际"+rat.direct);
		}
	}
}
