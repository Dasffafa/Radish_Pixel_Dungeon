package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Brute;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM200;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Ghoul;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Golem;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deminion;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.HellFiend;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Scorpio;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Slime;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.watabou.utils.Random;
import java.util.List;
import rpdtest.H;
import rpdtest.Scenario;

public class ExpandedRotation implements Scenario {
	@Override public String describe() {
		return "核对五个区域每轮刷怪的前后段权重、火晶花错峰和经典档收尾阵容";
	}

	private int count(List<Class<? extends Mob>> mobs, Class<? extends Mob> family) {
		int n = 0;
		// 变种会替换原怪，仍占用同一个名额。
		for (Class<?> kind : mobs) if (family.isAssignableFrom(kind)) n++;
		return n;
	}

	private void region(H h, int start, Class<? extends Mob> early, int[] before,
			Class<? extends Mob> late, int[] after) {
		Dungeon.layout = FloorLayout.EXPANDED;
		for (int i = 0; i < 5; i++) {
			int depth = start + i;
			List<Class<? extends Mob>> mobs = Bestiary.getMobRotation(depth);
			h.check(count(mobs, early) == before[i] && count(mobs, late) == after[i],
					depth + " 层每轮 " + early.getSimpleName() + " 和 " + late.getSimpleName() + " 名额");
			if (depth >= 25) {
				h.check(count(mobs, FireCrystalFlower.class) == (depth == 26 || depth == 27 ? 1 : 0)
						&& count(mobs, HellFiend.class) == (depth >= 28 ? 1 : 0),
						depth + " 层火晶花与地狱恶鬼、巨型蝎子分开出现");
			}
		}
		int oldEnd = Dungeon.layout.rules(start + 4);
		Dungeon.layout = FloorLayout.CLASSIC;
		List<Class<? extends Mob>> old = Bestiary.getMobRotation(oldEnd);
		h.check(count(old, early) == before[4] && count(old, late) == after[4],
				"经典档 " + oldEnd + " 层不套用过渡层权重");
	}

	@Override public void run(H h) {
		Arena.start(h);
		h.world("检查一整轮的实际名额，不按单次抽样估算概率", () -> {
			FloorLayout layout = Dungeon.layout;
			String branch = Dungeon.branchId;
			Random.pushGenerator(2625);
			try {
				Dungeon.branchId = Branches.MAIN;
				region(h, 1, Gnoll.class, new int[]{0,2,3,2,1}, Slime.class, new int[]{0,0,0,1,2});
				region(h, 7, Skeleton.class, new int[]{3,3,2,2,1}, Necromancer.class, new int[]{0,0,1,1,2});
				region(h, 13, Brute.class, new int[]{1,2,2,2,1}, DM200.class, new int[]{0,0,1,1,2});
				region(h, 19, Ghoul.class, new int[]{3,1,1,1,0}, Golem.class, new int[]{0,0,1,2,3});
				region(h, 25, Deminion.class, new int[]{2,1,1,1,0}, Scorpio.class, new int[]{0,0,0,2,3});
				Dungeon.layout = FloorLayout.CLASSIC;
				h.check(count(Bestiary.getMobRotation(23), Scorpio.class) == 1, "经典档 23 层仍有巨型蝎子");
			} finally {
				Random.popGenerator();
				Dungeon.layout = layout;
				Dungeon.branchId = branch;
			}
		});
	}
}
