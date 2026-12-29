package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;

import rpdtest.H;
import rpdtest.Scenario;

import static rpdtest.scenarios.CrocodileDive.*;
import static rpdtest.scenarios.RegionBossSupport.*;

public class CrocodilePools implements Scenario {
	public String describe() { return "鳄鱼只潜入相连水面，岸边有人时换空格，水干后不消失"; }

	public void run(H h) {
		int step = pool(h);
		int hero = h.heroPos();
		int shore = hero - 4 * step;
		int dive = shore + step;
		int w = h.get(() -> Dungeon.level.width());
		h.world("隔离两片水域", () -> {
			SewerCrocodile boss = find(SewerCrocodile.class);
			Level.set(shore + 2 * step, Terrain.EMPTY);
			boss.move(dive, false);
			h.check(!hidden() && Actor.findChar(dive) == boss, "隔着干地不会潜伏");
			boss.move(shore, false);
			Level.set(shore + 2 * step + w, Terrain.WATER);
			Buff.prolong(boss, Slow.class, 8f);
			boss.move(dive, false);
			h.check(hidden() && Actor.findChar(dive) == null, "斜向相连的水面可潜伏");
		});
		Rat occupied = Arena.dummy(h, hero - step);
		h.tap(hero - step - w);
		h.world("被占据的水边", () -> {
			h.require(!hidden(), "上岸即现身");
			SewerCrocodile boss = find(SewerCrocodile.class);
			int toward = new Ballistica(Dungeon.hero.pos, dive, Ballistica.STOP_TARGET).path.get(1);
			h.check(Actor.findChar(hero - step) == occupied && boss.pos == (toward == hero - step ? hero : toward),
					"落坑时目标占格，沿锁链方向退一步并避开旁人");
			h.check(boss.buff(Slow.class) != null && boss.buff(Slow.class).cooldown() > 0, "既有状态没有被清空");
			h.check(Dungeon.hero.HP == 1000 && !Dungeon.hero.rooted, "没有伏击");
		});
		h.world("再次入水", () -> {
			SewerCrocodile boss = find(SewerCrocodile.class);
			boss.move(shore, false);
			boss.move(dive, false);
			h.check(!hidden(), "冷却时不能连续潜伏");
			boss.state = boss.PASSIVE;
			Buff.detach(boss, Slow.class);
		});
		advance(h, 4);
		h.world("冷却后再次入水", () -> {
			SewerCrocodile boss = find(SewerCrocodile.class);
			boss.move(shore, false);
			boss.state = boss.HUNTING;
			boss.aggro(Dungeon.hero);
			boss.move(dive, false);
			h.require(hidden(), "重新入水可潜伏");
			Level.set(dive, Terrain.EMPTY);
			int width = Dungeon.level.width();
			for (int i = -1; i <= 1; i++) Level.set(dive + step + i*width, Terrain.WALL);
		});
		advance(h, 1);
		h.world("下潜处变干", () -> {
			h.require(!hidden(), "水域消失后能现身");
			SewerCrocodile boss = find(SewerCrocodile.class);
			h.check(Actor.findChar(boss.pos) == boss && boss.pos != Dungeon.hero.pos && BossHealthBar.isAssigned(boss), "不和其他角色重叠");
			h.check(boss.pos == dive, "潜水点干涸且能站立时原地上岸，不能隔墙追到玩家身边，实际 " + boss.pos + " 预期 " + dive);
			h.check(Dungeon.hero.HP == 1000 && !Dungeon.hero.rooted, "不会在断开的水域伏击");
		});
	}
}
