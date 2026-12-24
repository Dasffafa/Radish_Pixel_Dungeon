package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Taijutsu;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SnipersMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CriticalAttack;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Calm;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Radish;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class CardCritical implements Scenario {
	public String describe() { return "空白卡、攻击卡和华丽收场独立判定暴击与伏击天赋"; }

	public static class Target extends Rat {
		DamageInfo received;
		int strikes;
		int focusAtImpact;
		boolean dodge, alert;
		@Override public boolean surprisedBy(Char enemy, boolean attacking) {
			return !alert && super.surprisedBy(enemy, attacking);
		}
		@Override public int defenseSkill(Char attacker) { return dodge ? INFINITE_EVASION : 0; }
		@Override public int drRoll() { return 0; }
		@Override public void damage(DamageInfo info) {
			if (info.getSource() instanceof Card) {
				strikes++;
				received = info;
				Talent.HoldBreathTracker focus = Dungeon.hero.buff(Talent.HoldBreathTracker.class);
				focusAtImpact = focus == null ? -1 : focus.crit_b;
			}
			super.damage(info);
		}
	}

	private void play(H h, Target target, CardType type) {
		Hero hero = Dungeon.hero;
		int hp = target.HP;
		Card card = new Card(type);
		h.world("准备" + type, () -> {
			target.strikes = 0;
			target.received = null;
			hero.cardDeck.held = card;
		});
		h.input("投牌" + type, () -> CardEffects.play(hero, card, target.pos));
		h.waitReady();
		h.world("检查结算", () -> {
			h.check(!hero.belongings.attackingWithCard, "结算后离开投牌状态");
			if (target.dodge) {
				h.check(target.strikes == 0 && hp == target.HP, "打空没有伤害");
				return;
			}
			DamageInfo info = target.received;
			h.require(target.strikes == 1 && info != null && info.getSource() == card, "只有一次卡牌伤害 " + type);
			h.check(info.getType() == DamageType.PHYSICAL, "保留物理类型");
			h.check(hp - target.HP == info.getDamage(), "实际扣血与伤害一致");
		});
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		Hero hero = Dungeon.hero;
		Target target = new Target();
		target.state = target.PASSIVE;
		target.HP = target.HT = 5000;
		h.spawn(target, Arena.c(13, 10));
		for (CardType type : new CardType[]{CardType.BLANK, CardType.ATTACK, CardType.GRAND_FINALE}) {
			h.world("必暴", () -> {
				Reflect.set(hero, "critSkill", 100f);
				Reflect.set(hero, "critDamage", 2f);
			});
			play(h, target, type);
			h.check(target.received.isCritical() && target.received.getDamage() == 2 * target.received.getBaseDamage(),
					type + " 暴击倍率只乘一次");
		}
		h.world("确保伏击暴击", () -> {
			hero.talents.get(2).put(Talent.DEATHBLOW, 3);
			Reflect.set(hero, "critSkill", 85f);
			Buff.prolong(hero, Invisibility.class, 20f);
		});
		play(h, target, CardType.ATTACK);
		h.check(target.received.isCritical() && target.received.getCriticalMultiplier() == 2.25f, "一刀毙命提高伏击暴击率和倍率");
		h.world("警觉目标和全局加成", () -> {
			target.alert = true;
			hero.belongings.weapon = null;
			Reflect.set(hero, "critSkill", 0f);
			Radish.GlobalCritChance bonus = Buff.affect(hero, Radish.GlobalCritChance.class);
			bonus.critChance = 25;
			int expected = 0, actual = 0;
			Random.pushGenerator(831);
			try {
				for (int i = 0; i < 512; i++) if (Random.Float() * 100 < 25) expected++;
			} finally {
				Random.popGenerator();
			}
			Random.pushGenerator(831);
			try {
				for (int i = 0; i < 512; i++) {
					if (AttackBundle.rollCritical(hero, target, 10).critical) actual++;
				}
			} finally {
				Random.popGenerator();
			}
			h.check(actual == expected, "普通攻击不重复叠加全局暴击率，非伏击不触发一刀毙命");
			bonus.detach();
			hero.belongings.weapon = new Sword() {
				@Override public boolean forceCritical(Char attacker, Char defender, boolean surprise) { return true; }
			};
			h.check(AttackBundle.rollCritical(hero, target, 10).critical, "主手必暴仍生效");
		});
		play(h, target, CardType.ATTACK);
		h.check(!target.received.isCritical(), "投牌不借用主手必暴");
		h.world("大太刀的残血加成和必暴", () -> {
			hero.belongings.weapon = new Taijutsu();
			Buff.affect(hero, CriticalAttack.class);
			Buff.affect(hero, Calm.class);
			hero.HP = hero.HT / 2;
			Reflect.set(hero, "critDamage", 3f);
			hero.talents.get(0).put(Talent.FOLLOWUP_STRIKE, 2);
			hero.talents.get(2).put(Talent.DEADLY_FOLLOWUP, 1);
			hero.subClass = HeroSubClasses.SNIPER;
			h.check(AttackBundle.rollCritical(hero, target, 10).critical, "大太刀近战必暴");
		});
		play(h, target, CardType.ATTACK);
		h.world("命中敌人留下标记", () -> {
			h.check(!target.received.isCritical() && target.received.getCriticalMultiplier() == 3f,
					"投牌不继承大太刀的必暴和残血倍率");
			h.check(hero.buff(Talent.FollowupStrikeTracker.class) != null
					&& hero.buff(Talent.FollowupStrikeTracker.class).object == target.id(), "追加打击标记正确");
			h.check(hero.buff(Talent.DeadlyFollowupTracker.class) != null
					&& hero.buff(Talent.DeadlyFollowupTracker.class).object == target.id(), "投掷追击标记正确");
			h.check(hero.buff(SnipersMark.class) != null && hero.buff(SnipersMark.class).object == target.id(),
					"狙击标记正确");
			Buff.detach(hero, SnipersMark.class);
			Buff.detach(hero, CriticalAttack.class);
			Buff.detach(hero, Calm.class);
			hero.subClass = HeroSubClasses.NONE;
			Reflect.set(hero, "critDamage", 2f);
		});
		h.world("屏息蓄满", () -> {
			hero.belongings.weapon = null;
			hero.talents.get(2).remove(Talent.DEATHBLOW);
			hero.talents.get(2).put(Talent.HOLD_BREATH, 1);
			Reflect.set(hero, "critSkill", 0f);
			Talent.HoldBreathTracker focus = Buff.affect(hero, Talent.HoldBreathTracker.class);
			focus.crit_b = 100;
			focus.cd_b = 0.5f;
		});
		play(h, target, CardType.BLANK);
		h.check(target.received.isCritical() && Math.abs(target.received.getCriticalMultiplier() - 2.5f) < 0.001f,
				"空白卡能用屏息的暴击和暴伤");
		h.world("必闪", () -> {
			Talent.HoldBreathTracker focus = hero.buff(Talent.HoldBreathTracker.class);
			h.check(target.focusAtImpact == 0, "命中时清空屏息，回合结束后可重新积累");
			focus.crit_b = 80;
			focus.cd_b = 0.4f;
			target.dodge = true;
		});
		play(h, target, CardType.BLANK);
		h.check(h.get(() -> hero.buff(Talent.HoldBreathTracker.class).crit_b >= 78), "闪避不清空屏息");
	}
}
