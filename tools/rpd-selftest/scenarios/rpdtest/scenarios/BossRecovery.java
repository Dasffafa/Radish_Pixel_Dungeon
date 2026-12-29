package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifeLink;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.BigSnake_Zikk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollShamanKing;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.levels.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GnollKingBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;

import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.find;

public class BossRecovery implements Scenario {

	public String describe() {
		return "背水一战按实际损血回复，覆盖减伤、满盾、锁血、充能和召拳";
	}

	private static LockedFloor timer() {
		return Dungeon.hero.buff(LockedFloor.class);
	}

	private static float left() {
		return Reflect.get(timer(), "left");
	}

	private static void expect(H h, String name, float turns) {
		h.check(Math.abs(left() - turns) < 0.001f, name + " 剩余回复时间，预期 " + turns + "，实际 " + left());
	}

	private static void blocked(H h, Mob boss) {
		Barrier shield = Buff.affect(boss, Barrier.class);
		shield.setShield(50);
		Reflect.set(timer(), "left", 7f);
		int hp = boss.HP;
		boss.damage(DamageInfo.physicalNoArmor(12, Dungeon.hero));
		h.require(boss.HP == hp && shield.shielding() < 50, boss.name() + " 护盾吸收全部伤害");
		expect(h, boss.name() + " 未损血", 7);
		shield.detach();
		Reflect.set(timer(), "left", 7f);
	}

	private static void transition(H h, Mob boss, int threshold, float gain) {
		Reflect.set(timer(), "left", 0f);
		boss.HP = threshold + 1;
		h.require(Dungeon.hero.attack(boss, 1, 30, Char.INFINITE_ACCURACY)
				&& boss.HP == threshold, boss.name() + " 普攻只扣一点就转阶段");
		expect(h, boss.name() + " 转阶段", gain);
		Reflect.set(timer(), "left", 0f);
		boss.damage(DamageInfo.trueDamage(10, Dungeon.hero));
		h.check(boss.HP == threshold && boss.isInvulnerable(Dungeon.hero.getClass()), boss.name() + " 后续伤害被挡住");
		expect(h, boss.name() + " 无敌", 0);
	}

