package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.ParalyticDart;
import java.util.Arrays;
import java.util.HashSet;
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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.moonlight.FatedDraw.FatedDrawTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.*;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.watabou.utils.Random;
import rpdtest.H;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import rpdtest.Reflect;
import rpdtest.Scenario;
import static rpdtest.scenarios.RegionBossSupport.*;

public class DragonPowers implements Scenario {
	public String describe() { return "巨龙的苏醒击退、护盾周期、落石数量与伤害、投石与近战强化"; }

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
			if (skill.equals("BREATH") || skill.equals("ROCKS")) {
				h.check((int)Reflect.get(d, "windup") == 2, skill + " 新发起的蓄力为两回合");
			}
		});
		h.frames(5);
	}

	private static int count(String field) {
		return ((int[]) Reflect.get(dragon(), field)).length;
	}

	private static void removeCore(int n) {
		for (int i = 0; i < n; i++) find(DragonCore.class).banish();
	}

	private static void checkRockDamage(H h, Object rocks, int cores, int max) {
		CaveDragon d = dragon();
		h.require(d.cores() == cores && Dungeon.hero.belongings.armor == null, "无甲承受 " + cores + " 核落石");
		// 固定同一落点和最大掷点，单独结算一次，避免麻痹跳过的回合混入普攻伤害。
		Reflect.set(d, "points", new int[]{Dungeon.hero.pos});
		Reflect.set(d, "area", new int[]{Dungeon.hero.pos});
		Buff.affect(Dungeon.hero, FatedDrawTracker.class).activate(Dungeon.hero);
		int before = Dungeon.hero.HP;
		try {
			Reflect.call(d, "release", new Class[]{rocks.getClass()}, rocks);
			h.check(before - Dungeon.hero.HP == max && Dungeon.hero.buff(Paralysis.class) != null,
					cores + " 核时普通落石最大伤害 " + max + " 并麻痹，实测 " + (before - Dungeon.hero.HP));
		} finally {
			Buff.detach(Dungeon.hero, FatedDrawTracker.class);
			Buff.detach(Dungeon.hero, Paralysis.class);
		}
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
				int[] xs = Arrays.stream(targets).map(t -> t % w).sorted().toArray();
				int[] ys = Arrays.stream(targets).map(t -> t / w).sorted().toArray();
				h.check(xs[n-1] - xs[0] < 5 && ys[n-1] - ys[0] < 5
						&& Arrays.stream(targets).allMatch(t -> Dungeon.level.distance(t, Dungeon.hero.pos) <= 2),
						"场地足够时落石集中在瞄准位置周围的 5×5 内");
				h.check(Arrays.stream(PathFinder.NEIGHBOURS8).map(o -> Dungeon.hero.pos+o)
						.anyMatch(cell -> Dungeon.level.passable[cell] && Actor.findChar(cell) == null
								&& Arrays.stream(targets).noneMatch(p -> p == cell)), "相邻至少留一个可用安全格");
			});
		}
		prime(h,"ROCKS",0);
		h.world("落石蓄力增伤", () -> {
			DamageInfo info = DamageInfo.of(10, DamageType.TRUE, Dungeon.hero, Dungeon.hero).addFinalAddModifier(5, "bonus");
			new ParalyticDart().proc(Dungeon.hero, dragon(), 1);
			h.check(dragon().paralysed == 0 && dragon().buff(Paralysis.class) == null, "麻痹飞镖不能延长落石破绽");
			h.check(dragon().description().contains("33%") && dragon().description().contains("75"), "八核时说明显示破绽和当前阈值");
			h.check(dragon().finalMultiply(15, info) == 1.33f && dragon().onAllCalculationFinished(124, info) == 84,
					"落石易伤增加 33%，八核满额区间仍为 75，超出的 49 点折为 9 点");
			dragon().damage(info);
			h.check(dragon().HP == 380 && info.getDamage() == 15, "含最终加数的 15 点承伤增加到 20，原出伤包不变");
			hit(dragon(), 60);
			h.check(dragon().HP == 303, "先把 60 放大到 80，超出 75 的部分按三角数折为 2");
		});
		advance(h, 1);
		h.saveAndReload();
		h.frames(12);
		h.screenshot("rockfall");
		h.check(h.get(() -> marks() > 0 && count("points") == 10 && pending(dragon()).equals("ROCKS")
				&& (int)Reflect.get(dragon(), "windup") == 1), "落石第一回合后读档保留预警、落点和剩余的一回合");
		int[] targets = h.get(() -> Reflect.get(dragon(),"points"));
		Object rain = h.get(() -> Reflect.get(dragon(), "pending"));
		h.setTerrain(targets[1], Terrain.WALL);
		h.setTerrain(targets[2], Terrain.MINE_BOULDER);
		h.frames(6);
		h.screenshot("rockfall-wall");
		h.world("遮蔽岩壁后的落石", () -> {
			Buff.prolong(Dungeon.hero, Blindness.class, 4f);
			Dungeon.observe();
		});
		h.frames(6);
		h.check(h.get(() -> {
			java.util.List<Gizmo> effects = Reflect.get(Reflect.get(Game.scene(), "overFogEffects"), "members");
			long hidden = Arrays.stream(targets).filter(cell -> !Dungeon.level.heroFOV[cell] || Dungeon.level.solid[cell]).count();
			return hidden > 0 && hidden == effects.stream().filter(e -> e instanceof TargetedCell && e.alive && e.visible).count();
		}), "视野外的落石警示不缺格");
		h.screenshot("rockfall-blind");
		h.world("解除失明", () -> {
			Buff.detach(Dungeon.hero, Blindness.class);
			Dungeon.observe();
		});
		advance(h, 1);
		h.check(h.get(() -> Dungeon.hero.buff(Paralysis.class) != null || h.gameLogContains("麻痹")), "落石施加麻痹");
		h.check(h.get(() -> Dungeon.level.passable[targets[0]] && Dungeon.level.map[targets[1]] == Terrain.MINE_BOULDER
				&& Dungeon.level.passable[targets[2]] && Arrays.stream(targets).anyMatch(p -> Dungeon.level.map[p] == Terrain.MINE_BOULDER)),
				"落石替换旧墙、砸碎旧岩，不埋住玩家，新岩可作为飞石");
		h.check(h.get(() -> !dragon().description().contains("33%")
				&& dragon().finalMultiply(10, DamageInfo.of(10, DamageType.TRUE, Dungeon.hero, Dungeon.hero)) == 1f),
				"落石结束即收回额外的 33% 伤害");
		h.screenshot("after-rockfall");
		h.detach(Dungeon.hero, Paralysis.class);
		h.world("普通落石在八核起强化", () -> {
			Reflect.call(dragon(), "interruptSkill", new Class[0]);
			checkRockDamage(h, rain, 8, 36);
			removeCore(1);
			checkRockDamage(h, rain, 7, 24);
		});
		h.world("复位飞石场地", () -> {
			removeCore(3);
			if (dragon().pos != c) dragon().move(c, false);
			// 复位不是实战追击，不让额外落石改变待测飞石的弹道。
			Buff.detach(dragon(), CaveDragon.StepRocks.class);
			dragon().sprite.place(c);
		});
		h.fillTerrain(c % w - 6, c / w - 6, c % w + 6, c / w + 6, Terrain.EMPTY);
		move(h,c+2*w);
		for (int offset : new int[]{5*w,5*w+3,5*w-3}) h.setTerrain(c+offset,Terrain.MINE_BOULDER);
		for (int i = 0; i < 4; i++) {
			prime(h,"THROW",i);
			int n = 1 + Math.min(i, 2);
			h.check(h.get(() -> count("points") == n), "可用岩石充足时投掷 " + n + " 块");
		}
		int[] rocks = h.get(() -> Reflect.get(dragon(),"points"));
		int[] paths = h.get(() -> Reflect.get(dragon(),"area"));
		h.world("三条飞石路径", () -> {
			HashSet<Integer> expected = new HashSet<>();
			for (int source : rocks) {
				Ballistica ray = new Ballistica(source, Dungeon.hero.pos, Ballistica.PROJECTILE);
				expected.addAll(ray.subPath(0,ray.dist));
			}
			h.check(expected.size() > 4 && paths.length == expected.size() && Arrays.stream(paths).allMatch(expected::remove),
					"实际岩石起点到目标均有预警，交会点只标一次");
			Reflect.set(dragon(), "area", new int[]{Dungeon.hero.pos});
		});
		h.saveAndReload();
		h.frames(5);
		h.check(h.get(() -> Arrays.equals(paths,(int[])Reflect.get(dragon(),"area"))
				&& marks() >= Arrays.stream(paths).filter(p -> Dungeon.level.heroFOV[p]).count()), "只存单一落点的旧档重建整条预警");
		h.screenshot("throw-paths");
		move(h,c+3*w);
		advance(h,1);
		h.world("飞石实物与混乱", () -> {
			for (int rock:rocks) h.check(Dungeon.level.map[rock] != Terrain.MINE_BOULDER,"飞石已从地图移除");
			h.check(Dungeon.hero.buff(Blindness.class) != null && Dungeon.hero.buff(Vertigo.class) != null,
					"移到途中会拦截飞石并受到四核致盲、混乱");
			removeCore(1);
			Buff.detach(Dungeon.hero, Blindness.class);
			Buff.detach(Dungeon.hero, Vertigo.class);
		});
		move(h,c+2*w);
		h.setTerrain(c+3*w,Terrain.MINE_BOULDER);
		prime(h,"THROW",0);
		advance(h, 1);
		h.world("三核只致盲，两核延长攻击距离", () -> {
			h.check(Dungeon.hero.buff(Blindness.class) != null && Dungeon.hero.buff(Vertigo.class) == null, "三核只致盲 " + dragon().cores() + "/" + Dungeon.hero.buff(Blindness.class) + "/" + Dungeon.hero.buff(Vertigo.class));
			removeCore(1);
			h.check((boolean)Reflect.call(dragon(),"canAttack",new Class[]{Char.class},Dungeon.hero), "两核能攻击两格外");
			removeCore(1);
			h.check(!(boolean)Reflect.call(dragon(),"canAttack",new Class[]{Char.class},Dungeon.hero), "一核不能攻击两格外");
		});
		prime(h, "ROCKS", 0);
		h.world("用已有落点模拟旧版还剩三回合的陨石", () -> {
			Object skill = Reflect.get(dragon(), "pending");
			Object meteors = Arrays.stream(skill.getClass().getEnumConstants())
					.filter(s -> s.toString().equals("METEORS")).findFirst().orElseThrow();
			Reflect.set(dragon(), "pending", meteors);
			Reflect.set(dragon(), "windup", 3);
		});
		h.saveAndReload();
		h.world("核对旧陨石蓄力与一核承伤", () -> {
			CaveDragon d = dragon();
			h.require(d.cores() == 1 && pending(d).equals("METEORS") && (int)Reflect.get(d, "windup") == 3,
					"读档没有缩短旧陨石的剩余时间");
			Buff.detach(d, Barrier.class);
			d.HP = d.HT;
			hit(d, 100);
			h.check(d.finalMultiply(100, DamageInfo.physicalNoArmor(100, Dungeon.hero)) == 1.33f
					&& d.HT - d.HP == 85, "旧陨石也按 1.33 倍后再折算，一核满额区间仍为 75");
		});
		advance(h, 2);
		h.check(h.get(() -> pending(dragon()).equals("METEORS") && (int)Reflect.get(dragon(), "windup") == 1),
				"旧陨石经过两回合仍可避让");
		advance(h, 1);
		h.check(h.get(() -> pending(dragon()).equals("null")
				&& dragon().finalMultiply(10, DamageInfo.physicalNoArmor(10, Dungeon.hero)) == 1f),
				"旧陨石在原定第三回合结束，破绽随之消失");
	}
}
