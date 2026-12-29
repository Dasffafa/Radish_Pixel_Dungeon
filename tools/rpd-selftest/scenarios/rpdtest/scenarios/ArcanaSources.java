package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.TacticalThrowTalen4Battlemage;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.CustomWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModState;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModType;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Polarized;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Distortion;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Insight;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Lamp;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Meteor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Midas;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Overwrite;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Rainstorm;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Reaping;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Seeking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CompositeCrossbow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Crossbow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WhiteKingGodSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WhiteKingGodSword.FallingSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ArcanaSources implements Scenario {
	public String describe() { return "导能回路、飞镖、延迟落剑与已鉴定的非主手装备"; }

	public static class Dodger extends Rat {
		@Override public int defenseSkill(Char enemy) { return Char.INFINITE_EVASION; }
	}

	private static ModState.Entry conduit(Weapon w) {
		ModType m = ModType.WEAPON_CONDUIT;
		return ModState.ensure(w).add(m, m.life, m.parts, m.energy > 0);
	}

	private static void reap(Weapon w, Hero hero) {
		w.identify();
		w.enchant(new Reaping());
		Rat probe = new Rat();
		probe.HP = 1;
		for (int n = 0; n < 10; n++) w.proc(hero, probe, 0);
	}

	private int falling(Rat enemy, WhiteKingGodSword sword) {
		FallingSword fall = Buff.append(enemy, FallingSword.class);
		Reflect.set(fall, "animated", true);
		Reflect.set(fall, "weapon", sword);
		Reflect.set(fall, "damage", 10);
		int hp = enemy.HP;
		fall.act();
		return hp - enemy.HP;
	}

	private static long seed(float low, float high) {
		for (long s = 0; s < 1000; s++) {
			Random.pushGenerator(s);
			try {
				float roll = Random.Float();
				if (roll > low && roll < high) return s;
			} finally {
				Random.popGenerator();
			}
		}
		throw new AssertionError("seed");
	}

	private static void staff(H h, Hero hero, Rat rat) {
		WandOfFireblast wand = new WandOfFireblast();
		MagesStaff staff = new MagesStaff(wand);
		hero.belongings.setWeapon(staff);
		hero.talents.get(2).put(Talent.WAR_THROW, 1);
		hero.talents.get(2).put(Talent.EMPOWERED_STRIKE, 3);
		Buff.prolong(hero, Talent.EmpoweredStrikeTracker.class, 10);
		Random.pushGenerator(seed(.45f, .65f));
		try {
			wand.onHit(staff, hero, rat, 1);
			h.check(rat.buff(Burning.class) != null, "蓄能打击仍把火焰杖芯几率从 1/3 提高到 5/6");
		} finally {
			Random.popGenerator();
		}
		Buff.detach(rat, Burning.class);
		conduit(staff);
		Random.pushGenerator(seed(.15f, .30f));
		try {
			TacticalThrowTalen4Battlemage.onThrow(staff, hero, rat, 1);
			h.check(rat.buff(Burning.class) == null && hero.buff(Talent.EmpoweredStrikeTracker.class) != null,
					"一级战术投掷仍为 1/9，不借导能或蓄能打击");
		} finally {
			Random.popGenerator();
		}
		Buff.detach(rat, Burning.class);
		Buff.detach(hero, Talent.EmpoweredStrikeTracker.class);
	}

	public void run(H h) {
		Arena.start(h);
		Rat rat = Arena.dummy(h, Arena.c(13, 10));
		Rat last = Arena.dummy(h, Arena.c(10, 13));
		Rat weak = Arena.dummy(h, Arena.c(7, 10));
		Rat dodger = h.spawn(new Dodger(), Arena.c(10, 7));
		Sword spare = h.give(new Sword());
		SpiritBow bow = h.give(new SpiritBow());
		h.world("弩和飞镖的真实命中", () -> {
			Hero hero = Dungeon.hero;
			Reflect.set(hero, "attackSkill", Char.INFINITE_ACCURACY);
			hero.STR = 25;
			Crossbow crossbow = new Crossbow();
			crossbow.identify();
			crossbow.enchant(new Overwrite());
			hero.belongings.setWeapon(crossbow);
			ModState.Entry entry = conduit(crossbow);
			entry.left = 1;
			h.check(!hero.shoot(dodger, new Dart()) && entry.left == 1, "落空不损耗导能回路");
			h.check(hero.shoot(rat, new Dart()), "弩发射飞镖命中");
			Overwrite.OverwriteMark m = rat.buff(Overwrite.OverwriteMark.class);
			h.check(m != null && m.cooldown() == 25, "最后 1 点耐久先作用于弩上的覆写");
			h.check(!ModState.has(crossbow, ModType.WEAPON_CONDUIT), "命中后恰好耗尽回路");
			Buff.detach(rat, Overwrite.OverwriteMark.class);
			hero.shoot(rat, new Dart());
			m = rat.buff(Overwrite.OverwriteMark.class);
			h.check(m != null && m.cooldown() == 20, "下一发回到 20 回合");
			Buff.detach(rat, Overwrite.OverwriteMark.class);

			CompositeCrossbow composite = new CompositeCrossbow();
			composite.enchant(new Overwrite());
			hero.belongings.setWeapon(composite);
			ModState.Entry module = conduit(composite);
			module.left = 2;
			h.check(hero.shoot(rat, composite.combinedArrow()), "复合弩箭命中");
			m = rat.buff(Overwrite.OverwriteMark.class);
			h.check(m != null && m.cooldown() == 25 && module.left == 1, "复合弩的覆写生效并且只扣一次导能");
			Buff.detach(rat, Overwrite.OverwriteMark.class);
			Buff.affect(hero, MagicImmune.class, 5);
			h.check(hero.shoot(rat, composite.combinedArrow()) && rat.buff(Overwrite.OverwriteMark.class) == null
					&& module.left == 1, "魔免时不扣发射器导能");
			Buff.detach(hero, MagicImmune.class);
			Crossbow cursed = new Crossbow();
			cursed.enchant(new Polarized());
			hero.belongings.setWeapon(cursed);
			module = conduit(cursed);
			module.left = 2;
			h.check(hero.shoot(rat, new Dart()) && module.left == 2, "未借用发射器导能的极化飞镖不扣弩耐久");

			Sword held = new Sword();
			hero.belongings.setWeapon(held);
			module = conduit(held);
			module.left = 2;
			bow.enchant(new Seeking());
			h.check(hero.shoot(rat, bow.knockArrow()), "追寻灵能弓命中");
			Seeking.SeekingBuff mark = rat.buff(Seeking.SeekingBuff.class);
			h.check(mark != null && mark.isBoundWeapon(held) && mark.left == 20 && module.left == 2,
					"追寻绑定主手，不借主手导能延长");
			Buff.detach(rat, Seeking.SeekingBuff.class);

			Crossbow gold = new Crossbow();
			gold.enchant(new Midas());
			conduit(gold).left = 1;
			hero.belongings.setWeapon(gold);
			hero.talents.get(2).put(Talent.KINETIC_FRAGMENT, 3);
			last.HP = 1;
			int coins = Dungeon.gold;
			Random.pushGenerator(37);
			try {
				h.check(hero.shoot(last, new Dart()) && !last.isAlive(), "点金弩击杀剩一血的敌人");
				h.check(Dungeon.gold == coins + 1 && !ModState.has(gold, ModType.WEAPON_CONDUIT),
						"先结算点金再耗尽回路，动能破片不抢击杀");
			} finally {
				Random.popGenerator();
				hero.talents.get(2).remove(Talent.KINETIC_FRAGMENT);
			}

			hero.subClass = HeroSubClasses.LITTLE_KNIGHT;
			hero.talents.get(2).put(Talent.WET_ENCHANT, 1);
			Crossbow plain = new Crossbow();
			ModState.Entry wet = conduit(plain);
			wet.left = 3;
			hero.belongings.setWeapon(plain);
			h.check(hero.shoot(rat, new Dart()) && wet.left == 3, "零级弩未触发天赋濡湿，不扣导能");
			plain.level(1);
			h.check(hero.shoot(rat, new Dart()) && wet.left == 2, "未附魔弩触发天赋濡湿，扣一次导能");
			hero.talents.get(2).put(Talent.WET_ENCHANT, 2);
			plain.enchant(new Overwrite());
			h.check(hero.shoot(rat, new Dart()) && wet.left == 1, "濡湿与覆写同发也只扣一次");
			Buff.detach(rat, Overwrite.OverwriteMark.class);
			hero.talents.get(2).remove(Talent.WET_ENCHANT);
			hero.subClass = HeroSubClasses.NONE;

			WhiteKingGodSword old = new WhiteKingGodSword();
			reap(old, hero);
			conduit(crossbow);
			h.check(falling(rat, old) == 20, "排队落剑不借用新主手的导能");
			conduit(old);
			hero.belongings.setWeapon(new Sword());
			h.check(falling(rat, old) == 23, "排队落剑仍用原剑自己的导能");

			staff(h, hero, rat);
			reap(spare, hero);
			bow.enchant(new Overwrite());
			bow.identify();
			RingOfArcana ring = new RingOfArcana();
			ring.level(18);
			hero.belongings.ring = ring;
			ring.activate(hero);
			h.check(bow.info().contains("20") && !spare.info().contains("15点"), "未鉴定戒指不影响背包说明");
			ring.identify();
			h.check(spare.info().contains("15点") && spare.info().contains("10/10"), "背包收割说明取自身十层与戒指");
			h.check(bow.info().contains("30回合"), "灵能弓不是主手也显示 30 回合");
			h.check(!bow.enchantment.desc().contains("30回合"), "图鉴仍用原始时长");

			Crossbow shooter = new Crossbow();
			shooter.enchant(new Distortion());
			module = conduit(shooter);
			module.left = 2;
			hero.belongings.setWeapon(shooter);
			ring.level(10);
			h.check(hero.shoot(rat, new Dart()), "扭曲弩命中");
			Distortion.Distorted distorted = rat.buff(Distortion.Distorted.class);
			h.check(distorted != null && distorted.cooldown() == 6 && module.left == 1,
					"奥术与弩本身导能相乘，扭曲必延长，回路只扣一次");
			shooter.enchant(new Rainstorm());
			weak.HP = 1;
			h.check(hero.shoot(weak, new Dart()) && !weak.isAlive() && Dungeon.level.water[weak.pos],
					"暴雨在干地先于主伤击杀");
			h.check(!ModState.has(shooter, ModType.WEAPON_CONDUIT), "附伤先杀也耗用最后一点导能");

			ring.level(0);
			ring.cursed = true;
			Sword sword = new Sword();
			sword.enchant(new Insight());
			hero.belongings.setWeapon(sword);
			Insight.MindEyeTracker tracker = Insight.trackerFor(hero, sword);
			tracker.stacks = 13;
			tracker.critChance = 60;
			h.check(tracker.desc().contains("+60%"), "诅咒戒指先取实际 13 层，再限制在 60%");
			tracker.detach();

			CustomWeapon custom = new CustomWeapon();
			custom.enchant(new Lamp());
			custom.enchant(new Meteor());
			hero.belongings.setWeapon(custom);
			Buff.affect(hero, MagicImmune.class, 5);
			hero.updateViewDistance();
			Meteor.onLanding(hero);
			h.check(hero.viewDistance == Dungeon.level.viewDistance && hero.buff(Meteor.MeteorBuff.class) == null,
					"测试武器同样遵守魔免");
		});
	}
}
