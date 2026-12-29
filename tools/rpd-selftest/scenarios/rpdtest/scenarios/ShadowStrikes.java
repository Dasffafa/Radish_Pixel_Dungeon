package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HolyLowBurinng;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.ShadowDancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import rpdtest.H;
import rpdtest.Scenario;

import java.util.ArrayList;
import java.util.Arrays;

import static rpdtest.scenarios.Arena.c;

public class ShadowStrikes implements Scenario {
	public String describe() { return "双重打击先扣一次护甲，再按比例分段，保留投武来源和单击上限"; }

	public static class Target extends Rat {
		{ HP = HT = 9000; state = PASSIVE; }
		private final ArrayList<Integer> damage = new ArrayList<>();
		private final ArrayList<Item> sources = new ArrayList<>();
		private int armor, rolls, defenses, limit;

		@Override public int defenseSkill(Char ch) { return 0; }
		@Override public int drRoll() { rolls++; return armor; }
		@Override public int defenseProc(Char enemy, int damage) { defenses++; return damage; }

		@Override
		public void damage(DamageInfo info) {
			damage.add(info.getDamage());
			sources.add(info.getSourceItem());
			int value = info.getDamage();
			if (limit > 0) value = AttackBundle.limitDamage(this, info, value, limit, limit);
			super.damage(limit > 0 ? info.withResolvedDamage(value) : info);
		}

		void reset(int dr) {
			damage.clear();
			sources.clear();
			armor = dr;
			rolls = defenses = limit = 0;
		}
	}

	private void strike(H h, Target target, int rank, int dr, Integer... parts) {
		Hero hero = Dungeon.hero;
		hero.talents.get(2).put(Talent.DOUBLE_STRIKE, rank);
		target.reset(dr);
		int hp = target.HP;
		h.require(hero.attack(target, 0f, 20f, Float.POSITIVE_INFINITY), "固定20点武器伤害命中");
		h.note("+" + rank + " dr=" + dr + " parts=" + target.damage + " lost=" + (hp - target.HP));
		h.check(target.damage.equals(Arrays.asList(parts)), "双重打击 +" + rank + " 护甲 " + dr + " 分段 " + Arrays.toString(parts));
		h.check(target.rolls == 1 && target.defenses == 1, "护甲与防御效果各触发一次");
		int total = 0;
		for (int amount : parts) total += amount;
		h.check(hp - target.HP == total - (rank == 0 ? dr : 0), "实际失血等于护甲后两段总和");
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.ROGUE);
		Target foe = h.spawn(new Target(), c(11, 10));
		h.world("原配武器与固定防御", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.SHADOW_DANCER;
			Talent.initSubclassTalents(hero);
			strike(h, foe, 0, 5, 20);
			strike(h, foe, 1, 0, 11, 11);
			strike(h, foe, 1, 5, 9, 8);
			strike(h, foe, 2, 0, 13, 13);
			strike(h, foe, 3, 5, 10, 10);
			strike(h, foe, 2, 19, 1);
			strike(h, foe, 1, 25, 0);
			hero.talents.get(2).put(Talent.DOUBLE_STRIKE, 2);
			Buff.affect(foe, HolyLowBurinng.class);
			foe.reset(5);
			int hp = foe.HP;
			hero.attack(foe, 0f, 20f, Float.POSITIVE_INFINITY);
			h.note("burning=" + (hp - foe.HP));
			h.check(hp - foe.HP == 26 && foe.rolls == 1, "圣火增伤各作用于10点，两段各13");
			foe.reset(25);
			hp = foe.HP;
			hero.attack(foe, 0f, 20f, Float.POSITIVE_INFINITY);
			h.check(foe.HP == hp, "圣火不放大被护甲完全挡住的伤害");
			Buff.detach(foe, HolyLowBurinng.class);
			hero.talents.get(2).put(Talent.DOUBLE_STRIKE, 1);
			foe.reset(0);
			foe.limit = 9;
			hp = foe.HP;
			hero.attack(foe, 0f, 20f, Float.POSITIVE_INFINITY);
			h.check(hp - foe.HP == 9 && foe.damage.size() == 2 && foe.rolls == 1, "两段共用一次首领伤害上限");
			foe.reset(0);
			ThrowingKnife knife = new ThrowingKnife() {
				@Override public int damageRoll(Char owner) { return 20; }
			};
			h.require(hero.shoot(foe, knife), "使用真正的投武攻击入口");
			h.note("knife=" + foe.damage);
			h.check(foe.damage.equals(Arrays.asList(11, 11)) && foe.rolls == 1 && foe.sources.get(0) == knife && foe.sources.get(1) == knife,
					"两段都保留投掷武器来源，只减一次护甲");
			foe.reset(5);
			hero.talents.get(2).put(Talent.DOUBLE_STRIKE, 3);
			hero.belongings.weapon = new Dagger() {
				@Override public int damageRoll(Char owner) { return 20; }
			};
			ShadowDancer.dashTo(hero, foe.pos);
			h.note("dash=" + foe.damage + " dr=" + foe.rolls);
			h.check(foe.rolls == 1 && foe.damage.equals(Arrays.asList(12, 11)), "三级突袭对15点剩余伤害合计取整为23");
			h.check(AttackBundle.active() == null, "突袭结束清理攻击上下文");
			foe.reset(8);
			hp = foe.HP;
			foe.damage(new DamageInfo(20, DamageType.PHYSICAL, hero, hero.belongings.weapon, hero));
			h.check(foe.rolls == 1 && hp - foe.HP == 12 && foe.damage.size() == 1, "其他独立物理伤害照常单独判定护甲");
			foe.reset(8);
			DamageInfo critical = new DamageInfo(10, DamageType.PHYSICAL_NO_ARMOR, hero, hero.belongings.weapon, hero);
			critical.setCritical(true, 2f);
			AttackBundle attack = new AttackBundle(hero, foe, critical, hero.belongings.weapon, null, null, null);
			attack.doubleStrike(55);
			hp = foe.HP;
			attack.applyToTarget();
			h.check(critical.isCritical() && foe.rolls == 0 && foe.damage.equals(Arrays.asList(11, 11)) && hp - foe.HP == 22,
					"无视护甲的暴击保留原伤害类型，只乘一次倍率");
			foe.reset(0);
			foe.HP = 3;
			hero.attack(foe, 0f, 20f, Float.POSITIVE_INFINITY);
			h.check(!foe.isAlive() && foe.damage.size() == 1, "首段致死不再追加第二段");
		});
	}
}
