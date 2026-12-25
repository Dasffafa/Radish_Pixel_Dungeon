package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.RiverCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Flail;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ReplacePoint;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingSpear;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class GlassRoll implements Scenario {
	public String describe() { return "武力之戒的武器精准与塑形玻璃的基础掷点"; }

	public static class Counter extends Greatsword {
		int calls;
		@Override public int damageRoll(Char owner) {
			return recordWeaponRoll(3, 12, new int[]{12, 3, 6, 9}[calls++ % 4]);
		}
		@Override public int proc(Char attacker, Char defender, int damage) { return damage + 7; }
	}

	public static class Target extends Rat {
		int calls;
		@Override public int defenseProc(Char e, int dmg) { calls++; return dmg - 4; }
		@Override public int drRoll() { return 0; }
		@Override public int defenseSkill(Char e) { return 0; }
	}

	private int seeded(Hero hero, int rolls) {
		Random.pushGenerator(7402);
		try {
			return KindOfWeapon.bestDamageRoll(hero, rolls);
		} finally {
			Random.popGenerator();
		}
	}

	public void run(H h) {
		Arena.start(h);
		Target near = h.spawn(new Target(), Arena.c(11, 10));

		Rat far = Arena.dummy(h, Arena.c(15, 10));
		h.world("同一武器戴戒前后", () -> {
			Hero hero = Dungeon.hero;
			near.HP = near.HT = 500;
			hero.STR = 13;
			Counter blade = new Counter();
			hero.belongings.setWeapon(blade);
			int heavy = hero.attackSkill(near);
			ThrowingSpear spear = new ThrowingSpear();
			hero.belongings.thrownWeapon = spear;
			int close = hero.attackSkill(near);
			int ranged = hero.attackSkill(far);
			h.require(ranged > close, "投矛近远有别");
			RingOfForce ring = new RingOfForce();
			hero.belongings.ring = ring;
			ring.activate(hero);
			h.check(hero.attackSkill(near) == close && hero.attackSkill(far) == ranged,
					"投矛精准 " + close + "/" + ranged + " 戴戒 " + hero.attackSkill(near) + "/" + hero.attackSkill(far));
			hero.belongings.thrownWeapon = null;
			h.check(hero.attackSkill(near) == heavy, "超力精准 " + heavy + " 戴戒 " + hero.attackSkill(near));
			ring.cursed = true;
			h.check(hero.attackSkill(near) == heavy, "诅咒戒也不能取消超力惩罚");
			hero.buff(RingOfForce.Force.class).detach();
			hero.belongings.ring = null;
			RiverCrystal glass = new RiverCrystal();
			h.require(glass.collect(), "获得塑形玻璃");
			for (int i = 0; i < 4; i++) {
				glass.level(i);
				blade.calls = 0;
				int damage = hero.damageRoll();
				h.check(damage == 3 && blade.calls == glass.judgeTimes(), "玻璃+" + i + " 基础值 " + damage + " 次数 " + blade.calls);
				h.check(blade.takeRollEdge() == -1, "箭头来自选中的最小值");
				int before = blade.calls;
				int result = AttackBundle.foldPostProcessing(hero, near, AttackBundle.build(hero, near, 23, true, 2, 1, 0));
				h.check(result == 49 && blade.calls == before, "23点双倍暴击减防御4点再加7点，实际 " + result);
			}
			hero.STR = 25;
			blade.calls = near.calls = 0;
			int hp = near.HP;
			h.check(hero.attack(near, 2, 20, 1000), "完整攻击命中");
			h.check(near.calls == 1 && blade.calls == 2 && hp - near.HP >= 20,
					"防御次数 " + near.calls + "，掷点次数 " + blade.calls + "，实际扣血 " + (hp - near.HP));
			Flail flail = new Flail();
			hero.belongings.setWeapon(flail);
			for (int rolls : new int[]{1, 3}) {
				int plain = seeded(hero, rolls);
				Buff.affect(hero, Flail.SpinAbilityTracker.class, 3f).spins = 2;
				flail.accuracyFactor(hero, near);
				int bonus = 2 * (8 + 2 * flail.buffedLvl());
				int boosted = seeded(hero, rolls);
				h.check(boosted == plain + bonus && seeded(hero, rolls) == plain,
						"链枷旋转只结算一次，基础 " + plain + " 加成 " + bonus + " 实得 " + boosted);
			}
			ReplacePoint awl = new ReplacePoint();
			hero.belongings.setWeapon(awl);
			for (int n = 1; n <= 2; n++) {
				int damage = seeded(hero, n == 1 ? 1 : 3);
				ReplacePoint.PhysicalHitsTracker hits = hero.buff(ReplacePoint.PhysicalHitsTracker.class);
				h.check(Reflect.<Integer>get(hits, "hits") == n && Reflect.<Integer>get(hits, "nextPhysicalHits") == n - 1,
						"改锥第 " + n + " 击后连击数 " + Reflect.<Integer>get(hits, "hits"));
				h.check(Reflect.<Integer>get(hits, "nextTotalDamage") == damage, "改锥记录选中的值 " + damage);
			}
		});
	}
}
