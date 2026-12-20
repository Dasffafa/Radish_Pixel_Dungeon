package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.BigSnake_Zikk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.DemonLord;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Torturer;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ReachObstacles implements Scenario {
	public String describe() { return "拷问官和恶魔领主的两格攻击、大蛇喷毒受地形及生物阻挡"; }

	private boolean canHit(Mob mob) {
		return Reflect.call(mob, "canAttack", new Class[]{Char.class}, Dungeon.hero);
	}

	public void run(H h) {
		Arena.start(h);
		int hero = h.heroPos();
		int side = Arena.c(4, 4);
		Rat guard = Arena.dummy(h, side);
		h.world("两格攻击不能穿过墙或其他生物", () -> {
			for (Mob mob : new Mob[]{new Torturer(), new DemonLord()}) {
				String name = mob.name();
				for (int dir : new int[]{1, -1, Arena.W, -Arena.W, 1 + Arena.W, -1 - Arena.W}) {
					int between = hero + dir;
					mob.pos = between;
					h.check(canHit(mob), name + " 相邻 " + dir);
					mob.pos = hero + 2 * dir;
					h.check(canHit(mob), name + " 空地 " + dir);
					guard.pos = between;
					h.check(!canHit(mob), name + " 生物 " + dir);
					guard.pos = side;
					Level.set(between, Terrain.WALL);
					h.check(!canHit(mob), name + " 墙壁 " + dir);
					Level.set(between, Terrain.EMPTY);
				}
				mob.pos = hero + 3;
				h.check(!canHit(mob), name + " 三格不能近战");
				Buff.affect(mob, ChampionEnemy.Projecting.class);
				h.check(canHit(mob), name + " 保留索敌的额外距离");
			}
		});

		BigSnake_Zikk snake = h.spawn(new BigSnake_Zikk(), hero - 3 + Arena.W);
		int id = h.get(snake::id);
		h.world("复现三格横移一格纵移的墙角", () -> {
			snake.state = snake.PASSIVE;
			h.check(canHit(snake), "空旷斜线可以喷毒");
			for (int cell : new int[]{hero - 1, hero - 2 + Arena.W}) {
				guard.pos = cell;
				h.check(!canHit(snake), "毒液不穿过生物 " + cell);
				guard.pos = side;
				Level.set(cell, Terrain.WALL);
				h.check(!canHit(snake), "毒液不穿过墙 " + cell);
				Level.set(cell, Terrain.EMPTY);
			}
			Level.set(hero - 1 + Arena.W, Terrain.WALL);
			h.check(canHit(snake), "射线以外的墙不阻挡");
			Level.set(hero - 1 + Arena.W, Terrain.EMPTY);
			Buff.affect(Dungeon.hero, Poison.class).set(4);
			h.check(!canHit(snake), "目标中毒时停止喷毒");
			Buff.detach(Dungeon.hero, Poison.class);
			Level.set(hero - 1, Terrain.WALL);
		});
		h.saveAndReload();
		BigSnake_Zikk loaded = h.get(() -> (BigSnake_Zikk) Actor.findById(id));
		h.world("读档与攻击距离", () -> {
			h.check(!canHit(loaded), "读档后遮挡仍有效");
			Buff.affect(loaded, ChampionEnemy.Projecting.class);
			h.check(!canHit(loaded), "三格精英喷毒也不能绕墙");
			Level.set(hero - 1, Terrain.EMPTY);
			h.check(canHit(loaded), "精英喷毒在空地恢复");
			Buff.detach(loaded, ChampionEnemy.Projecting.class);
			for (int dist = 1; dist <= 4; dist++) {
				loaded.pos = hero - dist;
				h.check(canHit(loaded) == (dist == 1 || dist == 3), "咬击一格、喷毒三格 " + dist);
			}
			loaded.pos = hero - 3;
			loaded.sprite.place(loaded.pos);
			loaded.state = loaded.HUNTING;
			Reflect.set(loaded, "enemy", Dungeon.hero);
			boolean visible = loaded.sprite.visible;
			boolean heroVisible = Dungeon.hero.sprite.visible;
			int invisible = loaded.invisible;
			try {
				loaded.sprite.visible = Dungeon.hero.sprite.visible = false;
				loaded.invisible++;
				float before = loaded.cooldown();
				boolean done = Reflect.call(loaded, "doAttack", new Class[]{Char.class}, Dungeon.hero);
				Poison poison = Dungeon.hero.buff(Poison.class);
				h.check(done && loaded.cooldown() == before + 1, "不可见喷毒只花一回合且不等待动画");
				h.check(poison != null && "4".equals(poison.iconTextDisplay()), "不可见时喷毒四回合而非近战两回合");
			} finally {
				Buff.detach(Dungeon.hero, Poison.class);
				loaded.invisible = invisible;
				loaded.sprite.visible = visible;
				Dungeon.hero.sprite.visible = heroVisible;
			}
		});
		h.rest(2);
		h.check(h.get(() -> Dungeon.hero.ready), "喷毒动画结束后可继续行动");
	}
}
