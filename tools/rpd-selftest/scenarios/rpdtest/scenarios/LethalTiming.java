package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.SoulRend;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Gloves;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.KillBoatSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MakeshiftSlingshot;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Senbon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.WetEnchantment;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class LethalTiming implements Scenario {

	public String describe() { return "手起刀落按天赋等级抵扣击杀时间，近战、投掷与两种齐射一致"; }

	private Rat victim(H h, int cell, int rank) {
		Rat target = Arena.dummy(h, cell);
		h.world("设置必杀目标", () -> {
			Dungeon.hero.talents.get(1).put(Talent.LETHAL_MOMENTUM, rank);
			target.HP = 1;
		});
		return target;
	}

	private void check(H h, Rat target, float start, float expected, String label) {
		h.require(h.get(() -> !target.isAlive()), label + " 确实击杀");
		float elapsed = h.get(() -> Dungeon.hero.time) - start;
		h.check(Math.abs(elapsed - expected) < 0.001f, label + " 实际耗时 " + elapsed + "，应为 " + expected);
		h.check(h.get(() -> Dungeon.hero.buff(Talent.LethalMomentumTracker.class) == null), label + " 不带到下一击");
	}

	public void run(H h) {
		Arena.start(h);
		Hero hero = h.get(() -> Dungeon.hero);
		h.world("双诅咒下短剑基础攻击耗时五回合", () -> {
			hero.STR = 20;
			Reflect.set(hero, "attackSkill", Char.INFINITE_ACCURACY);
			hero.belongings.ring = new RingOfFuror();
			hero.belongings.misc = new RingOfFuror();
			hero.belongings.ring.cursed = hero.belongings.misc.cursed = true;
			hero.belongings.ring.activate(hero);
			hero.belongings.misc.activate(hero);
		});
		for (int i = 1; i <= 2; i++) {
			Rat rat = victim(h, Arena.c(10 + i % 2, 10 + i / 2), i);
			float start = h.get(() -> hero.time);
			h.tryTap(rat.pos);
			check(h, rat, start, i == 1 ? 4f : 3.5f, "手起刀落+" + i);
		}
		Rat thrown = victim(h, Arena.c(7, 10), 2);
		ThrowingKnife knife = h.give(new ThrowingKnife());
		float before = h.get(() -> hero.time);
		h.throwAt(knife, thrown.pos);
		check(h, thrown, before, 3.5f, "飞刀");
		SpiritBow bow = h.give(new SpiritBow());
		for (boolean alt : new boolean[]{false, true}) {
			Rat shot = victim(h, Arena.c(10, alt ? 7 : 14), 1);
			float start = h.get(() -> hero.time);
			h.input("狙击齐射", () -> {
				bow.sniperSpecial = true;
				bow.augment = Weapon.Augment.SPEED;
				if (alt) bow.altknockArrow().cast(hero, shot.pos);
				else bow.knockArrow().cast(hero, shot.pos);
			});
			h.waitReady();
			check(h, shot, start, 4f, alt ? "另一种齐射" : "齐射");
		}
		Rat needles = victim(h, Arena.c(11, 10), 2);
		Senbon senbon = h.give(new Senbon());
		before = h.get(() -> hero.time);
		h.throwAt(senbon, needles.pos);
		check(h, needles, before, 3.5f, "千本整束只抵扣一次");
		h.check(h.get(() -> !hero.animationBusy), "最后一针落地后放行");
		Rat slingTarget = victim(h, Arena.c(13, 10), 1);
		MakeshiftSlingshot sling = h.give(new MakeshiftSlingshot());
		ThrowingStone stone = h.get(() -> hero.belongings.getItem(ThrowingStone.class));
		h.require(stone != null && h.get(stone::quantity) > 1, "战士自带一叠石子");
		int stones = h.get(stone::quantity);
		before = h.get(() -> hero.time);
		h.use(sling, MakeshiftSlingshot.AC_USE);
		// 本次抵扣正好覆盖投石索的固定耗时，不能用必须耗时的 selectCell。
		h.tryTap(slingTarget.pos);
		h.check(h.get(() -> hero.belongings.contains(stone) && stone.quantity() == stones - 1 && !hero.belongings.contains(sling)),
				"零耗时仍然消耗投石索和一颗石子");
		check(h, slingTarget, before, 0f, "投石索");
		Rat other = victim(h, Arena.c(9, 9), 2);
		h.world("镜像使用武器的附魔补刀", () -> {
			MirrorImage mirror = new MirrorImage();
			mirror.duplicate(hero);
			Buff.detach(hero, Talent.LethalMomentumTracker.class);
			other.damage(new DamageInfo(10, DamageType.TRUE, mirror, hero.belongings.weapon, new SoulRend()));
			h.require(!other.isAlive(), "镜像的附魔伤害确实击杀");
			h.check(hero.buff(Talent.LethalMomentumTracker.class) == null, "镜像击杀不替英雄获得减免");
			Buff.affect(hero, Talent.LethalMomentumTracker.class, 1f);
			h.check(Math.abs(mirror.attackDelay() - 5f) < 0.001f && hero.buff(Talent.LethalMomentumTracker.class) != null,
					"镜像继承攻速但不消耗英雄的手起刀落");
			Buff.detach(hero, Talent.LethalMomentumTracker.class);
		});
		Rat own = victim(h, Arena.c(11, 9), 2);
		h.world("自己的附魔补刀", () -> {
			own.damage(new DamageInfo(10, DamageType.TRUE, hero, hero.belongings.weapon, new SoulRend()));
			h.check(!own.isAlive() && Math.abs(hero.attackDelay() - 3.5f) < 0.001f, "自己的附魔击杀能抵扣");
		});
		Rat wet = victim(h, Arena.c(9, 11), 1);
		h.world("濡湿的附加魔法伤害补刀", () -> {
			Gloves gloves = new Gloves();
			gloves.level(8);
			Random.pushGenerator(492);
			try {
				new WetEnchantment().proc(gloves, hero, wet, 0);
			} finally {
				Random.popGenerator();
			}
			h.require(!wet.isAlive(), "濡湿魔法伤害确实击杀");
			h.check(Math.abs(hero.attackDelay() - 4f) < 0.001f, "濡湿补刀与其他附魔一致");
		});
		h.world("快速武器", () -> {
			hero.belongings.ring.cursed = hero.belongings.misc.cursed = false;
			hero.belongings.weapon = new Gloves();
		});
		Rat fast = victim(h, Arena.c(9, 10), 2);
		before = h.get(() -> hero.time);
		h.tryTap(fast.pos);
		check(h, fast, before, 0f, "抵扣不超过实际耗时");
		h.world("排山倒海计算斩舰刀的前摇", () -> {
			Buff.affect(hero, MagicImmune.class, 3f);
			Reflect.set(hero, "attackSkill", 20);
			hero.belongings.weapon = new KillBoatSword() {
				@Override public int damageRoll(Char owner) { return 100; }
			};
			hero.talents.get(2).put(Talent.STRONGMAN, 1);
			Buff.affect(hero, Talent.LethalMomentumTracker.class, 1f);
			h.check(hero.attackSkill(new Rat()) == 30 && hero.damageRoll() == 133, "等待和出手合计两回合，精准、伤害均有加成");
			h.check(hero.buff(Talent.LethalMomentumTracker.class) != null, "查询精准与伤害不会消耗击杀减免");
			hero.talents.get(3).put(Talent.SHADOW_BLADE, 1);
			int roll = new ShadowClone.ShadowAlly().damageRoll();
			h.check(roll >= 21 && roll <= 31 && hero.buff(Talent.LethalMomentumTracker.class) != null,
					"影分身按正常耗时换算伤害，不消耗击杀减免，实际 " + roll);
			Buff.detach(hero, Talent.LethalMomentumTracker.class);
			hero.belongings.weapon = new Gloves() {
				@Override public float delayFactor(Char owner) { return 0f; }
				@Override public int damageRoll(Char owner) { return 100; }
			};
			MirrorImage mirror = new MirrorImage();
			mirror.duplicate(hero);
			int instant = new ShadowClone.ShadowAlly().damageRoll();
			h.check(instant >= 18 && instant <= 28 && mirror.attackDelay() == 1f,
					"本体零耗时的攻击既不造成分身伤害溢出，也不给镜像无限次攻击");
		});
	}
}
