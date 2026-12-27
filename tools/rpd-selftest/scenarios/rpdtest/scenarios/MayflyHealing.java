package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Mayfly;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class MayflyHealing implements Scenario {
	public String describe() { return "蜉蝣治疗同伴或英雄时，飞弹不重复消耗行动"; }

	private void checkTurn(H h, Mayfly fly, String action) {
		float start = h.get(() -> fly.time);
		h.rest(1);
		// 玩家先于治疗飞弹恢复操作，等动画结束后再读行动时间。
		h.require(h.waitUntil(() -> Reflect.get(fly.sprite, "curAnim") == Reflect.get(fly.sprite, "idle"), 180),
				action + " 后回到待机");
		float delay = h.get(() -> fly.time) - start;
		h.check(delay == 1f, action + " 共耗时 " + delay);
	}

	public void run(H h) {
		Arena.start(h);
		Mayfly fly = h.spawn(new Mayfly(), Arena.c(12, 10));
		Rat rat = Arena.dummy(h, Arena.c(12, 11));
		h.world("受伤同伴和英雄均在蜉蝣射程内", () -> {
			rat.HP = 300;
			fly.state = fly.HUNTING;
			fly.aggro(Dungeon.hero);
			h.require(fly.sprite.visible, "可见施法");
		});
		checkTurn(h, fly, "远程行动并治疗同伴");
		int hp = h.get(() -> rat.HP);
		h.check(hp >= 302 && hp <= 304, "同伴恢复 " + (hp - 300) + " 点");
		h.rest(1);
		h.check(h.get(() -> rat.HP > hp), "紧接着的一回合也能治疗");

		h.world("腐化后原地等待", () -> {
			Dungeon.hero.HP = 200;
			Buff.affect(fly, Corruption.class);
			fly.state = fly.PASSIVE;
		});
		checkTurn(h, fly, "原地等待并治疗英雄");
		h.check(h.get(() -> Dungeon.hero.HP >= 202), "英雄受到治疗");
	}
}
