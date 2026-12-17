package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer.NecroSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.ClusteredSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.BonePile;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class ClusteredSkeletonDeath implements Scenario {
	public String describe() { return "聚合骷髅爆炸后的落点、残骨堆和独立掉落计数"; }

	public void run(H h) {
		Arena.start(h);
		h.world("核对两种怪物的掉落计数", () -> {
			ClusteredSkeleton mob = new ClusteredSkeleton();
			float base = mob.lootChance();
			Dungeon.LimitedDrops.GRUDGE_WEP.count++;
			h.check(mob.lootChance() == base, "缠怨灵的武器掉落不影响聚合骷髅");
			Dungeon.LimitedDrops.GRUDGE_WEP.count--;
			mob.createLoot();
			h.check(mob.lootChance() == base / 2, "聚合骷髅首次掉落后仅按自身计数衰减");
		});
		h.world("在互不重叠的区域触发爆炸", () -> {
			int[] ground = {Terrain.EMPTY, Terrain.WATER, Terrain.GRASS, Terrain.HIGH_GRASS, Terrain.FURROWED_GRASS};
			int[] blocked = {Terrain.WALL, Terrain.CHASM, Terrain.DOOR, Terrain.OPEN_DOOR, Terrain.TRAP, Terrain.SECRET_TRAP};
			int[] spawned = new int[ground.length];
			boolean free = true, inRange = true;
			int quantities = 0;
			Random.pushGenerator(391);
			try {
				for (int n = 0; n < 16; n++) {
					int center = Arena.c(3 + 5 * (n % 4), 3 + 5 * (n / 4));
					int[] cells = PathFinder.NEIGHBOURS8;
					for (int i = 0; i < ground.length; i++) Level.set(center + cells[i], ground[i]);
					Level.set(center + cells[5], blocked[2 * n % blocked.length]);
					Level.set(center + cells[6], blocked[(2 * n + 1) % blocked.length]);
					Rat rat = new Rat();
					rat.HT = rat.HP = 500;
					rat.pos = center + cells[7];
					GameScene.add(rat);
					ClusteredSkeleton mob = new ClusteredSkeleton();
					mob.pos = center;
					GameScene.add(mob);
					mob.die(null);
					for (int i = 0; i < ground.length; i++) {
						if (Actor.findChar(center + cells[i]) instanceof NecroSkeleton) spawned[i]++;
					}
					free &= Actor.findChar(center + cells[5]) == null && Actor.findChar(center + cells[6]) == null
							&& Actor.findChar(rat.pos) == rat && rat.HP < rat.HT;
					int bones = 0;
					for (Item item : Dungeon.level.heaps.get(center).items) {
						if (item instanceof BonePile) bones += item.quantity();
					}
					inRange &= bones >= 2 && bones <= 4;
					quantities |= 1 << bones;
				}
			} finally {
				Random.popGenerator();
			}
			for (int i = 0; i < ground.length; i++) {
				h.check(spawned[i] > 0 && spawned[i] < 16, "地形 " + ground[i] + " 实际生成 " + spawned[i] + "/16");
			}
			h.check(free, "墙、坑、门和陷阱不生成，已占格只结算伤害");
			h.check(inRange && quantities == 0b11100, "每次掉落 2 至 4 个残骨堆，三个数量均可出现");
		});
	}
}
