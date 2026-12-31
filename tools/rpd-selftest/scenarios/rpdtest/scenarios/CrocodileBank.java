package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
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
			hit(find(SewerCrocodile.class), 500);
		});

		int dir = resetPool(h);
		SewerCrocodile other = h.get(() -> find(SewerCrocodile.class));
		int origin = other.pos;
		h.world("两格小水潭", () -> {
			int w = Dungeon.level.width();
			for (int k = -1; k <= 2; k++) for (int y = -1; y <= 1; y++) {
				Level.set(origin + k * dir + y * w, y == 0 && (k == 0 || k == 1) ? Terrain.WATER : Terrain.EMPTY);
			}
			Level.set(Dungeon.hero.pos, Terrain.EMPTY);
			other.time = Actor.now() + .25f;
			hit(other, 1);
			h.require(hidden(), "潜入小水潭");
		});
		Arena.dummy(h, origin);
		Arena.dummy(h, origin + dir);
		advance(h, 2);
		h.world("整片水域被占满", () -> {
			h.require(!hidden() && Actor.findChar(other.pos) == other, "仍能安全出水");
			h.check(other.pos != origin && other.pos != origin + dir && other.pos != Dungeon.hero.pos,
					"不与水里的角色重叠");
			h.check(other.pos == origin + 2*dir && Dungeon.level.water[other.pos] && Dungeon.hero.HP == 1000,
					"坑位本身空闲时直接出现在坑里，不要求原水面还有空位");
		});
	}
}
