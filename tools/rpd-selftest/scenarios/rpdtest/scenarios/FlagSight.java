package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnemyFlag;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Scenario;

public class FlagSight implements Scenario {
	@Override public String describe() { return "前线旗读档后首次示警，检查墙壁与友军"; }

	@Override public void run(H h) {
		Arena.start(h);
		EnemyFlag flag = h.give(new EnemyFlag());
		h.input("装备前线旗", () -> flag.doEquip(Dungeon.hero));
		h.waitReady();
		int front = Arena.c(13, 10), back = Arena.c(7, 10);
		h.spawn(new Rat(), front);
		h.spawn(new Rat(), back);
		h.setTerrain(back+1, Terrain.WALL);
		h.saveAndReload();
		Rat ally = h.spawn(new Rat(), Arena.c(10, 12));
		Rat asleep = h.spawn(new Rat(), Arena.c(11, 12));
		Rat neutral = h.spawn(new Rat(), Arena.c(12, 12));
		GnollGeomancer boss = h.spawn(new GnollGeomancer(), Arena.c(10, 7));
		h.world("读档后立即检查警戒", () -> {
			Buff.affect(asleep, MagicalSleep.class);
			neutral.alignment = Char.Alignment.NEUTRAL;
			ally.alignment = Char.Alignment.ALLY;
			ally.state = ally.SLEEPING;
			Rat east = (Rat)Actor.findChar(front);
			Rat west = (Rat)Actor.findChar(back);
			EnemyFlag.MobWarningProject alert = Dungeon.hero.buff(EnemyFlag.MobWarningProject.class);
			h.require(alert != null && east.state == east.SLEEPING && west.state == west.SLEEPING,
					"前线旗仍在主手，两侧敌人均未醒");
			// 把怪物行动排在示警之后，不能依赖怪物自己醒来或先刷新视野。
			for (Char target : new Char[]{east, west, ally, asleep, neutral, boss}) Actor.delayChar(target, 3);
			alert.timeToNow();
		});
		h.rest(1);
		h.world("前线旗已经示警，怪物尚未行动", () -> {
			Rat east = (Rat)Actor.findChar(front);
			Rat west = (Rat)Actor.findChar(back);
			h.check(east.state == east.HUNTING && east.isTargeting(Dungeon.hero), "首次示警就追向视野内的英雄");
			h.check(boss.state == boss.SLEEPING, "地卜师仍要由镐子唤醒");
			h.check(asleep.state == asleep.SLEEPING && asleep.buff(MagicalSleep.class) != null, "不绕过魔法睡眠");
			h.check(west.state == west.SLEEPING && ally.state == ally.SLEEPING
					&& neutral.state == neutral.SLEEPING, "墙后的怪物、友军和中立生物不受影响");
		});
	}
}
