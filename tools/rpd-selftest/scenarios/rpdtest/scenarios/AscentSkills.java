package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Headcrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.DM175;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Dog;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Drake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.GiantWorm;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Mayfly;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.ShieldMage;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.watabou.utils.Callback;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class AscentSkills implements Scenario {
	public String describe() {
		return "返程的七种特殊招式，保留去程、收服后治疗和强化豁免";
	}

	// 单独记录两段出土伤害，避免被击退后的地形和碰撞伤害影响。
	public static class Target extends Rat {
		int hits, first, last;
		{
			state = PASSIVE;
			properties.add(Property.IMMOVABLE);
			HT = HP = 500;
		}

		@Override public int drRoll() { return 0; }
		@Override public int defenseSkill(Char attacker) { return 0; }
		@Override public void damage(DamageInfo info) {
			last = info.getBaseDamage();
			if (++hits == 1) first = last;
			super.damage(info);
		}
	}

	public void run(H h) {
		Arena.start(h);
		GiantWorm worm = h.spawn(new GiantWorm(), Arena.c(8, 7));
		Dog dog = h.spawn(new Dog() {
			@Override public int attackSkill(Char target) { return Char.INFINITE_ACCURACY; }
			@Override public int damageRoll() { return 4; }
		}, Arena.c(7, 12));
		Headcrab crab = h.spawn(new Headcrab() {
			@Override public int attackSkill(Char target) { return Char.INFINITE_ACCURACY; }
			@Override public int damageRoll() { return 5; }
		}, Arena.c(4, 13));
		Target meal = h.spawn(new Target(), Arena.c(7, 13));
		h.spawn(new Target(), Arena.c(8, 12));
		h.world("去程", () -> {
			h.require(Reflect.<Boolean>call(crab, "canShootAt", new Class<?>[]{Char.class}, meal), "猎头蟹与目标之间无阻挡");
			meal.alignment = Char.Alignment.ALLY;
			int hp = meal.HP;
			dog.attack(meal);
			h.check(hp - meal.HP == 5, "一位同伴的猎犬仍为 4+1");
			hp = meal.HP;
			crab.attack(meal);
			h.check(hp - meal.HP == 5, "猎头蟹未强化的远射");
			Buff.affect(Dungeon.hero, AscensionChallenge.class);
		});

		DM175 dm = h.spawn(new DM175(), Arena.c(15, 10));
		ShieldMage mage = h.spawn(new ShieldMage(), Arena.c(13, 14));
		Target guard = h.spawn(new Target(), Arena.c(13, 15));
		Mayfly fly = h.spawn(new Mayfly(), Arena.c(12, 10));
		Drake drake = h.spawn(new Drake() {
			@Override public int damageRoll() { return 12; }
		}, Arena.c(5, 5));
		Target allied = h.spawn(new Target(), Arena.c(5, 4));
		Target hostile = h.spawn(new Target(), Arena.c(6, 5));

		h.world("返程攻击与防护", () -> {
			int hp = meal.HP;
			dog.attack(meal);
			h.check(hp - meal.HP == 55, "猎犬基础伤害 48，毗邻同伴额外 7");
			hp = meal.HP;
			crab.attack(meal);
			h.check(hp - meal.HP == 40, "猎头蟹的箭只强化一次");
			worm.HP = 1;
			worm.attackProc(meal, 4);
			h.check(worm.HP == 8, "蠕虫命中回 7");
			worm.HP = worm.HT;
			worm.attackProc(meal, 4);
			h.check(worm.shielding() == 7, "蠕虫满血给 7 盾");

			dm.fieldOfView = new boolean[Dungeon.level.length()];
			Dungeon.level.updateFieldOfView(dm, dm.fieldOfView);
			dm.state = dm.HUNTING;
			Reflect.set(dm, "target", Dungeon.hero.pos);
			Reflect.set(dm, "enemy", Dungeon.hero);
			dm.state.act(true, false);
			h.check(dm.shielding() == 150, "DM-175 发现英雄获得 150 盾");
			Reflect.call(mage, "zap", new Class<?>[]{int.class}, guard.pos);
			h.check(guard.shielding() == 29, "护卫师按施法者倍率给同伴 29 盾");

			drake.alignment = Char.Alignment.ENEMY;
			allied.alignment = Char.Alignment.ALLY;
			Reflect.call(drake, "erupt", new Class<?>[]{Callback.class, boolean.class}, (Callback) () -> {}, false);
			h.check(allied.hits == 1 && allied.last >= 25 && allied.last <= 60, "英雄侧只受一次出土冲击");
			h.check(hostile.hits == 2 && hostile.first == 30 && hostile.last >= 25 && hostile.last <= 60,
					"非友方保留两段出土伤害，各只放大一次");
			drake.alignment = Char.Alignment.ALLY;
			Reflect.call(drake, "erupt", new Class<?>[]{Callback.class, boolean.class}, (Callback) () -> {}, false);
			h.check(allied.hits == 2 && allied.last >= 10 && allied.last <= 24, "收服后不放大土石对己方的误伤");
			h.check(hostile.hits == 4 && hostile.last >= 25 && hostile.last <= 60, "收服后对敌人的冲击仍有返程强化");

			int heal = fly.HealRoll();
			h.check(heal == 13 || heal == 20 || heal == 26, "蜉蝣返程治疗 " + heal);
			Buff.affect(fly, Corruption.class);
			heal = fly.HealRoll();
			h.check(heal >= 2 && heal <= 4, "收服后不放大给英雄的治疗");
			Buff.affect(crab, AscensionChallenge.AscensionBuffBlocker.class);
			hp = meal.HP;
			crab.attack(meal);
			h.check(hp - meal.HP == 5, "排除返程强化的箭回到基础伤害");
		});
	}
}
