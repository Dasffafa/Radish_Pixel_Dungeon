package rpdtest.scenarios;

import java.util.Arrays;
import com.watabou.utils.PathFinder;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.*;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;
import static rpdtest.scenarios.RegionBossSupport.*;

public class DragonPowers implements Scenario {
	public String describe() { return "巨龙的苏醒击退、护盾周期、落石数量、投石与近战强化"; }

	private static CaveDragon dragon() { return find(CaveDragon.class); }

	static void prime(H h, String skill, int phase) {
		h.world("指定蓄力 " + skill, () -> {
			CaveDragon d = dragon();
			Reflect.set(d, "phase", phase);
			// 定向测试指定技能，不让上一个阶段的首次追击消耗准备动作。自然追击另见 DragonRush。
			Reflect.set(d, "pursue", false);
			d.aggro(Dungeon.hero);
			if (d.fieldOfView == null) d.fieldOfView = new boolean[Dungeon.level.length()];
			Dungeon.level.updateFieldOfView(d, d.fieldOfView);
			Buff.detach(d, CaveDragon.Recovery.class);
			Reflect.call(d, "interruptSkill", new Class[0]);
			Random.pushGenerator(31415);
			try {
				for (int i=0; i<32 && !skill.equals(pending(d)); i++) {
					Reflect.call(d, "prepare", new Class[]{Char.class}, Dungeon.hero);
				}
			} finally {
				Random.popGenerator();
			}
			h.require(skill.equals(pending(d)), "已准备 " + skill + "，实际 " + pending(d));
		});
		h.frames(5);
	}

	private static int count(String field) {
		return ((int[]) Reflect.get(dragon(), field)).length;
	}

