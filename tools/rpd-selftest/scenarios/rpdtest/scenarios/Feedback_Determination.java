package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.ThePure;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionHero;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TieredToyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Frog;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.damage.IncomingDamageModifier;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.toys.TieredToy;

import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_Determination implements Scenario {

	@Override
	public String describe() {
		return "弱点洞悉在抗性后、吸收前保底，决心只在实际致命时保留一点生命";
	}

	public static class Resistance extends Buff {
		{ typeResistances.put(DamageType.PHYSICAL, 0.5f); }
	}

	public static class Immunity extends Buff {
		{ typeImmunities.add(DamageType.PHYSICAL); }
	}

	public static class Absorb extends Buff implements IncomingDamageModifier {
		@Override
		public int onAllCalculationFinished(int dmg, DamageInfo info) {
			return Math.max(0, dmg - 4);
		}
	}

	private int hit(Hero hero, Frog frog, int damage) {
		int before = hero.HP;
		hero.damage(DamageInfo.of(damage, DamageType.PHYSICAL, frog, frog));
		return before - hero.HP;
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		h.world("物理伤害下限与致命判定", () -> {
			Hero hero = Dungeon.hero;
			Frog frog = new Frog();
			Dungeon.depth = 25;
			hero.belongings.weapon = null;
			hero.belongings.armor = null;
			hero.belongings.secondaryArmor = new ThePure();
			h.require(hero.STR() >= hero.belongings.secondaryArmor.STRReq()
					&& hero.buffs().stream().allMatch(b -> b.type == Buff.buffType.NEUTRAL), "纯洁者的减伤生效");
			h.check(hit(hero, frog, 2) == 0, "未开挑战时纯洁者能抵消小额伤害");
			Dungeon.challenges |= Challenges.BAD_POINT;
			h.check(hit(hero, frog, 2) == 15, "纯洁者的固定减伤不能绕过挑战下限");
			hero.talents.get(1).put(Talent.IRON_STOMACH, 1);
			Buff.affect(hero, Talent.WarriorFoodImmunity.class, 1f);
			h.check(hit(hero, frog, 1) == 15 && hit(hero, frog, 3) == 15, "纯洁者和一级钢铁之胃依次减伤也有下限");
			h.check(hit(hero, frog, 0) == 0, "两项减伤都不能把原本的零伤害变为正数");
			hero.talents.get(1).put(Talent.IRON_STOMACH, 2);
			h.check(hit(hero, frog, 1) == 0, "戴纯洁者时二级钢铁之胃仍能免疫");
			hero.talents.get(1).put(Talent.IRON_STOMACH, 0);
			Buff.detach(hero, Talent.WarriorFoodImmunity.class);
			Dungeon.challenges &= ~Challenges.BAD_POINT;
			hero.belongings.secondaryArmor = null;
			hero.belongings.armor = new ClothArmor() {
				@Override public int DRMin(int lvl) { return 20; }
				@Override public int DRMax(int lvl) { return 20; }
			};
			hero.belongings.armor.attachToy(new TieredToy.Determination());
			TieredToyBuff state = Buff.affect(hero, TieredToyBuff.class);
			Buff.affect(hero, ChampionHero.Giant.class);
			h.check(hit(hero, frog, 35) == 4, "未开挑战时巨型把护甲后的十五点伤害减至四点");
			Dungeon.challenges |= Challenges.BAD_POINT;
			h.check(hit(hero, frog, 35) == 15, "五区先算巨型减伤，再保底十五点");
			h.check(hit(hero, frog, 100) == 20, "巨型减伤后超过下限时按实扣血");
			Buff.detach(hero, ChampionHero.Giant.class);
			Buff.affect(hero, Resistance.class);
			h.check(hit(hero, frog, 24) == 15, "物理抗性不能把十五点保底再次减半");
			h.check(hit(hero, frog, 60) == 20, "高于保底的伤害正常应用物理抗性");
			Buff.detach(hero, Resistance.class);
			Buff.affect(hero, Immunity.class);
			h.check(hit(hero, frog, 24) == 0, "完全免疫时没有保底伤害");
			Buff.detach(hero, Immunity.class);
			h.check(hit(hero, frog, 0) == 0, "零伤害不触发保底");
			Buff.affect(hero, Absorb.class);
			h.check(hit(hero, frog, 1) == 11, "结算后的吸收效果可以抵消保底伤害");
			Buff.detach(hero, Absorb.class);

			hero.talents.get(1).put(Talent.IRON_STOMACH, 1);
			Buff.affect(hero, Talent.WarriorFoodImmunity.class, 1f);
			h.check(hit(hero, frog, 40) == 15, "钢铁之胃一级属于减伤，仍受挑战下限约束");
			h.check(hit(hero, frog, 1) == 15, "一级减伤取整不能把非零伤害变为完全免疫");
			h.check(hit(hero, frog, 0) == 0, "钢铁之胃不让无伤攻击触发保底");
			Dungeon.challenges &= ~Challenges.BAD_POINT;
			h.check(hit(hero, frog, 1) == 0, "未开启挑战时保留原本的四舍五入");
			Dungeon.challenges |= Challenges.BAD_POINT;
			hero.talents.get(1).put(Talent.IRON_STOMACH, 2);
			h.check(hit(hero, frog, 100) == 0, "钢铁之胃二级完全免疫，不产生保底伤害");
			hero.talents.get(1).put(Talent.IRON_STOMACH, 0);
			Buff.detach(hero, Talent.WarriorFoodImmunity.class);

			hero.HP = 18;
			h.check(hit(hero, frog, 24) == 15 && hero.HP == 3 && !state.determinationUsed(),
					"原始伤害虽致命，护甲后存活不消耗决心");
			hero.HP = 10;
			Buff.affect(hero, Barrier.class).setShield(6);
			h.check(hit(hero, frog, 1) == 9 && hero.HP == 1 && !state.determinationUsed(),
					"护盾吸收后剩一点生命不消耗决心");
			hero.HP = 10;
			h.check(hit(hero, frog, 1) == 9 && hero.HP == 1 && state.determinationUsed(),
					"保底导致致命时决心保留一点生命");
			if (!hero.isAlive()) return;

			state.act();
			h.check(state.determinationUsed(), "同层首次行动不重复恢复决心");
			Dungeon.depth++;
			Dungeon.challenges &= ~Challenges.BAD_POINT;
			hero.HP = 10;
			Buff.affect(hero, Barrier.class).setShield(30);
			hero.damage(DamageInfo.of(10, DamageType.TRUE, frog, frog));
			h.check(hero.HP == 1 && hero.shielding() == 30 && state.determinationUsed(),
					"下一层首次行动前受到致命真实伤害，越过护盾后仍保留一点生命");
			state.act();
			h.check(state.determinationUsed(), "下一层第一次行动不重复恢复决心");
			hero.belongings.armor = new ClothArmor();
			hero.belongings.armor.attachToy(new TieredToy.Determination());
			h.check(hero.reduceLethalDamage(7) == 7, "同层第二次致命伤害不再触发决心");
		});
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.belongings.armor.hasToy(TieredToy.Determination.class)
				&& Dungeon.hero.buff(TieredToyBuff.class) != null
				&& Dungeon.hero.buff(TieredToyBuff.class).determinationUsed()
				&& Dungeon.hero.reduceLethalDamage(7) == 7), "本层已用的决心存读档后不重复生效");
	}
}
