package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.MD100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Phoenix;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Spear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class RegionalFire implements Scenario {
	@Override public String describe() {
		return "凤凰重复点燃、火晶花反击隔格的直接攻击、巡逻机每回合旋转与读档续射";
	}

	private static int direction(MD100 machine) {
		return Reflect.get(machine.buff(MD100.Sweep.class), "direction");
	}

	private static boolean damaged(Rat rat) {
		return rat.HP >= 482 && rat.HP <= 491;
	}

	@Override public void run(H h) {
		FlowerRange.withAccurateShots(() -> exercise(h));
	}

	private void exercise(H h) {
		Arena.start(h);
		Phoenix phoenix = h.spawn(new Phoenix(), Arena.c(13, 11));
		Rat bait = Arena.dummy(h, Arena.c(13, 12));
		FireCrystalFlower flower = h.spawn(new FireCrystalFlower(), Arena.c(12, 10));
		h.world("两次命中已有燃烧的目标", () -> {
			phoenix.state = phoenix.PASSIVE;
			flower.state = flower.PASSIVE;
			h.check(phoenix.attack(bait, 0f, 0f, Char.INFINITE_ACCURACY), "强制命中");
			Burning fire = bait.buff(Burning.class);
			h.require(fire != null && bait.buff(Phoenix.Scorch.class) == null, "第一次命中只点燃");
			h.check(bait.HP == 500, "第一次点燃无额外跳伤");
			for (int i = 0; i < 2; i++) {
				int hp = bait.HP;
				phoenix.attack(bait, 0f, 0f, Char.INFINITE_ACCURACY);
				int loss = hp - bait.HP;
				h.check(loss >= 2 && loss <= 6 && loss % 2 == 0, "二次灼烧只跳一次双倍伤害 " + loss);
				Phoenix.Scorch brand = bait.buff(Phoenix.Scorch.class);
				h.check(brand != null && brand.cooldown() == 12f, "重复命中只刷新十二回合");
				h.check(Reflect.<Float>get(fire, "left") == 8f, "额外一跳不扣燃烧剩余时间");
			}
			Random.pushGenerator(1234);
			int doubled = fire.remainingDamage();
			Random.popGenerator();
			Buff.detach(bait, Phoenix.Scorch.class);
			Random.pushGenerator(1234);
			int normal = fire.remainingDamage();
			Random.popGenerator();
			h.check(doubled == 2 * normal, "一次清算剩余燃烧也只乘二");
			phoenix.attack(bait, 0f, 0f, Char.INFINITE_ACCURACY);
			phoenix.attack(flower, 0f, 0f, Char.INFINITE_ACCURACY);
			h.check(flower.buff(Burning.class) == null && phoenix.buff(Burning.class) == null, "尊重火系免疫");
		});
		h.saveAndReload();
		h.world("读档续烧，火晶花反击", () -> {
			Char victim = Actor.findChar(bait.pos);
			h.check(victim.buff(Phoenix.Scorch.class).cooldown() == 12f, "重载灼印");
			int old = victim.HP;
			victim.buff(Burning.class).act();
			h.check(old - victim.HP >= 2 && old - victim.HP <= 6 && (old - victim.HP) % 2 == 0, "正常轮次也翻倍");
			FireCrystalFlower bloom = (FireCrystalFlower) Actor.findChar(flower.pos);
			h.check(!Reflect.<Boolean>call(bloom, "getCloser", new Class<?>[]{int.class}, Dungeon.hero.pos)
					&& !Reflect.<Boolean>call(bloom, "getFurther", new Class<?>[]{int.class}, Dungeon.hero.pos)
					&& bloom.speed() == 0, "花不追击也不逃跑");
			int hp = Dungeon.hero.HP;
			Dungeon.hero.belongings.weapon = new Spear();
			Dungeon.hero.attack(bloom, 1f, 0f, Char.INFINITE_ACCURACY);
			h.check(Dungeon.hero.buff(Burning.class) != null && hp - Dungeon.hero.HP >= 4
					&& hp - Dungeon.hero.HP <= 8, "长柄隔格攻击引发完整反击");
			hp = Dungeon.hero.HP;
			Buff.detach(Dungeon.hero, Burning.class);
			bloom.damage(DamageInfo.burningStatus(1, new Burning()));
			h.check(Dungeon.hero.buff(Burning.class) == null && Dungeon.hero.HP == hp, "持续伤害不再反射");
			bloom.damage(DamageInfo.physical(3, Dungeon.hero, new Dart()));
			int loss = hp - Dungeon.hero.HP;
			h.check(Dungeon.hero.buff(Burning.class) != null && loss >= 4 && loss <= 8, "飞镖反弹一枚火球 " + loss);
			Buff.detach(Dungeon.hero, Burning.class);
			hp = Dungeon.hero.HP;
			WandOfMagicMissile wand = new WandOfMagicMissile();
			bloom.damage(new DamageInfo(1, DamageType.MAGICAL, Dungeon.hero, wand, wand));
			loss = hp - Dungeon.hero.HP;
			h.check(Dungeon.hero.buff(Burning.class) != null && loss >= 4 && loss <= 8, "魔杖直击也反弹 " + loss);
			Buff.detach(Dungeon.hero, Burning.class);
		});

		MD100 turret = h.spawn(new MD100(), Arena.c(6, 10));
		Rat one = Arena.dummy(h, Arena.c(6, 9));
		Rat three = Arena.dummy(h, Arena.c(6, 7));
		Rat four = Arena.dummy(h, Arena.c(6, 6));
		Rat wall = Arena.dummy(h, Arena.c(8, 8));
		h.world("从正北开始，光束贯穿友军，射程三格", () -> {
			turret.state = turret.PASSIVE;
			Level.set(Arena.c(7, 9), Terrain.WALL);
			MD100.Sweep sweep = turret.buff(MD100.Sweep.class);
			h.require(sweep != null && direction(turret) == 1, "初始正北");
			sweep.act();
			h.check(damaged(one) && damaged(three) && four.HP == 500, "第一、三格受伤，第四格安全");
		});
		h.saveAndReload();
		h.world("旋转方向跨档保存，东向射线遇墙停止", () -> {
			MD100 machine = (MD100) Actor.findChar(turret.pos);
			h.check(direction(machine) == 2 && machine.buffs(MD100.Sweep.class).size() == 1, "继承方向，不重挂时钟");
			MD100.Sweep sweep = machine.buff(MD100.Sweep.class);
			sweep.act();
			h.check(direction(machine) == 3 && Actor.findChar(wall.pos).HP == 500, "东北射线遇墙被挡");
			for (int i = 0; i < 6; i++) sweep.act();
			h.check(direction(machine) == 1, "八次回到正北");
		});
		MD100 patrol = h.spawn(new MD100(), Arena.c(17, 16));
		h.world("真实时钟", () -> patrol.state = patrol.SLEEPING);
		h.rest(4);
		int dir = h.get(() -> direction(patrol));
		h.check(dir == 4, "休眠每轮也会旋转，四回合后方向 " + dir);
		h.rest(1);
		h.check(h.get(() -> direction(patrol)) == dir + 1, "再等一轮只转一次");
	}
}