	private static void removeCore(int n) {
		for (int i = 0; i < n; i++) find(DragonCore.class).banish();
	}

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "DRAGONSKL");
		h.setHeroHP(1000,1000);
		h.give(new Pickaxe());
		h.gotoLevel(18, DragonBossLevel.class);
		int c = h.get(() -> dragon().pos);
		int w = h.get(() -> Dungeon.level.width());
		h.fillTerrain(c % w - 6, c / w - 6, c % w + 6, c / w + 6, Terrain.EMPTY);
		h.world("隔离布甲的随机减伤", () -> Dungeon.hero.belongings.armor = null);
		move(h, c+1);
		h.world("伤害触发苏醒", () -> hit(dragon(), 1));
		advance(h, 1);
		advance(h, 2);
		h.check(h.get(() -> Dungeon.hero.HP <= 985 && Dungeon.hero.HP >= 970 && Dungeon.hero.pos == c+3),
				"苏醒造成15至30伤害并击退两格 " + h.get(() -> Dungeon.hero.HP+"/"+(Dungeon.hero.pos-c)));
		h.world("隔离回复和护盾", () -> {
			dragon().HP -= 80;
			Buff.prolong(dragon(), CaveDragon.Stunned.class, 10);
			h.check(dragon().shielding() == 0 && dragon().cores() == 8, "第3回合没有提前开盾");
		});
		advance(h, 1);
		h.saveAndReload();
		advance(h, 1);
		h.check(h.get(() -> dragon().shielding() == 30 && dragon().HP == 368),
				"读档不重置五回合开盾和每回合回复 " + h.get(() -> dragon().shielding()+"/"+dragon().HP));
		advance(h, 2);
		h.check(h.get(() -> dragon().shielding() == 28), "两回合后按奥术护盾规则衰减两点");
		h.world("解除测试麻痹", () -> {
			Buff.detach(dragon(), CaveDragon.Stunned.class);
			Buff.detach(dragon(), Barrier.class);
		});
		move(h,c+2);
		for (int i = 0; i < 4; i++) {
			prime(h,"ROCKS",i);
			int n = 10 + 5 * Math.min(i, 2);
			h.world("落石数量与可避让的位置", () -> {
				int[] targets = Reflect.get(dragon(), "points");
				h.check(count("points") == n && count("area") == n && Arrays.stream(targets).distinct().count() == n
						&& targets[0] == Dungeon.hero.pos, "落石 " + n + " 块，含瞄准位置");
				h.check(Arrays.stream(PathFinder.NEIGHBOURS8).map(o -> Dungeon.hero.pos+o)
						.anyMatch(cell -> Dungeon.level.passable[cell] && Actor.findChar(cell) == null
								&& Arrays.stream(targets).noneMatch(p -> p == cell)), "相邻至少留一个可用安全格");
			});
		}
		prime(h,"ROCKS",0);
		h.world("落石蓄力增伤", () -> {
			DamageInfo info = DamageInfo.of(10, DamageType.TRUE, Dungeon.hero, Dungeon.hero).addFinalAddModifier(5, "bonus");
			dragon().damage(info);
			h.check(dragon().HP == 370 && info.getDamage() == 15, "含最终加数的承伤翻倍，原出伤包不变");
		});
		advance(h, 1);
		h.saveAndReload();
		h.frames(12);
		h.screenshot("rockfall");
		h.check(h.get(() -> marks() > 0 && count("points") == 10), "蓄力中读档保留预警及落点");
		int[] targets = h.get(() -> Reflect.get(dragon(),"points"));
		h.setTerrain(targets[1], Terrain.WALL);
		h.setTerrain(targets[2], Terrain.MINE_BOULDER);
		advance(h, 2);
		h.check(h.get(() -> Dungeon.hero.buff(Paralysis.class) != null || h.gameLogContains("麻痹")), "落石施加麻痹");
		h.check(h.get(() -> Dungeon.level.passable[targets[0]] && Dungeon.level.passable[targets[1]]
				&& Dungeon.level.passable[targets[2]] && Arrays.stream(targets).anyMatch(p -> Dungeon.level.map[p] == Terrain.MINE_BOULDER)),
				"落石破坏旧墙与旧岩，不埋住玩家，新岩可作为飞石");
		h.screenshot("after-rockfall");
		h.detach(Dungeon.hero, Paralysis.class);
		h.world("复位飞石场地", () -> {
			removeCore(4);
			if (dragon().pos != c) dragon().move(c, false);
			dragon().sprite.place(c);
		});
		h.fillTerrain(c % w - 6, c / w - 6, c % w + 6, c / w + 6, Terrain.EMPTY);
		move(h,c+2*w);
		for (int offset : new int[]{3*w,w*2+1,w*2-1}) h.setTerrain(c+offset,Terrain.MINE_BOULDER);
		for (int i = 0; i < 4; i++) {
			prime(h,"THROW",i);
			int n = 1 + Math.min(i, 2);
			h.check(h.get(() -> count("points") == n), "可用岩石充足时投掷 " + n + " 块");
		}
		int[] rocks = h.get(() -> Reflect.get(dragon(),"points"));
		advance(h,1);
		h.world("飞石实物与混乱", () -> {
			for (int rock:rocks) h.check(Dungeon.level.map[rock] != Terrain.MINE_BOULDER,"飞石已从地图移除");
			h.check(Dungeon.hero.buff(Blindness.class) != null && Dungeon.hero.buff(Vertigo.class) != null, "四核致盲、混乱");
			removeCore(1);
			Buff.detach(Dungeon.hero, Blindness.class);
			Buff.detach(Dungeon.hero, Vertigo.class);
		});
		h.setTerrain(c+3*w,Terrain.MINE_BOULDER);
		prime(h,"THROW",0);
		advance(h, 1);
		h.world("三核只致盲，两核延长攻击距离", () -> {
			h.check(Dungeon.hero.buff(Blindness.class) != null && Dungeon.hero.buff(Vertigo.class) == null, "三核没有混乱");
			removeCore(1);
			h.check((boolean)Reflect.call(dragon(),"canAttack",new Class[]{Char.class},Dungeon.hero), "两核能攻击两格外");
			removeCore(1);
			h.check(!(boolean)Reflect.call(dragon(),"canAttack",new Class[]{Char.class},Dungeon.hero), "一核不能攻击两格外");
		});
	}
}
