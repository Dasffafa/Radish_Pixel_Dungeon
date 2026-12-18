package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolyDecree;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.RoyalGuard;
import rpdtest.Reflect;
import rpdtest.H;
import rpdtest.Scenario;

public class HolyDecreeRange implements Scenario {
	public String describe() { return "圣宣保留八格，出手间隔随距离分档"; }

	public void run(H h) {
		Arena.start(h);
		Hero hero = h.get(() -> Dungeon.hero);
		HolyDecree weapon = new HolyDecree();
		Rat rat = Arena.dummy(h, Arena.c(18, 10));
		h.world("装备圣宣", () -> {
			hero.STR = 20;
			hero.belongings.weapon = weapon;
			weapon.identify();
			weapon.activate(hero);
			hero.viewDistance = 10;
			Dungeon.observe();
		});
		for (int distance : new int[]{8,7,6,5,4,3,2,1}) {
			int cell = Arena.c(10 + distance, 10);
			h.world("将目标放在 " + distance + " 格", () -> {
				rat.pos = cell;
				rat.sprite.place(cell);
				rat.state = rat.PASSIVE;
				Dungeon.observe();
			});
			h.require(h.get(() -> hero.canAttack(rat) && hero.fieldOfView[cell]), "目标在可见及可攻击范围");
			float start = h.get(() -> hero.time);
			h.attack(cell);
			float taken = h.get(() -> hero.time) - start;
			float expected = distance <= 1 ? 0.25f : distance <= 4 ? 0.5f : 1f;
			h.check(Math.abs(taken - expected) < 0.001f && h.heroPos() == Arena.c(10, 10),
					distance + " 格原地出手耗时 " + taken + " 回合");
		}
		RoyalGuard guard = h.spawn(new RoyalGuard(), Arena.c(2, 10));
		h.world("国王卫兵按自身到目标的距离出手", () -> {
			guard.state = guard.PASSIVE;
			guard.mobEquipment.weapon = new HolyDecree();
			Reflect.set(guard, "enemy", hero);
			for (int distance = 1; distance <= 8; distance++) {
				guard.pos = Arena.c(10 - distance, 10);
				float expected = distance == 1 ? 0.25f : distance <= 4 ? 0.5f : 1f;
				h.check(Math.abs(guard.attackDelay() - expected) < 0.001f, "卫兵攻击间隔 " + distance + " 格");
			}
			float before = guard.time;
			guard.onAttackComplete();
			h.check(Math.abs(guard.time - before - 1f) < 0.001f, "八格真实攻击回调消耗一回合");
			Reflect.set(guard, "enemy", rat);
			guard.pos = Arena.c(12, 10);
			h.check(guard.attackDelay() == 0.25f, "换目标后使用新目标距离");
			guard.pos = Arena.c(2, 10);
			Reflect.set(guard, "enemy", null);
			h.check(guard.attackDelay() == 0.25f, "无目标时可读取基础间隔");
		});
		h.world("检查九格边界", () -> {
			rat.pos = Arena.c(19, 10);
			rat.sprite.place(rat.pos);
			h.check(!hero.canAttack(rat), "未扩展至九格");
			h.check(Math.abs(weapon.delayFactor(hero) - 0.25f) < 0.001f, "未锁定目标时基础攻速不变");
		});
	}
}
