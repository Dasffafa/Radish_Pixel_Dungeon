package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual.Cast;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual.Skill;
import java.util.Arrays;
import rpdtest.H;
import rpdtest.Scenario;

public class TrollGround implements Scenario {

	public String describe() { return "全巢才裂地、厚掩体、重叠与原地形恢复"; }

	static int c(int x, int y) { return TrollArena.c(x,y); }

	static Cast slam(int x, int y) {
		Cast cast = new Cast();
		cast.skill = Skill.SLAM;
		cast.slot = 2;
		cast.center = c(x,y);
		cast.targets = new int[]{cast.center};
		return cast;
	}

	static void cast(Cast cast) { TrollArena.release(cast); }
	static Cast punch(int y) { return TrollSkills.lane(Skill.PUNCH, c(1,y-2), 1, 5); }

	static boolean gap(int cell) {
		TrollGodLevel a = TrollArena.arena();
		return a.map[cell] == Terrain.CHASM && a.pit[cell] && !a.passable[cell];
	}

	@Override
	public void run(H h) {
		TrollArena.start(h);
		h.placeHero(c(1,15));
		h.world("无血巢和部分血巢", () -> {
			TrollArena.hold();
			TrollGodLevel a = TrollArena.arena();
			int[] map = a.map.clone();
			for (int n = 0; n < 4; n++) {
				Statistics.spawnersAlive = n;
				cast(slam(9,8));
				cast(punch(4));
				h.check(Arrays.equals(map, a.map), "剩 " + n + " 座血巢时不破地");
			}
			Statistics.spawnersAlive = 4;
			Level.set(c(9,8), Terrain.WATER);
			int[] before = a.map.clone();
			Cast palm = slam(9,8);
			TrollRitual.area(a,palm);
			h.check(Arrays.equals(before,a.map), "预览不提前破地");
			cast(palm);
			int count = 0;
			for (int i = 0; i < before.length; i++) if (before[i] != a.map[i] && gap(i)) count++;
			h.check(count == 25 && gap(c(7,6)) && gap(c(11,10)) && !gap(c(12,10)), "只砸碎五乘五的预告范围 " + count);
			for (int x = 2; x <= 4; x++) h.require(a.placeShelf(c(x,3)), "三层书架 " + x);
			for (int x = 3; x <= 4; x++) h.require(a.placeShelf(c(x,4)), "两层书架 " + x);
			Cast fist = TrollSkills.lane(Skill.PUNCH,c(1,2),1,5);
			cast(fist);
			h.check(gap(c(19,2)) && gap(c(18,2)) && !gap(c(17,2)), "飞拳只碎边墙和紧邻一格");
			h.check(!a.avoid[c(19,2)] && a.solid[c(19,2)] && !a.passable[c(19,2)], "边界缺口仍禁止角色越界");
			h.check(!gap(c(19,3)) && !gap(c(18,3)) && a.map[c(4,3)] == Terrain.EMPTY, "三层挡拳，书架仍消耗");
			h.check(gap(c(19,4)) && gap(c(18,4)) && a.map[c(3,4)] == Terrain.EMPTY, "两层可穿过");
			cast(TrollSkills.lane(Skill.PUNCH, c(18,5),-1,5));
			cast(TrollSkills.lane(Skill.PUNCH,c(14,1),20,5));
			h.check(gap(c(0,5)) && gap(c(1,5)) && gap(c(14,15)) && gap(c(14,16)), "向左和向下都命中实际墙面");
			cast(TrollSkills.lane(Skill.BEAM,c(2,13),1,1));
			h.check(!gap(c(18,13)) && !gap(c(19,13)), "激光不破地");
			cast(slam(16,11));
		});
		h.frames(10);
		h.screenshot("broken");
		h.rest(7);
		h.saveAndReload();
		h.world("旧缺口和新缺口分别计时", () -> {
			h.check(gap(c(9,8)) && gap(c(19,4)) && TrollArena.arena().solid[c(19,4)], "读档保留坑和边界");
			cast(slam(12,8));
			cast(punch(11));
		});
		h.rest(22);
		h.check(h.get(() -> gap(c(9,8)) && gap(c(19,4))), "第二十九回合尚未恢复");
		h.rest(1);
		h.world("原定回合修复", () -> {
			TrollGodLevel a = TrollArena.arena();
			h.check(a.map[c(9,8)] == Terrain.WATER && a.water[c(9,8)] && a.map[c(19,4)] == Terrain.WALL
					&& a.map[c(18,4)] == Terrain.EMPTY, "第三十回合原位恢复水、墙、地板");
			h.check(!gap(c(10,8)) && gap(c(12,8)), "重叠不延长旧缺口");
		});
		Rat rat = Arena.dummy(h,c(8,11));
		h.world("墙地破损顺序不同", () -> {
			h.require(!gap(c(18,11)) && gap(c(19,11)), "掌击的地板先恢复，飞拳打出的墙洞仍在");
			cast(punch(11));
			h.check(!rat.isAlive(), "地板已补但墙还未恢复时仍从缺口坠落");
		});
		h.rest(7);
		h.check(h.get(() -> !gap(c(12,8))), "后砸的地板在自己的第三十回合恢复");
		h.screenshot("repaired");
	}
}
