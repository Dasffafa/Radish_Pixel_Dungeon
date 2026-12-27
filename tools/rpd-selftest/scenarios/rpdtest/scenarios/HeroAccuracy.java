package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Daze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hex;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Chibayari;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfAccuracy;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Temporal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkShadowSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Flail;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.JutteChampionWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.KillBoatSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.LongStick;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RottenLance;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingSpear;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class HeroAccuracy implements Scenario {
	public String describe() { return "近战命中面板与实际掷骰上限，武技、超力、诅咒和临时武器不产生额外消耗"; }

	@Override
	public void run(H h) {
		Arena.start(h);
		Hero hero = Dungeon.hero;
		Rat near = Arena.dummy(h, Arena.c(11, 10));
		Rat far = Arena.dummy(h, Arena.c(17, 10));
		h.world("常态命中上限", () -> {
			hero.belongings.setWeapon(null);
			hero.belongings.armor = null;
			Reflect.set(hero, "attackSkill", 20);
			Reflect.set(hero, "defenseSkill", 17);
			h.check(hero.currentAccuracy() == 20, "空手");
			Buff.prolong(hero, Bless.class, 5f);
			Buff.prolong(hero, Daze.class, 5f);
			Buff.prolong(hero, Hex.class, 5f);
			h.check(Math.abs(hero.currentAccuracy() - 7.5f) < 0.001f, "祝福乘算，恍惚与幻惑相加");
			Buff.detach(hero, Bless.class);
			Buff.detach(hero, Daze.class);
			Buff.detach(hero, Hex.class);

			Greatsword heavy = new Greatsword();
			heavy.level(1);
			heavy.levelKnown = false;
			hero.belongings.setWeapon(heavy);
			hero.STR = heavy.STRReq() - 1;
			h.check(hero.currentAccuracy() == 13 && hero.currentAccuracy() == hero.attackSkill(near)
					&& !heavy.levelKnown, "未鉴定武器按实际超力惩罚取整，不鉴定武器");
			hero.STR = 30;
			RingOfAccuracy ring = new RingOfAccuracy();
			hero.belongings.ring = ring;
			ring.activate(hero);
			int normal = hero.attackSkill(near);
			h.check(normal > 20 && hero.currentAccuracy() == normal, "精准之戒");
			hero.buff(RingOfAccuracy.Accuracy.class).detach();
			hero.belongings.ring = null;

			Chibayari spear = new Chibayari();
			hero.belongings.setWeapon(spear);
			int adjacent = hero.attackSkill(near);
			h.require(hero.attackSkill(far) < adjacent, "千叶枪远处有命中惩罚");
			int distance = Reflect.get(spear, "distance");
			h.check(hero.currentAccuracy() == adjacent && Reflect.<Integer>get(spear, "distance") == distance,
					"千叶枪按近战显示，不改写下一次掷伤的实际距离");
		});

		h.world("查询不消耗武技", () -> {
			Greatsword sword = new Greatsword();
			hero.belongings.setWeapon(sword);
			hero.talents.get(1).put(Talent.PRECISE_ASSAULT, 1);
			Buff.affect(hero, Talent.PreciseAssaultTracker.class, 3f);
			hero.belongings.thrownWeapon = new ThrowingSpear();
			h.check(hero.attackSkill(near) != hero.currentAccuracy() && hero.currentAccuracy() == 40,
					"投掷期间只显示主手普通近战");
			hero.belongings.thrownWeapon = null;
			hero.belongings.abilityWeapon = sword;
			h.check(hero.attackSkill(near) == 20 && hero.currentAccuracy() == 40, "武技不覆盖面板");
			hero.belongings.abilityWeapon = null;
			hero.belongings.attackingWithCard = true;
			h.check(hero.attackSkill(near) == 20 && hero.currentAccuracy() == 40, "投牌不覆盖面板");
			hero.belongings.attackingWithCard = false;
			h.check(hero.buff(Talent.PreciseAssaultTracker.class) != null && hero.attackSkill(near) == 40
					&& hero.currentAccuracy() == 20, "精准打击只在真正出手时消耗一次");

			Flail flail = new Flail();
			hero.belongings.setWeapon(flail);
			Flail.SpinAbilityTracker spin = Buff.affect(hero, Flail.SpinAbilityTracker.class, 3f);
			spin.spins = 2;
			h.check(hero.currentAccuracy() >= Char.INFINITE_ACCURACY && hero.buff(Flail.SpinAbilityTracker.class) == spin
					&& spin.spins == 2 && Reflect.<Integer>get(flail, "spinBoost") == 0, "链枷显示必中，旋转未消耗");
			hero.attackSkill(near);
			int bonus = Reflect.get(flail, "spinBoost");
			h.check(bonus > 0 && hero.currentAccuracy() == 16 && Reflect.<Integer>get(flail, "spinBoost") == bonus,
					"出手后查询也不能清除已结算的旋转增伤");
		});

		h.world("排山倒海只读常态耗时", () -> {
			hero.talents.get(2).put(Talent.STRONGMAN, 1);
			Buff.affect(hero, Talent.LethalMomentumTracker.class, 1f);
			for (Weapon w : new Weapon[]{new DarkShadowSword(), new JutteChampionWeapon(), new LongStick()}) {
				hero.belongings.setWeapon(w);
				h.check(hero.currentAccuracy() == hero.attackSkill(near), w.getClass().getSimpleName() + " 常规命中");
			}
			hero.belongings.setWeapon(new RottenLance());
			Buff.affect(hero, RottenLance.Root.class);
			h.check(hero.currentAccuracy() == 25 && hero.attackSkill(near) == 25, "扎根形态的额外耗时");
			Buff.detach(hero, RottenLance.Root.class);
			h.check(hero.currentAccuracy() == 20, "解除扎根后无需先攻击即可刷新");

			KillBoatSword blade = new KillBoatSword();
			blade.enchantment = new Temporal();
			hero.belongings.setWeapon(blade);
			Random.pushGenerator(8801);
			int expected;
			try {
				expected = Random.Int();
			} finally {
				Random.popGenerator();
			}
			Random.pushGenerator(8801);
			try {
				h.check(hero.currentAccuracy() == 30 && hero.currentAccuracy() == 30,
						"斩舰刀算上等待回合，不提前掷时速");
				h.check(Random.Int() == expected && hero.buff(Talent.LethalMomentumTracker.class) != null,
						"不影响随机序列或手起刀落");
			} finally {
				Random.popGenerator();
			}
			h.check(hero.attackSkill(near) != 30, "实战仍使用时速随机修正");
		});
	}
}
