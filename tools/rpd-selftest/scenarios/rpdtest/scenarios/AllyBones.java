package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer.NecroSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.ClusteredSkeleton;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class AllyBones implements Scenario {
	public String describe() { return "聚合骷髅的阵营在分裂和读档后保留"; }

	private void verify(H h) {
		int friends = 0, enemies = 0;
		for (Mob mob : Dungeon.level.mobs) {
			if (!(mob instanceof NecroSkeleton)) continue;
			if (mob.pos % Dungeon.level.width() < 10) {
				friends++;
				h.check(mob.alignment == Char.Alignment.ALLY && mob.buff(Corruption.class) != null, "腐化后代仍为友军");
			} else {
				enemies++;
				h.check(mob.alignment == Char.Alignment.ENEMY, "普通骷髅后代仍敌对");
			}
		}
		h.check(friends > 0 && enemies > 0, "两边都有生成");
	}

	public void run(H h) {
		Arena.start(h);
		ClusteredSkeleton ally = h.spawn(new ClusteredSkeleton(), Arena.c(4, 4));
		ClusteredSkeleton enemy = h.spawn(new ClusteredSkeleton(), Arena.c(16, 4));
		h.world("分裂", () -> {
			Buff.affect(ally, Corruption.class);
			h.require(ally.alignment == Char.Alignment.ALLY, "腐化生效");
			Random.pushGenerator(104);
			try {
				ally.die(null);
				enemy.die(null);
			} finally {
				Random.popGenerator();
			}
			verify(h);
		});
		h.saveAndReload();
		h.world("读档", () -> verify(h));
	}
}
