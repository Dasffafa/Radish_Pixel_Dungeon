package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;

import rpdtest.H;
import rpdtest.Scenario;

import static rpdtest.scenarios.CrocodileDive.*;
import static rpdtest.scenarios.RegionBossSupport.*;

public class CrocodileBank implements Scenario {
	public String describe() { return "鳄鱼潜伏时可在水中移动，最后一步上岸立即引水，不抢攻击"; }

	public void run(H h) {
		int step = pool(h);
		int bank = h.heroPos() + step;
		enter(h, step);
		h.tap(bank - 2 * step);
		h.check(h.get(() -> hidden() && Dungeon.hero.pos == bank - 2 * step), "同一片水里移动不提前触发");
		h.tap(bank - step);
		h.check(h.get(() -> hidden()), "第三回合仍可行动");
		h.tap(bank);
		h.world("上岸当步", () -> {
			h.require(!hidden() && Dungeon.hero.pos == bank, "直接走上岸触发了出水");
			SewerCrocodile boss = find(SewerCrocodile.class);
			h.check(boss.pos == bank - step && boss.inWater(), "最近水边现身");
			h.check(Dungeon.level.map[bank] == Terrain.WATER && Dungeon.level.water[bank], "上岸格立即变水");
			h.check(!Dungeon.hero.rooted && Dungeon.hero.HP == 1000, "不受伏击或额外攻击");
			h.check(BossHealthBar.isAssigned(boss) && Actor.findChar(boss.pos) == boss, "重回地图并显示血条");
		});
		h.screenshot("bank");
		h.saveAndReload();
		advance(h, 1);
		h.world("上岸后读档", () -> {
			h.check(!hidden() && Dungeon.level.water[bank] && !Dungeon.hero.rooted, "地形已保存，不重复伏击");
			h.check(Dungeon.level.mobs.stream().filter(SewerCrocodile.class::isInstance).count() == 1, "首领唯一");
		});
	}
}
