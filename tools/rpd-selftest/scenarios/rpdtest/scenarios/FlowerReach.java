package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.RoyalGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Scorpio;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Reversal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Glaive;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class FlowerReach implements Scenario {
	@Override public String describe() {
		return "火晶花对英雄和国王卫兵的隔格近战、逆转补伤及真正投射物分别反击";
	}

	private Glaive weapon() {
		Glaive glaive = new Glaive();
		glaive.level(5);
		return glaive;
	}

	private void check(H h, FireCrystalFlower flower, Char attacker, boolean miss, String name) {
		int hp = attacker.HP, before = flower.HP;
		flower.defenseSkill = miss ? Char.INFINITE_EVASION : 0;
		boolean hit = attacker.attack(flower, 1f, 0f, Char.INFINITE_ACCURACY);
		h.require(hit != miss && flower.HP < before, name + " 确实造成" + (miss ? "未命中补伤" : "命中伤害"));
		int loss = hp - attacker.HP;
		h.check(attacker.buff(Burning.class) != null && loss >= 4 && loss <= 8,
				name + " 被点燃，立即受到 " + loss + " 点伤害");
		Buff.detach(attacker, Burning.class);
	}

	@Override public void run(H h) {
		FlowerRange.withAccurateShots(() -> exercise(h));
	}

	private void exercise(H h) {
		Arena.start(h);
		FireCrystalFlower flower = h.spawn(new FireCrystalFlower(), Arena.c(12, 10));
		RoyalGuard guard = h.spawn(new RoyalGuard(), Arena.c(12, 8));
		Scorpio scorpio = h.spawn(new Scorpio(), Arena.c(16, 10));
		h.world("同种武器、相同距离，命中和逆转补伤均按近战反击", () -> {
			Hero hero = Dungeon.hero;
			hero.STR = 24;
			flower.HT = flower.HP = 1000;
			flower.state = flower.PASSIVE;
			guard.alignment = scorpio.alignment = Char.Alignment.ALLY;
			guard.state = guard.PASSIVE;
			scorpio.state = scorpio.PASSIVE;
			Glaive playerWeapon = weapon(), guardWeapon = weapon();
			hero.belongings.setWeapon(playerWeapon);
			guard.mobEquipment.weapon = guardWeapon;
			h.require(hero.canAttack(flower) && (boolean) Reflect.call(guard, "canAttack",
					new Class[]{Char.class}, flower), "双方均能实际够到两格外的花");
			check(h, flower, hero, false, "英雄关刀");
			check(h, flower, guard, false, "卫兵关刀");

			// 未察觉英雄时闪避会归零，需要先排除伏击，再强制本次未命中。
			Reflect.set(flower, "enemySeen", true);
			if (flower.fieldOfView != null) flower.fieldOfView[hero.pos] = true;
			playerWeapon.enchant(new Reversal());
			guardWeapon.enchant(new Reversal());
			check(h, flower, hero, true, "英雄逆转关刀");
			check(h, flower, guard, true, "卫兵逆转关刀");
			check(h, flower, scorpio, false, "巨型蝎子远射");
		});
		h.placeHero(Arena.c(11, 10));
		h.world("贴身投掷不再引发反击", () -> {
			Hero hero = Dungeon.hero;
			int before = hero.HP;
			h.require(hero.shoot(flower, new Dart()), "贴身飞镖命中");
			int loss = before - hero.HP;
			h.check(hero.buff(Burning.class) == null && loss == 0,
					"贴身飞镖不点燃，实际反击伤害 " + loss);
		});
	}
}
