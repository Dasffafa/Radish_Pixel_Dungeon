package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing.Cleanse;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.SoulRend;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.KillBoatSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SilentPriceBlade;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class BossStrike implements Scenario {

	public String describe() { return "巨龙与机甲的单次承伤、附伤、夺灵及连续转阶段"; }

	private static DamageInfo damage(int amount) {
		return DamageInfo.of(amount, DamageType.TRUE, Dungeon.hero, Dungeon.hero);
	}

	private static AttackBundle attack(Char target, int damage) {
		return new AttackBundle(Dungeon.hero, target, damage(damage), null, null, null, null);
	}

	private static CaveDragon dragon() { return find(CaveDragon.class); }

	private static float left() {
		CaveDragon.Stunned stun = dragon().buff(CaveDragon.Stunned.class);
		return stun == null ? 0f : stun.cooldown();
	}

	// 用普通小额伤害跨过阈值，避免把递减数值与转阶段的时序绑在一起。
	private static void lowerTo(int hp) {
		CaveDragon d = dragon();
		for (int i = 0; i < 10 && d.HP > hp; i++) {
			hit(d, Math.min(50, d.HP + d.shielding() - hp));
		}
	}

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "DRAGONSKL");
		h.setHeroHP(1000, 1000);
		h.give(new Pickaxe());
		h.gotoLevel(18, DragonBossLevel.class);
		h.world("八核时第一击前75点全额，超出部分逐点递减", () -> {
			CaveDragon d = dragon();
			DamageInfo chip = damage(1);
			AttackBundle split = attack(d, 72);
			split.addExtra(d, DamageInfo.of(18, DamageType.MAGICAL, Dungeon.hero, Dungeon.hero));
			for (int i = 0; i < 6; i++) split.addExtra(d, chip);
			h.check(split.applyToTarget() == 81 && split.getPrimaryDealt() == 72, "零碎附伤按累计值取整，实际余血 " + d.HP);
			h.check(attack(d, 75).applyToTarget() == 75, "下一击独立计数");
			d.damage(damage(96));
			h.check(d.HP == 163, "独立伤害与拆成数段的一击结果相同，实际 " + d.HP);
			d.damage(chip);
			h.check(d.HP == 162, "结算后复用同一个伤害对象不沿用上次额度");
		});
		h.gotoLevel(18, DragonBossLevel.class);
		h.world("龙核与巨龙共用史莱姆递减曲线", () -> {
			CaveDragon d = dragon();
			DragonCore core = find(DragonCore.class);
			h.require(d.cores() == 8 && core.HP == 50, "开场八核");
			int[] amounts = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 14, 19, 25};
			int[] expected = {0, 1, 2, 3, 4, 5, 5, 6, 6, 6, 7, 8, 9, 10};
			for (int n = 0; n < amounts.length; n++) {
				h.check(AttackBundle.slimeDamage(amounts[n], 4) == expected[n], "史莱姆原数值 " + amounts[n]);
			}
			h.check(AttackBundle.slimeDamage(Integer.MAX_VALUE, 25) == 65560, "大额伤害开方不会溢出");
			AttackBundle hit = attack(core, 25);
			hit.addExtra(core, damage(55));
			h.check(hit.applyToTarget() == 35 && core.HP == 15 && d.cores() == 8,
					"80点分段伤害命中龙核，实际余血 " + core.HP);
			attack(core, 15).applyToTarget();
			h.check(d.cores() == 7 && attack(d, 81).applyToTarget() == 78, "拆掉一核后阈值仍为75点");
			for (int i = 0; i < 7; i++) find(DragonCore.class).banish();
			h.check(d.cores() == 0 && d.description().contains("75"), "无核说明更新");
			h.check(attack(d, 81).applyToTarget() == 78, "无核时前75点全额，超出6点折为3点");
		});
		h.gotoLevel(18, DragonBossLevel.class);
		h.world("同一击有物理、真伤和夺灵", () -> {
			CaveDragon d = dragon();
			Buff.affect(d, Barrier.class).setShield(10);
			AttackBundle b = attack(d, 80);
			b.addExtra(d, DamageInfo.of(15, DamageType.TRUE, Dungeon.hero, new SoulRend()));
			b.addExtra(d, DamageInfo.of(70, DamageType.PHYSICAL_NO_ARMOR, Dungeon.hero, Dungeon.hero));
			h.check(b.applyToTarget() == 92 && b.getPrimaryDealt() == 77 && d.shielding() == 1,
					"前77点与夺灵15点真伤穿盾，余下9点物理伤害由护盾吸收，实际 " + d.HP);
		});
		h.gotoLevel(18, DragonBossLevel.class);
		h.world("斩舰刀的等待也计入慢速近战耗时", () -> {
			CaveDragon d = dragon();
			Dungeon.hero.STR = 18;
			KillBoatSword sword = new KillBoatSword();
			Dungeon.hero.belongings.setWeapon(sword);
			Dungeon.hero.talents.get(2).put(Talent.STRONGMAN, 3);
			Buff.affect(Dungeon.hero, Talent.LethalMomentumTracker.class, 1f);
			AttackBundle slow = new AttackBundle(Dungeon.hero, d, damage(160), sword, null, null, null);
			slow.addExtra(d, damage(50));
			h.check(slow.applyToTarget() == 160 && slow.getPrimaryDealt() == 154,
					"八核时两回合一击前150全额，余下60折算为10，实际余血 " + d.HP);
			h.check(Dungeon.hero.buff(Talent.LethalMomentumTracker.class) != null, "限伤计算不消耗手起刀落");
			h.check(attack(d, 80).applyToTarget() == 77, "手持慢武器不会为独立伤害放宽限额");
			Dungeon.hero.belongings.setWeapon(null);
			Dungeon.hero.talents.get(2).put(Talent.STRONGMAN, 0);
			Buff.detach(Dungeon.hero, Talent.LethalMomentumTracker.class);
		});
		h.gotoLevel(18, DragonBossLevel.class);
		h.world("首次破鳞", () -> {
			lowerTo(299);
			h.check(dragon().HP == 299 && pending(dragon()).equals("PHASE") && left() == 0f && dragon().cores() == 8,
					"破鳞先蓄力，不立即给龙核或麻痹");
		});
		advance(h, 1f);
		advance(h, 1f);
		h.saveAndReload();
		h.world("剩一回合时连续破鳞", () -> {
			CaveDragon d = dragon();
			h.require((int)Reflect.get(d, "windup") == 1, "第一阶段还剩一回合");
			lowerTo(199);
			h.check(d.HP == 199 && d.cores() == 8 && (int)Reflect.get(d, "windup") == 1,
					"第二阶段不重置蓄力，实际 " + d.HP + "/" + d.cores());
			lowerTo(99);
			h.check(d.HP == 99 && d.cores() == 8 && !d.properties.contains(Char.Property.ACIDIC)
					&& (int)Reflect.get(d, "windup") == 1, "第三阶段也等这次蓄力结束");
		});
		h.saveAndReload();
		advance(h, 1f);
		h.world("合并震退和落石，只结算一次", () -> {
			CaveDragon d = dragon();
			h.check(d.cores() == 17 && d.properties.contains(Char.Property.ICY) && !pending(d).equals("PHASE")
					&& left() == 0f, "读档后补齐九颗龙核与三种属性，实际 " + d.HP + "/" + d.cores());
			h.check(d.disrupt() && left() == 1f, "结束破鳞后投掷宝珠仍可麻痹");
		});
		h.gotoLevel(18, DragonBossLevel.class);
		h.world("首次破鳞", () -> lowerTo(299));
		for (int n = 0; n < 3; n++) advance(h, 1f);
		h.world("已行动后再破鳞", () -> {
			CaveDragon d = dragon();
			lowerTo(199);
			h.check(d.HP < 200 && d.HP > 0 && d.cores() == 10 && pending(d).equals("PHASE")
					&& (int)Reflect.get(d, "windup") == 2, "新阶段独立蓄力，实际 " + d.HP + "/" + d.cores());
		});
		MechBattle.reenter(h);
		move(h, h.get(() -> find(DwarfMech.class).pos + Dungeon.level.width()));
		h.world("沉默的代价，第十三击的魔法伤害在主伤之前触发", () -> {
			DwarfMech m = find(DwarfMech.class);
			SilentPriceBlade blade = new SilentPriceBlade();
			blade.identify();
			Dungeon.hero.STR = 16;
			Reflect.set(Dungeon.hero, "attackSkill", Char.INFINITE_ACCURACY);
			Dungeon.hero.belongings.setWeapon(blade);
			for (int i = 0; i < SilentPriceBlade.HITS_TO_CHARGE; i++) blade.proc(Dungeon.hero, m, 1);
			h.require(Dungeon.hero.attack(m, 1f, 1000f, Char.INFINITE_ACCURACY), "第十三击命中");
			h.check(m.HP == 700 && m.exposed(), "即时附伤与随后主伤合计不超过300，实际余血 " + m.HP);
			Dungeon.hero.belongings.setWeapon(null);
		});
		MechBattle.reenter(h);
		h.world("机甲合并计算主伤和附伤", () -> {
			DwarfMech m = find(DwarfMech.class);
			AttackBundle split = attack(m, 75);
			split.addExtra(m, damage(75));
			h.check(split.applyToTarget() == 117 && split.getPrimaryDealt() == 75, "机甲前100全额，超额50取17");
			AttackBundle burst = attack(m, 400);
			burst.addExtra(m, damage(500));
			h.check(burst.applyToTarget() == 289 && burst.getPrimaryDealt() == 200 && m.exposed(),
					"同一刀只用一次起手时的机甲上限，实际 " + m.HP);
		});
		advance(h, 1f);
		h.world("开舱期间再次跨阶段", () -> {
			DwarfMech m = find(DwarfMech.class);
			hit(m, 100);
			h.check(m.HP == 494 && m.buff(DwarfMech.Exposed.class).cooldown() == 2f, "跨过一半血量不重置检修时间");
		});
		advance(h, 2.25f);
		h.check(h.get(() -> find(DwarfMech.class).raging()
				&& find(DwarfMech.class).buff(DwarfMech.Overdrive.class).cooldown() == 14.75f), "按最终阶段狂暴十五回合");
		MechBattle.reenter(h);
		h.world("骗盾后在麻痹气体中连续打穿两道血线", () -> {
			DwarfMech m = find(DwarfMech.class);
			Buff.affect(m, DwarfMech.ShieldCooldown.class, 15f);
			hit(m, 550);
			Buff.prolong(m, Paralysis.class, 12f);
			h.check(m.HP == 750 && m.exposed() && m.paralysed == 2, "开舱和外部控制同时生效");
		});
		advance(h, 1f);
		h.world("连破时保留开舱时间，提前开盾解控", () -> {
			DwarfMech m = find(DwarfMech.class);
			hit(m, 600);
			h.check(m.HP < 500 && m.shielding() == 50 && m.buff(Paralysis.class) == null
					&& m.buff(Cleanse.class) != null && m.buff(DwarfMech.Exposed.class).cooldown() == 3f,
					"解控并继续检修，实际 " + m.HP + "/" + m.shielding());
			Buff.prolong(m, Paralysis.class, 12f);
			h.check(m.buff(Paralysis.class) == null, "不能立即再控");
		});
		h.saveAndReload();
		advance(h, 1f);
		h.world("读档后再次跨过最后一道血线", () -> {
			DwarfMech m = find(DwarfMech.class);
			hit(m, 800);
			hit(m, 60);
			h.check(m.HP < 250 && m.buff(Cleanse.class) != null && m.buff(Cleanse.class).cooldown() == 4f
					&& m.shielding() == 0, "保留已有净化，不重复叠盾");
		});
		advance(h, 2.25f);
		h.check(h.get(() -> find(DwarfMech.class).raging()
				&& find(DwarfMech.class).buff(DwarfMech.Overdrive.class).cooldown() == 19.75f), "最终阶段正常重启");
	}
}
