package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfExperience;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import rpdtest.H;
import rpdtest.Scenario;

public class KillProgress implements Scenario {
	public String describe() { return "击杀经验按十分之一点累积，首层、首领、旧档与其他奖励不打折"; }

	public void run(H h) {
		Arena.start(h);
		Rat rat = Arena.dummy(h, Arena.c(12, 10));
		h.world("首层击杀", () -> {
			rat.die(Dungeon.hero);
			h.check(Dungeon.hero.expTenths() == 10, "首层一只鼠仍给一点");
			h.check(new Goo().experienceTenths(10) == 100, "首领奖励不变");
		});
		Rat next = Arena.dummy(h, Arena.c(13, 10));
		h.world("其他层击杀", () -> {
			int depth = Dungeon.depth;
			try {
				Dungeon.depth = 2;
				h.check(new Skeleton().experienceTenths(5) == 45, "五点经验折算为四点五");
				h.check(new Goo().experienceTenths(10) == 100, "离开首层后首领仍给全额");
				Dungeon.layout = FloorLayout.CLASSIC;
				h.check(next.experienceTenths(1) == 10, "五层一区旧档不变");
				Dungeon.layout = FloorLayout.EXPANDED;
				h.check(Dungeon.hero.killExpPoints(9) == 0 && Dungeon.hero.killExpPoints(45) == 4,
						"无余数时只预告这次能获得的整点");
				next.die(Dungeon.hero);
				h.check(Dungeon.hero.expProgress().equals("1/10") && Dungeon.hero.expTenths() == 19,
						"面板显示整数，后台保留九成经验");
				h.check(Dungeon.hero.killExpPoints(9) == 1 && Dungeon.hero.killExpPoints(45) == 5,
						"击杀显示下一次实际增加的整数点数，预览不消耗余数");
			} finally {
				Dungeon.depth = depth;
				Dungeon.layout = FloorLayout.EXPANDED;
			}
		});
		h.saveAndReload();
		h.world("跨档结转", () -> {
			Hero hero = Dungeon.hero;
			h.check(hero.expTenths() == 19, "读档保留小数");
			h.check(hero.expProgress().equals("1/10") && hero.killExpPoints(9) == 1,
					"读档后整数进度与下一次击杀预览不变");
			GamesInProgress.setUnknown(GamesInProgress.curSlot);
			GamesInProgress.Info info = GamesInProgress.check(GamesInProgress.curSlot);
			h.check(info != null && info.exp == 1 && info.expRemainder == 9, "存档列表保留小数");
			String branch = Dungeon.branchId;
			try {
				Dungeon.branchId = Branches.MOSS;
				for (int i = 0; i < 9; i++) hero.earnKillExp(1, new Rat());
			} finally {
				Dungeon.branchId = branch;
			}
			h.check(hero.lvl == 2 && hero.expTenths() == 0, "支线第一层也九折，十次合计九点");
			hero.earnExp(7, PotionOfExperience.class);
			h.check(hero.expProgress().equals("7/15"), "其他经验来源不受影响");
		});
		Rat weak = Arena.dummy(h, Arena.c(14, 10));
		h.world("等级上限", () -> {
			weak.maxLvl = 1;
			weak.die(Dungeon.hero);
			h.check(Dungeon.hero.expTenths() == 70, "超出怪物经验上限的击杀不给余数");
		});
	}
}
