package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.GoblinRider;
import com.shatteredpixel.shatteredpixeldungeon.levels.SmallGrassMiniLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import rpdtest.H;
import rpdtest.Scenario;

public class MossRiderSpawn implements Scenario {
	public String describe() { return "苔藓洞窟骑手生成、重叠旧档和落点兜底"; }

	private void check(H h, SmallGrassMiniLevel level, String tag) {
		GoblinRider rider = null;
		int count = 0;
		for (Mob m : level.mobs) {
			if (m instanceof GoblinRider) {
				rider = (GoblinRider)m;
				count++;
			}
		}
		h.require(count == 1, tag + " 仅一个骑手");
		int cell = rider.pos;
		h.check(level.mobs.stream().filter(m -> m.pos == cell).count() == 1, tag + " 骑手独占地格 " + cell);
		h.check(level.passable[cell] && !level.solid[cell] && cell != level.entrance() && cell != level.exit(),
				tag + " 落点可用");
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, Arena.SEED);
		h.world("独立建图", () -> {
			long seed = Dungeon.seed;
			int depth = Dungeon.depth;
			String branch = Dungeon.branchId;
			try {
				Dungeon.branchId = Branches.MOSS;
				Dungeon.depth = 2;
				for (int i = 0; i < 48; i++) {
					Dungeon.seed = i;
					SmallGrassMiniLevel level = new SmallGrassMiniLevel();
					level.create();
					check(h, level, "种子 " + i);
					if (i == 0) {
						GoblinRider rider = (GoblinRider)level.mobs.stream().filter(GoblinRider.class::isInstance).findFirst().orElseThrow();
						Mob other = level.mobs.stream().filter(m -> m != rider).findFirst().orElseThrow();
						rider.pos = other.pos;
						Bundle data = new Bundle();
						// 保存环境效果时 Blob 从当前楼层取地图长度。
						Level previous = Dungeon.level;
						try {
							Dungeon.level = level;
							level.storeInBundle(data);
						} finally {
							Dungeon.level = previous;
						}
						SmallGrassMiniLevel restored = new SmallGrassMiniLevel();
						restored.restoreFromBundle(data);
						check(h, restored, "重叠旧档");
						h.check(restored.mobs.size() == level.mobs.size() && restored.findMob(other.pos) != null, "不删除怪物");
					}
				}
				SmallGrassMiniLevel blocked = new SmallGrassMiniLevel() {
					@Override public int randomRespawnCell(Char ch) {
						return ch instanceof GoblinRider ? -1 : super.randomRespawnCell(ch);
					}
				};
				blocked.create();
				check(h, blocked, "随机选格失败");
			} finally {
				Dungeon.branchId = branch;
				Dungeon.depth = depth;
				Dungeon.seed = seed;
				PathFinder.setMapSize(Dungeon.level.width(), Dungeon.level.height());
			}
		});
	}
}
