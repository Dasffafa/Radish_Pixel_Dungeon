package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FireImbue;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RipperDemon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Scorpio;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.events.AttackHitEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Swamp;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Spear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class FlowerAura implements Scenario {
	@Override public String describe() { return "火晶花全层增幅同阵营恶魔的近战、独立概率、燃烧来源与射击判定"; }

	private static float left(Char ch) {
		Burning fire = ch.buff(Burning.class);
		return fire == null ? 0f : Reflect.<Float>get(fire, "left");
	}

	// 固定种子逐次比对，避免靠一小批命中的频率猜测概率。
	private void rolls(H h, Mob attacker, int count) {
		Hero hero = Dungeon.hero;
		int mask = 0;
		for (int i = 0; i < 20; i++) {
			long seed = 7997L * i + 31;
			Random.pushGenerator(seed);
			boolean expected = false;
			try {
				for (int f = 0; f < count; f++) {
					if (Random.Int(2) == 0) {
						expected = true;
						mask |= 1 << f;
						break;
					}
				}
				if (!expected) mask |= 4;
			} finally {
				Random.popGenerator();
			}
			Buff.detach(hero, Burning.class);
			DamageInfo info = DamageInfo.physical(1, attacker, null);
			AttackBundle old = AttackBundle.begin(new AttackBundle(attacker, hero, info, null, null, null, null));
			Random.pushGenerator(seed);
			try {
				FireCrystalFlower.igniteMelee(new AttackHitEvent(attacker, hero, 1, info, null, null, null));
			} finally {
				AttackBundle.end(old);
				Random.popGenerator();
			}
			h.check(left(hero) == (expected ? 4f : 0f), count + " 朵花第 " + i + " 次命中");
		}
		h.check(mask == (count == 2 ? 7 : count == 1 ? 5 : 4), "覆盖首朵、第二朵或均未生效 " + mask);
		Buff.detach(hero, Burning.class);
	}

	private boolean hitUntilFire(Mob mob, Char victim) {
		Random.pushGenerator(24850);
		try {
			for (int i = 0; i < 18; i++) {
				mob.attack(victim, 0f, 0f, Char.INFINITE_ACCURACY);
				if (left(victim) > 0) return true;
			}
			return false;
		} finally {
			Random.popGenerator();
		}
	}

	@Override public void run(H h) {
		Arena.start(h);
		RipperDemon demon = h.spawn(new RipperDemon(), Arena.c(11, 10));
		h.world("无花", () -> {
			demon.state = demon.PASSIVE;
			rolls(h, demon, 0);
		});
		FireCrystalFlower far = h.spawn(new FireCrystalFlower(), Arena.c(1, 1));
		Mob victim = Arena.dummy(h, Arena.c(12, 10));
		h.world("单花与阵营", () -> {
			far.state = far.PASSIVE;
			rolls(h, demon, 1);
			far.alignment = Char.Alignment.ALLY;
			h.check(!hitUntilFire(demon, Dungeon.hero), "友方花不帮助敌怪");
			demon.alignment = Char.Alignment.ALLY;
			h.check(hitUntilFire(demon, victim) && left(victim) == 4f, "友方花让友方恶魔近战点燃敌人");
			h.check(!hitUntilFire(demon, Dungeon.hero), "友方恶魔不借光环点燃英雄");
			Buff.detach(victim, Burning.class);
			far.alignment = Char.Alignment.ENEMY;
			h.check(!hitUntilFire(demon, victim), "敌方花不帮助友方恶魔");
			demon.alignment = Char.Alignment.ENEMY;
			victim.banish();
			Reflect.set(far, "banished", true);
			h.check(!hitUntilFire(demon, Dungeon.hero), "放逐期间失效");
			Reflect.set(far, "banished", false);
			h.require(hitUntilFire(demon, Dungeon.hero), "八格外的花通过真实命中事件生效");
			h.check(left(Dungeon.hero) == 4f, "四回合燃烧");
		});
		h.saveAndReload();
		FireCrystalFlower near = h.spawn(new FireCrystalFlower(), Arena.c(7, 10));
		h.world("双花与抗性", () -> {
			Hero hero = Dungeon.hero;
			near.state = near.PASSIVE;
			Mob source = (Mob) Actor.findChar(demon.pos);
			Char distant = Actor.findChar(far.pos);
			h.require(left(hero) == 4f && hero.buff(Burning.class).getCauseChain().contains(distant), "读档保留燃烧来源和时长");
			rolls(h, source, 2);
			Level.set(hero.pos, Terrain.WATER);
			h.check(!hitUntilFire(source, hero), "水中免于点燃");
			hero.flying = true;
			h.check(hitUntilFire(source, hero), "飞行不受水保护");
			hero.flying = false;
			Buff.detach(hero, Burning.class);
			Level.set(hero.pos, Terrain.EMPTY);
			Buff.affect(hero, FireImbue.class).set(8f);
			h.check(!hitUntilFire(source, hero), "免疫仍生效");
			Buff.detach(hero, FireImbue.class);
			ClothArmor armor = new ClothArmor();
			armor.inscribe(new Swamp());
			hero.belongings.armor = armor;
			h.check(hitUntilFire(source, hero) && left(hero) == 2f, "沼泽将四回合减为二回合");
			Burning burn = Buff.affect(hero, Burning.class);
			burn.reigniteFrom(hero, source);
			burn.reigniteAtLeast(hero, 4f, near);
			h.check(left(hero) == 4f && burn.getCauseChain().contains(source), "比较减免后的时间并保留来源");
			hero.belongings.armor = null;
			burn.reigniteFrom(hero, source);
			burn.reigniteAtLeast(hero, 4f, near);
			h.check(left(hero) == 8f && burn.getCauseChain().contains(source), "八回合燃烧不被缩短");
			burn.reignite(hero, 1f);
			burn.reigniteAtLeast(hero, 4f, near);
			h.check(left(hero) == 4f && burn.getCauseChain().contains(near), "短燃烧补足并更新来源");
			Buff.detach(hero, Burning.class);
			Scorpio scorpion = new Scorpio();
			scorpion.pos = Arena.c(14, 10);
			h.check(new AttackBundle(scorpion, hero, null, null, null, null, null).rangedMobAttack, "蝎子射击");
			h.check(new AttackBundle(source, hero, null, new Dart(), null, null, null).rangedMobAttack, "贴身投掷");
			DwarfMech mech = new DwarfMech();
			mech.pos = source.pos;
			Reflect.set(mech, "firing", true);
			h.check(new AttackBundle(mech, hero, null, null, null, null, null).rangedMobAttack, "机枪贴身扫射仍属射击");
			Tengu tengu = new Tengu();
			tengu.pos = source.pos;
			AttackBundle melee = new AttackBundle(tengu, hero, null, null, null, null, null);
			tengu.pos = scorpion.pos;
			h.check(!melee.rangedMobAttack && tengu.usesRangedAttack(hero), "天狗出手后位移不改变攻击种类");
		});
		GnollGuard guard = h.spawn(new GnollGuard(), Arena.c(10, 12));
		Scorpio shooter = h.spawn(new Scorpio(), Arena.c(15, 10));
		h.world("隔格近战和射击", () -> {
			h.check(!hitUntilFire(shooter, Dungeon.hero), "蝎子远程攻击不点燃");
			h.check(!hitUntilFire(guard, Dungeon.hero), "非恶魔的守卫不受增幅");
			h.check(!hitUntilFire(near, Dungeon.hero), "火晶花自身不受增幅");
			Mob saved = (Mob) Actor.findChar(demon.pos);
			saved.mobEquipment.weapon = new Spear();
			saved.pos = Arena.c(12, 10);
			h.check(hitUntilFire(saved, Dungeon.hero), "恶魔长矛隔格近战点燃");
			Buff.detach(Dungeon.hero, Burning.class);
		});
		h.examine(near.pos);
		h.screenshot("flower-info");
		h.closeWindows();
	}
}
