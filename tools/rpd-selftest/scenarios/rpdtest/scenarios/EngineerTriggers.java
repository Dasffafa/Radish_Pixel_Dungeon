package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PhysicalEmpower;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModState;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModType;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.PulseWand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MultiTool;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerTriggers implements Scenario {
	@Override
	public String describe() {
		return "拆陷阱后的真实命中增伤、附加脉冲、动能破片与电场范围";
	}

	public static class Target extends Rat {
		boolean dodge;

		@Override
		public int defenseSkill(Char enemy) {
			return dodge ? INFINITE_EVASION : 0;
		}

		@Override
		public int drRoll() {
			return 0;
		}
	}

	private static int hitsLeft() {
		PhysicalEmpower effect = Dungeon.hero.buff(PhysicalEmpower.class);
		return effect == null ? 0 : effect.left;
	}

	private static int hit(Hero hero, Target target) {
		int before = target.HP;
		hero.attack(target, 0f, 10f, Float.POSITIVE_INFINITY);
		return before - target.HP;
	}

	private static boolean pulse(Hero hero, Target target, boolean ranged) {
		for (int i = 0; i < 48; i++) {
			if (ranged) hero.shoot(target, new ThrowingStone());
			else hit(hero, target);
			if (target.buff(Paralysis.class) != null) {
				Buff.detach(target, Paralysis.class);
				return true;
			}
		}
		return false;
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		int pos = h.heroPos();
		MultiTool tool = h.get(() -> Dungeon.hero.belongings.getItem(MultiTool.class));
		h.world("二级拆除天赋与失效陷阱", () -> {
			Hero hero = Dungeon.hero;
			hero.talents.get(0).put(Talent.GENERAL_DISARM, 2);
			Level.set(pos, Terrain.INACTIVE_TRAP);
		});
		h.useOn(tool, MultiTool.AC_DISARM, pos);
		h.world("切换为固定伤害测试用武器", () -> {
			Hero hero = Dungeon.hero;
			hero.belongings.weapon.onLoss(hero);
			hero.belongings.weapon = new Shortsword();
			hero.belongings.weapon.activate(hero);
			hero.STR = 24;
		});
		h.checkFatal(h.get(() -> hitsLeft() == 3 && Dungeon.hero.buff(PhysicalEmpower.class).dmgBoost == 3),
				"拆除后获得三次各三点的体能增幅");
		Target dummy = h.spawn(new Target(), pos + 1);
		h.world("只有命中消耗次数", () -> {
			dummy.HP = dummy.HT = 10000;
			AttackBundle.build(Dungeon.hero, dummy, 10, false, 1, 1, 0);
			dummy.dodge = true;
			h.check(hit(Dungeon.hero, dummy) == 0 && hitsLeft() == 3, "预览和闪避均不消耗体能增幅");
			dummy.dodge = false;
			int damage = hit(Dungeon.hero, dummy);
			h.note("首击伤害 " + damage + "，剩余 " + hitsLeft());
			h.check(damage == 13 && hitsLeft() == 2, "首击增加三点并仅消耗一次");
		});
		h.saveAndReload();
		h.world("读档后的命中次数", () -> {
			Hero hero = Dungeon.hero;
			Target target = (Target) Dungeon.level.findMob(pos + 1);
			h.check(hitsLeft() == 2, "读档剩余两次");
			int second = hit(hero, target);
			int third = hit(hero, target);
			int fourth = hit(hero, target);
			h.check(second == 13 && third == 13 && fourth == 10 && hero.buff(PhysicalEmpower.class) == null,
					"第三击后移除增幅，第四击回到基础伤害");
		});
		h.world("满充条件与投掷命中", () -> {
			Hero hero = Dungeon.hero;
			Target target = (Target) Dungeon.level.findMob(pos + 1);
			PulseWand wand = hero.belongings.getItem(PulseWand.class);
			hero.talents.get(2).put(Talent.ATTACHED_PULSE, 4);
			Random.pushGenerator(258);
			try {
				wand.curCharges = 0;
				h.check(!pulse(hero, target, false), "未充满时不会附带脉冲");
				wand.curCharges = wand.maxCharges;
				h.check(pulse(hero, target, false), "满充时普通攻击能附带脉冲");
				h.check(pulse(hero, target, true) && wand.curCharges == wand.maxCharges, "投掷同样触发且不扣脉冲法杖充能");
			} finally {
				Random.popGenerator();
			}
		});
		h.world("耗尽部件与维修成本", () -> {
			Hero hero = Dungeon.hero;
			Target target = (Target) Dungeon.level.findMob(pos + 1);
			hero.talents.get(2).put(Talent.ATTACHED_PULSE, 0);
			hero.talents.get(3).put(Talent.KINETIC_FRAGMENT, 4);
			target.pos = pos + 2;
			target.sprite.place(target.pos);
			boolean valid = true;
			int max = 0;
			Random.pushGenerator(259);
			try {
				for (int i = 0; i < 24; i++) {
					ModState.ensure(hero.belongings.weapon).add(ModType.LONG_HANDLE, 1, 6, false);
					int extra = hit(hero, target) - 10;
					valid &= extra >= 0 && extra <= 30 && !ModState.has(hero.belongings.weapon, ModType.LONG_HANDLE);
					max = Math.max(max, extra);
				}
			} finally {
				Random.popGenerator();
			}
			h.check(valid && max > 15, "破片包含维修成本且不超过总耗材的五倍");
		});
		h.world("脉冲电场即时范围与持续时间", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.HACKER;
			PulseWand wand = hero.belongings.getItem(PulseWand.class);
			Item.curUser = hero;
			for (int rank = 1; rank <= 3; rank++) {
				int cell = pos + (rank - 2) * 5 + 4 * Dungeon.level.width();
				hero.talents.get(2).put(Talent.ELECTRIC_CHARGE, rank);
				wand.onZap(new Ballistica(pos, cell, Ballistica.STOP_TARGET));
				boolean valid = Blob.volumeAt(cell, Electricity.class) == rank;
				for (int offset : PathFinder.NEIGHBOURS8) {
					valid &= Blob.volumeAt(cell + offset, Electricity.class) == (rank == 1 ? 0 : rank);
				}
				h.check(valid, "电场等级 " + rank + " 的中心与邻格正确");
			}
		});
	}
}
