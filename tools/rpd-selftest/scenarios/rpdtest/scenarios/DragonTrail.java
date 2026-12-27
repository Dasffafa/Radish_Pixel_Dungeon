package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.moonlight.FatedDraw.FatedDrawTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CapeOfThorns;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.PathFinder;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class DragonTrail implements Scenario {
	public String describe() { return "巨龙沿路追击、无路破岩，撞墙与反伤触发破鳞的时序"; }

	private static CaveDragon dragon() { return find(CaveDragon.class); }

	private static boolean step(int cell) {
		return Reflect.call(dragon(), "getCloser", new Class[]{int.class}, cell);
	}

	private static void checkTimer(H h, String source) {
		h.require(h.get(() -> dragon().HP < 300 && pending(dragon()).equals("PHASE")
				&& (int)Reflect.get(dragon(), "windup") == 2), source + "触发破鳞");
		move(h, h.get(() -> Dungeon.level.entrance()));
		advance(h, 1);
		h.check(h.get(() -> pending(dragon()).equals("PHASE") && (int)Reflect.get(dragon(), "windup") == 1),
				source + "后第一回合剩余 " + h.get(() -> (int)Reflect.get(dragon(), "windup")));
		h.saveAndReload();
		advance(h, 1);
		h.check(h.get(() -> pending(dragon()).equals("null") && dragon().cores() == 2),
				source + "后第二回合释放，实际 " + h.get(() -> pending(dragon())));
	}

	private static int arena(H h) {
		h.gotoLevel(18, DragonBossLevel.class);
		int c = h.get(() -> dragon().pos);
		int w = h.get(() -> Dungeon.level.width());
		h.fillTerrain(c % w - 6, c / w - 6, c % w + 6, c / w + 6, Terrain.EMPTY);
		move(h, c+5);
		h.world("先让巨龙苏醒", () -> {
			while (dragon().cores() > 0) find(DragonCore.class).banish();
			hit(dragon(), 1);
		});
		advance(h, 1);
		advance(h, 2);
		return c;
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "DRAGONRSH");
		h.setHeroHP(1000, 1000);
		h.give(new Pickaxe());
		int c = arena(h);
		int w = h.get(() -> Dungeon.level.width());
		for (int y = -2; y <= 2; y++) h.setTerrain(c + 3 + w*y, Terrain.WALL);
		h.world("侧方有通路，英雄横移一格", () -> {
			h.require(step(c+5), "向目标走一步");
			PathFinder.Path route = Reflect.get(dragon(), "path");
			h.check(route != null && !route.isEmpty() && route.getLast() == c+5, "复用普通怪物的追击路线");
			if (route != null && !route.isEmpty()) {
				int expected = route.getFirst();
				h.check(step(c+5+w) && dragon().pos == expected && route.getLast() == c+5+w,
						"目标横移时延长或缩短路线末端，沿原路线迈步");
			}
			dragon().move(c, false);
			dragon().sprite.place(c);
		});
		for (int offset : PathFinder.NEIGHBOURS8) h.setTerrain(c + offset, Terrain.WALL);
		h.world("岩石围住，没有普通路线", () -> {
			h.check(step(c+5) && dragon().pos == c+1 && Dungeon.level.openSpace[c+1], "仍能破岩走出封闭空间");
		});

		int start = arena(h);
		h.world("冲刺前卡在血线之上", () -> {
			dragon().HP = 301;
			dragon().move(start-3, false);
			dragon().sprite.place(start-3);
		});
		h.setTerrain(start-1, Terrain.WALL);
		DragonPowers.prime(h, "BURROW", 0);
		advance(h, 1);
		checkTimer(h, "冲刺撞墙");

		int next = arena(h);
		move(h, next+1);
		h.world("用荆棘斗篷反弹巨龙的真实近战攻击", () -> {
			CaveDragon d = dragon();
			d.HP = 301;
			d.aggro(Dungeon.hero);
			Reflect.set(d, "pursue", true);
			Dungeon.hero.belongings.armor = null;
			Reflect.set(Dungeon.hero, "defenseSkill", 0);
			CapeOfThorns cape = new CapeOfThorns();
			Dungeon.hero.belongings.artifact = cape;
			cape.activate(Dungeon.hero);
			cape.charge(Dungeon.hero, 200);
			Buff.affect(Dungeon.hero, FatedDrawTracker.class).activate(Dungeon.hero);
		});
		advance(h, 1);
		checkTimer(h, "普攻反伤");
	}
}
