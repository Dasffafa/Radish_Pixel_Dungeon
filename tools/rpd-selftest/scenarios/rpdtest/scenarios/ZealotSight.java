package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.GnollZealot;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.RegrowthBomb;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Scenario;

public class ZealotSight implements Scenario {
	@Override public String describe() { return "读档后立即引爆再生炸弹，清醒且看得见英雄的狂信徒共享首次治疗"; }

	private GnollZealot spawn(H h, int cell) {
		GnollZealot mob = new GnollZealot();
		mob.HP = 8;
		mob.state = mob.PASSIVE;
		return h.spawn(mob, cell);
	}

	@Override public void run(H h) {
		Arena.start(h);
		int center = Arena.c(8, 10), open = Arena.c(13, 10), blocked = Arena.c(10, 7), asleep = Arena.c(10, 13);
		spawn(h, open);
		spawn(h, blocked);
		GnollZealot sleeper = spawn(h, asleep);
		h.setTerrain(Arena.c(10, 8), Terrain.WALL);
		h.world("保留一枚已经点燃的再生炸弹", () -> {
			Buff.affect(sleeper, MagicalSleep.class);
			Bomb bomb = new RegrowthBomb();
			bomb.fuse = new Bomb.Fuse().ignite(bomb);
			Actor.addDelayed(bomb.fuse, 2f);
			Dungeon.level.drop(bomb, center);
		});
		h.saveAndReload();
		h.world("读档后立即引爆，只缺五点生命并排除自然回复", () -> {
			Buff.detach(Dungeon.hero, Regeneration.class);
			Dungeon.hero.HP = Dungeon.hero.HT - 5;
			Bomb.detonateLit(center);
			h.require(Dungeon.hero.buff(Healing.class) != null, "再生炸弹已给予英雄治疗");
		});
		// 同刻治疗先于怪物行动。等一次使首跳生效，不能先等狂信徒刷新视野。
		h.rest(1);
		h.world("检查首跳共享量、墙体遮挡与睡眠", () -> {
			GnollZealot witness = (GnollZealot) Actor.findChar(open);
			GnollZealot hidden = (GnollZealot) Actor.findChar(blocked);
			GnollZealot sleeping = (GnollZealot) Actor.findChar(asleep);
			h.require(Dungeon.hero.HP == Dungeon.hero.HT, "首跳实际恢复五点");
			h.require(sleeping.state == sleeping.SLEEPING, "对照狂信徒仍处于睡眠");
			h.check(witness.HP == 13, "清醒可见的狂信徒从八点恢复到十三点，实际 " + witness.HP);
			h.check(hidden.HP == 8, "墙后狂信徒不共享");
			h.check(sleeping.HP == 8, "沉睡狂信徒不共享");
		});
	}
}
