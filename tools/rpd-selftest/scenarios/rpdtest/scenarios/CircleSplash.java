package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CircleSword;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GuardianTrap;
import rpdtest.H;
import rpdtest.Scenario;

public class CircleSplash implements Scenario {
	public String describe() { return "守卫和英雄的轮刃溅射分别按持有者阵营结算"; }

	public void run(H h) {
		Arena.start(h);
		GuardianTrap.Guardian guard = h.spawn(new GuardianTrap.Guardian(), Arena.c(11, 10));
		Rat enemy = Arena.dummy(h, Arena.c(10, 11));
		Rat ally = Arena.dummy(h, Arena.c(11, 11));
		Rat neutral = Arena.dummy(h, Arena.c(11, 9));
		h.world("双方轮刃与重炮对照", () -> {
			ally.alignment = Char.Alignment.ALLY;
			neutral.alignment = Char.Alignment.NEUTRAL;
			guard.HT = guard.HP = 500;
			CircleSword blade = new CircleSword();
			guard.mobEquipment.weapon = blade;
			blade.proc(guard, Dungeon.hero, 120);
			h.check(guard.HP == 500 && enemy.HP == 500 && neutral.HP == 500, "守卫不溅射自身、友军或中立者");
			h.check(Dungeon.hero.HP == 300 && ally.HP < 500, "直接目标不重复受伤，英雄友军受到溅射");
			blade.proc(guard, ally, 120);
			int hp = Dungeon.hero.HP, pet = ally.HP;
			h.check(hp < 300 && guard.HP == 500 && enemy.HP == 500, "守卫攻击友军可溅射英雄");
			CircleSword player = new CircleSword();
			Dungeon.hero.belongings.weapon = player;
			player.proc(Dungeon.hero, guard, 120);
			h.check(enemy.HP < 500 && guard.HP == 500 && Dungeon.hero.HP == hp && ally.HP == pet
					&& neutral.HP == 500, "英雄轮刃只伤及其他敌人");
			int before = enemy.HP;
			new Bomb().explodeMobs(guard.pos, 30);
			h.check(Dungeon.hero.HP == hp && enemy.HP < before && ally.HP < pet, "重炮沿用原有范围规则");
		});
	}
}
