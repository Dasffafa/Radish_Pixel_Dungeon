package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModState;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModType;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Combos;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Projecting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.NamelessSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scythe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Spear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Yamato;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class EngineerHandle implements Scenario {

	public String describe() { return "长柄改良只在确实依赖延长的一格且命中时磨损"; }

	public static class Dummy extends Rat {
		boolean dodge;
		int shift;

		@Override public int defenseSkill(Char enemy) { return dodge ? INFINITE_EVASION : 0; }
		@Override public int drRoll() { return 0; }
		@Override public int defenseProc(Char enemy, int damage) {
			pos += shift;
			sprite.place(pos);
			return super.defenseProc(enemy, damage);
		}
	}

	private int cost(Hero hero, Dummy target, Weapon weapon, int delta) {
		target.pos = hero.pos + delta;
		target.sprite.place(target.pos);
		hero.belongings.weapon = weapon;
		ModState.Entry handle = ModState.ensure(weapon).add(ModType.LONG_HANDLE, 15, 3, false);
		hero.attack(target, 0f, 10f, Float.POSITIVE_INFINITY);
		return 15 - handle.left;
	}

	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		Dummy target = h.spawn(new Dummy(), h.heroPos() + 1);
		Dummy combo = h.spawn(new Dummy(), h.heroPos() - 2);
		h.world("比较出手前的武器实际可达范围", () -> {
			Hero hero = Dungeon.hero;
			hero.STR = 30;
			hero.belongings.weapon.onLoss(hero);
			target.HT = target.HP = 10000;
			h.check(cost(hero, target, new Shortsword(), 1) == 0, "贴身不磨损");
			h.check(cost(hero, target, new Shortsword(), 2) == 1, "短剑隔一格命中扣一次");
			h.check(cost(hero, target, new Shortsword(), 3) == 0, "强制触发的超范围攻击不依赖长柄");
			target.dodge = true;
			int hp = target.HP;
			h.check(cost(hero, target, new Shortsword(), 2) == 0 && target.HP == hp, "远处未命中不磨损");
			target.dodge = false;
			h.check(cost(hero, target, new Spear(), 2) == 0, "长矛本身可达");
			h.check(cost(hero, target, new Spear(), 3) == 1, "长矛第三格依赖长柄");
			Weapon projecting = new Shortsword();
			projecting.enchant(new Projecting());
			h.check(cost(hero, target, projecting, 2) == 0, "索敌附魔已经够用");
			h.check(cost(hero, target, new NamelessSword(), 2) == 0, "无名的首次远击不靠长柄");
			target.shift = 1;
			h.check(cost(hero, target, new Shortsword(), 1) == 0, "先贴身命中再击退不算远击");
			target.shift = -1;
			h.check(cost(hero, target, new Shortsword(), 2) == 1, "先远击再贴身仍要磨损");
			target.shift = 0;
			int wall = hero.pos + Arena.W + 1;
			Level.set(wall, Terrain.WALL);
			h.check(cost(hero, target, new Spear(), 2 * Arena.W + 2) == 1, "斜向隔墙绕行第三格需要长柄");
			Level.set(wall, Terrain.EMPTY);
			hero.subClass = HeroSubClasses.ARTIFICER;
			hero.talents.get(2).put(Talent.CIRCUIT_CHAIN, 1);
			h.check(cost(hero, target, new Shortsword(), 2) == 0, "职业提供的额外距离已足够");
			h.check(cost(hero, target, new Shortsword(), 3) == 1, "职业和改装叠加后的最远一格");
			Weapon flurry = new Shortsword();
			flurry.level(20);
			flurry.enchant(new Combos());
			combo.HP = 1;
			h.check(cost(hero, combo, flurry, -3) == 1 && !combo.isAlive(), "连击附魔先杀死敌人也扣一次");
			target.HP = 1;
			h.check(cost(hero, target, new Shortsword(), 3) == 1 && !target.isAlive(), "远击击杀也扣一次");
		});
		Dummy left = h.spawn(new Dummy(), h.heroPos() - 2);
		Dummy right = h.spawn(new Dummy(), h.heroPos() + 2);
		h.world("独立射程和范围攻击", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.NONE;
			hero.talents.get(2).remove(Talent.CIRCUIT_CHAIN);
			for (Dummy d : new Dummy[]{left, right}) {
				d.HT = d.HP = 10000;
				d.state = d.PASSIVE;
			}
			Yamato katana = new Yamato();
			hero.belongings.weapon = katana;
			ModState.Entry handle = ModState.ensure(katana).add(ModType.LONG_HANDLE, 15, 3, false);
			hero.belongings.abilityWeapon = katana;
			Reflect.call(katana, "attackTwice", new Class<?>[]{Hero.class, Char.class}, hero, left);
			hero.belongings.abilityWeapon = null;
			h.check(left.HP < left.HT && handle.left == 15, "疾走居合使用技能范围，两次命中不磨损");
			int hp = left.HP;
			hero.attack(left, 0f, 10f, Float.POSITIVE_INFINITY);
			h.check(left.HP < hp && handle.left == 14, "同一位置的阎魔刀普通攻击使用长柄");
			Scythe scythe = new Scythe();
			hero.belongings.weapon = scythe;
			handle = ModState.ensure(scythe).add(ModType.LONG_HANDLE, 15, 3, false);
			int edge = hero.pos - 3;
			Level.set(edge, Terrain.HIGH_GRASS);
			Level.set(hero.pos + 1, Terrain.HIGH_GRASS);
			hp = left.HP;
			scythe.execute(hero, Scythe.AC_REAP);
			h.check(left.HP < hp && right.HP < right.HT, "收割同时命中两侧");
			h.check(handle.left == 13, "长柄的外圈命中两次");
			h.check(Dungeon.level.map[edge] == Terrain.HIGH_GRASS && Dungeon.level.map[hero.pos + 1] == Terrain.GRASS,
					"收割以英雄为中心，不会随先命中的敌人偏移");
		});
	}
}
