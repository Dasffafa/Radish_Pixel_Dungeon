package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalMimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Brute;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.GoldenKey;
import rpdtest.Reflect;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.WeaponFamily;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ZenStaff;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import rpdtest.H;
import rpdtest.Scenario;

import java.util.Arrays;

public class ZenStaffCombat implements Scenario {
	public String describe() { return "禅杖只度化活着的普通敌人，离场不发奖，淡出不阻塞回合"; }

	public static class Target extends Rat {
		boolean evade, drop, death;
		Target protect(Property property) {
			properties.add(property);
			return this;
		}
		@Override public int defenseSkill(Char attacker) { return evade ? INFINITE_EVASION : 0; }
		@Override public void rollToDropLoot() { drop = true; }
		@Override public void die(Object cause) { death = true; super.die(cause); }
	}

	public static class LinkedSkeleton extends Necromancer.NecroSkeleton {
		boolean death;
		@Override public void die(Object cause) { death = true; super.die(cause); }
	}

	private Target spawn(H h, int cell) {
		Target mob = new Target();
		mob.HP = mob.HT = 999;
		mob.state = mob.PASSIVE;
		mob.EXP = 2;
		h.spawn(mob, cell);
		return mob;
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.ROGUE);
		Hero hero = Dungeon.hero;
		ZenStaff staff = new ZenStaff();
		h.world("武器属性", () -> {
			for (Category deck : new Category[]{Category.WEP_T2, Category.WEP_T2_NEW}) {
				int i = Arrays.asList(deck.classes).indexOf(ZenStaff.class);
				h.check(i >= 0 && deck.classes.length == deck.probs.length && deck.probs[i] == 5, deck.name() + " 权重");
			}
			h.check(Catalog.MELEE_WEAPONS.items().contains(ZenStaff.class), "图鉴收录");
			h.check(staff.tier == 2 && staff.STRReq(0) == 12 && WeaponFamily.of(staff) == WeaponFamily.STAFF, "二阶打击长杖");
			h.check(staff.min(0) == 1 && staff.max(0) == 10 && staff.min(3) == 4 && staff.max(3) == 16, "初始伤害与成长");
			hero.STR = 20;
			hero.belongings.weapon = staff;
			staff.identify();
			staff.level(36);
		});
		int cell = hero.pos + 1;
		Target rat = spawn(h, cell);
		CharSprite sprite = rat.sprite;
		int xp = hero.exp, kills = Statistics.enemiesSlain;
		h.world("命中与离场", () -> {
			rat.evade = true;
			h.check(!hero.attack(rat) && rat.isActive(), "闪避不度化");
			rat.evade = false;
			h.require(hero.attack(rat, 1, 0, Char.INFINITE_ACCURACY), "命中");
			h.check(!rat.isActive() && rat.HP > 0 && rat.HP < rat.HT && !rat.death && !rat.drop, "正常伤害后离场，无死亡掉落");
			h.check(!Dungeon.level.mobs.contains(rat) && Actor.findChar(cell) == null && Actor.findById(rat.id()) == null, "清除占位和行动队列");
			h.check(hero.exp == xp && Statistics.enemiesSlain == kills && Dungeon.level.heaps.get(cell) == null, "无经验、击杀和奖励");
		});
		h.frames(8);
		h.screenshot("pacified");
		h.frames(54);
		h.check(h.get(() -> !sprite.alive), "淡出后释放精灵");
		h.saveAndReload();
		h.check(h.get(() -> Actor.findChar(cell) == null && Dungeon.level.findMob(cell) == null
				&& Dungeon.hero.exp == xp && Statistics.enemiesSlain == kills), "重载不重生、不补发奖励");
		Hero loaded = Dungeon.hero;
		for (Char.Property type : new Char.Property[]{Char.Property.BOSS, Char.Property.MINIBOSS,
				Char.Property.BOSS_MINION, Char.Property.NPC}) {
			Target boss = spawn(h, cell).protect(type);
			h.world("保护特殊目标", () -> {
				loaded.attack(boss, 1, 0, Char.INFINITE_ACCURACY);
				h.check(boss.isActive() && Dungeon.level.mobs.contains(boss)
						&& (type == Char.Property.NPC ? boss.HP == boss.HT : boss.HP < boss.HT), type + " 不度化，保留原受伤规则");
				boss.alignment = Char.Alignment.ALLY;
				boss.destroy();
				boss.sprite.killAndErase();
			});
		}
		Thief thief = h.spawn(new Thief(), cell);
		h.world("失物保护", () -> {
			thief.HT = thief.HP = 999;
			thief.item = new Food();
			loaded.attack(thief, 1, 0, Char.INFINITE_ACCURACY);
			h.check(thief.isActive() && thief.item instanceof Food, "有失物的盗贼不消失");
			thief.item = null;
			thief.sprite.visible = false;
			loaded.attack(thief, 1, 0, Char.INFINITE_ACCURACY);
			h.check(!thief.isActive(), "空手盗贼可以度化");
		});
		h.frames(54);
		h.check(h.get(() -> !thief.sprite.alive), "不可见时也回收");
		Statue statue = h.spawn(new Statue(), cell);
		h.world("石像的日记标记", () -> {
			statue.HT = statue.HP = 999;
			statue.alignment = Char.Alignment.ENEMY;
			Notes.add(Notes.Landmark.STATUE);
			loaded.attack(statue, 1, 0, Char.INFINITE_ACCURACY);
			h.check(!statue.isActive() && !Notes.contains(Notes.Landmark.STATUE), "离场的石像不再显示在日记中");
		});
		Target lethal = spawn(h, cell);
		h.world("普通击杀", () -> {
			lethal.HP = 1;
			loaded.attack(lethal, 1, 0, Char.INFINITE_ACCURACY);
			h.check(!lethal.isAlive() && lethal.death && lethal.drop, "致命命中仍走死亡掉落");
			h.check(loaded.exp == xp + lethal.EXP && Statistics.enemiesSlain == kills + 1, "经验和击杀仅一次");
		});
		Target combo = spawn(h, cell);
		h.world("连击中途离场", () -> {
			loaded.attack(combo, 1, 0, Char.INFINITE_ACCURACY);
			h.require(!combo.isActive(), "首击度化");
			int hp = combo.HP;
			h.check(!loaded.attack(combo, 1, 9999, Char.INFINITE_ACCURACY), "第二击不能追打离场目标");
			combo.damage(DamageInfo.trueDamage(9999, loaded));
			h.check(combo.HP == hp && !combo.death && !combo.drop && loaded.exp == xp + lethal.EXP
					&& Statistics.enemiesSlain == kills + 1, "后续伤害不能再次结算离场目标");
		});
		h.rest(1);
		h.check(Dungeon.hero.ready, "仍可行动");
		Necromancer mage = h.spawn(new Necromancer(), cell + 2);
		LinkedSkeleton skeleton = h.spawn(new LinkedSkeleton(), cell);
		h.world("召唤物离场", () -> {
			skeleton.HP = skeleton.HT = 999;
			Reflect.set(mage, "mySkeleton", skeleton);
			loaded.attack(skeleton, 1, 0, Char.INFINITE_ACCURACY);
			h.require(!skeleton.isActive(), "骷髅已度化");
			mage.die(loaded);
			h.check(!skeleton.death, "死灵法师随后死亡不会引爆已度化的骷髅");
		});
		Brute brute = h.spawn(new Brute(), cell);
		h.world("濒死阶段", () -> {
			brute.HP = 1;
			brute.HT = 1000;
			loaded.attack(brute, 1, 0, Char.INFINITE_ACCURACY);
			h.check(brute.HP <= 0 && brute.isActive(), "豺狼暴徒零血狂暴期间不会被度化");
			brute.alignment = Char.Alignment.ALLY;
			brute.destroy();
			brute.sprite.killAndErase();
		});
		CrystalMimic crystal = (CrystalMimic) Mimic.spawnAt(cell, CrystalMimic.class, new Food());
		crystal.items.add(new Food());
		Mimic locked = Mimic.spawnAt(cell - 2, new GoldenKey(Dungeon.depth));
		for (Mimic mimic : new Mimic[]{crystal, locked}) {
			mimic.alignment = Char.Alignment.ENEMY;
			mimic.state = mimic.HUNTING;
			mimic.HT = mimic.HP = 999;
			h.spawn(mimic, mimic.pos);
		}
		h.saveAndReload();
		h.world("宝箱怪的钥匙和失物", () -> {
			for (int pos : new int[]{cell, cell - 2}) {
				Mimic mimic = (Mimic) Dungeon.level.findMob(pos);
				h.require(mimic != null && mimic.alignment == Char.Alignment.ENEMY, "读档保留敌对宝箱怪");
				int count = mimic.items.size();
				Dungeon.hero.attack(mimic, 1, 0, Char.INFINITE_ACCURACY);
				h.check(mimic.isActive() && mimic.HP < mimic.HT && mimic.items.size() == count,
						mimic.getClass().getSimpleName() + " 读档不吞钥匙或失物");
			}
		});
	}
}
