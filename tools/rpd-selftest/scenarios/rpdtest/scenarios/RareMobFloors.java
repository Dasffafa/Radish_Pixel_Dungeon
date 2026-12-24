package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Ghoul;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Succubus;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.watabou.utils.Random;
import java.util.ArrayList;
import rpdtest.H;
import rpdtest.Scenario;

public class RareMobFloors implements Scenario {
	public String describe() { return "跨区怪物只在下一位首领的前一层出现"; }

	private void check(H h, String branch, FloorLayout layout, int... floors) {
		Dungeon.layout = layout;
		Dungeon.branchId = branch;
		Class<?>[] rare = {Thief.class, Bat.class, Ghoul.class, Succubus.class};
		for (int d = 1; d <= layout.last; d++) {
			Class<?> expected = null;
			for (int i = 0; i < floors.length; i++) {
				if (floors[i] == d) expected = rare[i];
			}
			ArrayList<Class<? extends Mob>> actual = new ArrayList<>();
			Random.pushGenerator(77123);
			try {
				for (int i = 0; i < 2048; i++) Bestiary.addRareMobs(d, actual);
			} finally {
				Random.popGenerator();
			}

			int hits = 0;
			Random.pushGenerator(77123);
			try {
				for (int i = 0; i < 2048; i++) if (Random.Float() < 0.025f) hits++;
			} finally {
				Random.popGenerator();
			}
			h.check(expected == null ? actual.isEmpty() :
					hits > 0 && actual.size() == hits && new java.util.HashSet<>(actual).size() == 1
							&& actual.get(0) == expected, branch + " " + layout + " " + d + " 层出现 " + actual.size() + " 次");
		}
	}

	public void run(H h) {
		Arena.start(h);
		h.world("按实际层号分别检查新旧主线和支线", () -> {
			FloorLayout layout = Dungeon.layout;
			String branch = Dungeon.branchId;
			try {
				check(h, Branches.MAIN, FloorLayout.CLASSIC, 4, 9, 14, 19);
				check(h, Branches.MAIN, FloorLayout.EXPANDED, 5, 11, 17, 23);
				check(h, Branches.MOSS, FloorLayout.EXPANDED);
				check(h, Branches.MINING, FloorLayout.CLASSIC);
			} finally {
				Dungeon.layout = layout;
				Dungeon.branchId = branch;
			}
		});
	}
}
