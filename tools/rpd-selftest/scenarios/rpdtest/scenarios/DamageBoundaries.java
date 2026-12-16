package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.VitaeBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfDestruction;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfChallenge.ChallengeArena;
import rpdtest.H;
import rpdtest.Scenario;

public class DamageBoundaries implements Scenario {
	public String describe() { return "决斗区域、生命坚壁与破灭反伤共用同一套减伤"; }

	public void run(H h) {
		Arena.start(h);
		Rat enemy = Arena.dummy(h, Arena.c(9, 10));
		h.world("减伤与致死取消", () -> {
			Hero hero = Dungeon.hero;
			Buff.affect(hero, ChallengeArena.class);
			for (Object source : new Object[]{enemy, this}) {
				int before = hero.HP;
				hero.damage(DamageInfo.magical(100, source));
				h.check(before - hero.HP == 67, "角色和非角色来源都只减一次");
			}
			RingOfDestruction ring = new RingOfDestruction();
			hero.belongings.ring = ring;
			ring.activate(hero);
			Dungeon.observe();
			RingOfDestruction.Destruction tick = hero.buff(RingOfDestruction.Destruction.class);
			hero.HP = 2;
			enemy.HP = enemy.HT = 2000;
			tick.act();
			h.check(hero.HP == 2 && enemy.HP == 2000, "决斗区域将反伤从三点降为两点，仍致死");
			Buff.detach(hero, ChallengeArena.class);

			hero.talents.get(3).put(Talent.VITAE_BOOST, 4);
			VitaeBuff vitae = Buff.affect(hero, VitaeBuff.class);
			vitae.addVitae(8);
			hero.damage(DamageInfo.magical(6, this));
			h.check(vitae.getVitae() == 4, "先减伤再扣临时生命");
			hero.damage(DamageInfo.of(3, DamageType.HUNGER, null, this));
			h.check(vitae.getVitae() == 1, "饥饿不减伤");
			hero.HP = 1;
			enemy.HP = enemy.HT = 2700;
			tick.act();
			h.check(enemy.HP == 2700 && vitae.getVitae() == 1, "四点反伤仍致死，不消耗临时生命");
			enemy.HP = 2000;
			tick.act();
			h.check(enemy.HP == 1940 && hero.HP == 1 && hero.getVitae() == 0, "三点反伤减至一点，恰好耗尽临时生命");
		});
	}
}