	private static void fight(H h, boolean challenge) {
		h.world("切换绝命头目", () -> Dungeon.challenges = challenge ? Challenges.STRONGER_BOSSES : 0);
		h.gotoLevel(6, SewerBossLevel.class);
		h.world("粘咕仅缺一点血时的水中回复", () -> {
			Goo goo = find(Goo.class);
			goo.notice();
			expect(h, "初始", challenge ? 20 : 50);
			blocked(h, goo);
			goo.damage(DamageInfo.trueDamage(1, Dungeon.hero));
			expect(h, "粘咕损血", challenge ? 8 : 8.5f);
			Reflect.set(timer(), "left", 8f);
			if (challenge) Reflect.set(goo, "healInc", 3);
			Level.set(goo.pos, Terrain.WATER);
			goo.act();
			h.require(goo.HP == goo.HT, "粘咕回复到满血");
			expect(h, "粘咕只扣回实际回复的部分", challenge ? 7 : 6.5f);
		});
		h.gotoLevel(6, SewerBossLevel.Serpent.class);
		h.world("大蛇", () -> {
			Dungeon.level.seal();
			BigSnake_Zikk snake = find(BigSnake_Zikk.class);
			blocked(h, snake);
			snake.damage(DamageInfo.trueDamage(3, Dungeon.hero));
			expect(h, "大蛇", challenge ? 10 : 11.5f);
			Reflect.set(timer(), "left", 49.5f);
			snake.damage(DamageInfo.trueDamage(2, Dungeon.hero));
			expect(h, "不会超过上限", 50);
		});
		h.gotoLevel(18, GnollKingBossLevel.class);
		h.world("双王坚韧和幻影", () -> {
			Dungeon.level.seal();
			GnollKing king = find(GnollKing.class);
			GnollShamanKing shaman = find(GnollShamanKing.class);
			blocked(h, king);
			blocked(h, shaman);
			king.damage(DamageInfo.physicalNoArmor(20, Dungeon.hero));
			shaman.damage(DamageInfo.magical(20, Dungeon.hero));
			h.require(king.HT - king.HP == 15 && shaman.HT - shaman.HP == 15, "双王分别减免五点");
			expect(h, "双王", 7 + 15 * 1.5f + 15);
			GnollKing.GnollGuardShadow shadow = new GnollKing.GnollGuardShadow();
			shadow.pos = Dungeon.level.randomRespawnCell(shadow);
			h.require(shadow.pos >= 0, "幻影有落点");
			GameScene.add(shadow);
			blocked(h, shadow);
			shadow.HP = 1;
			shadow.damage(DamageInfo.trueDamage(20, Dungeon.hero));
			expect(h, "残血幻影", 8.25f);
		});
		h.gotoLevel(18, CavesBossLevel.class);
		h.world("矿机充能与能量塔", () -> {
			Dungeon.level.seal();
			float rate = challenge ? 0.5f : 1;
			transition(h, find(DM300.class), challenge ? 300 : 200, rate);
			Pylon pylon = (Pylon) Dungeon.level.mobs.stream()
					.filter(m -> m instanceof Pylon && m.alignment == Char.Alignment.ENEMY).findFirst().get();
			pylon.HP = 1;
			pylon.damage(DamageInfo.physicalNoArmor(10, Dungeon.hero));
			expect(h, "最后一点塔血", rate);
		});
		h.gotoLevel(24, CityBossLevel.class);
		h.world("国王的普通盾和计数盾", () -> {
			Dungeon.level.seal();
			DwarfKing king = find(DwarfKing.class);
			blocked(h, king);
			int scale = challenge ? 5 : 3;
			transition(h, king, challenge ? 100 : 50, 1f / scale);
			Reflect.call(king, "settleSubject", new Class<?>[]{});
			expect(h, "一名破盾随从", 25f / scale);
		});
		h.gotoLevel(30, HallsBossLevel.class);
		h.world("古神恰好召拳的那一击", () -> {
			if (!Dungeon.level.locked) Dungeon.level.seal();
			YogDzewa yog = find(YogDzewa.class);
			yog.notice();
			transition(h, yog, 1700, challenge ? 1f/3f : 0.5f);
		});
	}

	private static void link(H h, DwarfKing king, boolean crossing, boolean piercing) {
		for (int delta : PathFinder.NEIGHBOURS8) {
			int cell = king.pos + delta;
			if (!Dungeon.level.passable[cell] || Actor.findChar(cell) != null) continue;
			KingAltars.Bones skeleton = new KingAltars.Bones();
			KingRituals.put(skeleton, cell);
			skeleton.HP = 1;
			h.require((boolean) Reflect.call(king, "lifeLinkSubject", new Class<?>[0])
					&& king.buff(LifeLink.class).object == skeleton.id(), "国王和祭坛骷髅联结");
			int before = king.HP = crossing ? 51 : king.HT;
			Reflect.set(timer(), "left", 0f);
			Random.pushGenerator(5);
			try {
				king.damage(piercing ? DamageInfo.trueDamage(12, Dungeon.hero)
						: DamageInfo.physicalNoArmor(12, Dungeon.hero));
			} finally {
				Random.popGenerator();
			}
			h.require(!skeleton.isAlive() && king.buff(LifeLink.class) == null, "分摊致死并断开联结");
			if (crossing) {
				h.check(king.HP == 50 && king.shielding() == 300, "骨爆转阶段时保留锁血和完整计数盾");
			} else {
				h.require(before - king.HP > 6, "国王受到分摊后的六点伤害和骨爆伤害");
			}
			expect(h, "骨爆不重复补时", (before - king.HP) / 3f);
			return;
		}
		throw new IllegalStateException("没有相邻的空格");
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "BOSSRECOVER");
		h.setHeroHP(1000, 1000);
		fight(h, false);
		for (boolean piercing : new boolean[]{false, true}) {
			h.gotoLevel(24, CityBossLevel.class);
			h.world("生命联结与骨爆", () -> {
				Dungeon.level.seal();
				DwarfKing king = find(DwarfKing.class);
				link(h, king, false, piercing);
				link(h, king, true, piercing);
			});
		}
		h.world("结束上场封门", () -> Buff.detach(Dungeon.hero, LockedFloor.class));
		fight(h, true);
	}
}
