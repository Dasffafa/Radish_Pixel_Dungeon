package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfDestruction;
import rpdtest.H;
import rpdtest.Scenario;

public class DestructionImmunity implements Scenario {
	public String describe() { return "破灭之戒不能伤害敌法精英"; }
	public void run(H h) {
		Arena.start(h);
		Rat immune = Arena.dummy(h, Arena.c(9, 10));
		Rat normal = Arena.dummy(h, Arena.c(11, 10));
		h.world("同一轮同时灼烧两只敌人", () -> {
			Buff.affect(immune, ChampionEnemy.AntiMagic.class);
			RingOfDestruction ring = new RingOfDestruction();
			Dungeon.hero.belongings.ring = ring;
			ring.activate(Dungeon.hero);
			Dungeon.observe();
			RingOfDestruction.Destruction tick = Dungeon.hero.buff(RingOfDestruction.Destruction.class);
			tick.act();
			h.check(immune.HP == immune.HT, "敌法免疫");
			h.check(normal.HP < normal.HT, "普通敌人正常受伤");
		});
	}
}
