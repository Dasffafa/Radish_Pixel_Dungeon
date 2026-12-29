package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.DeadKnight;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import rpdtest.H;
import rpdtest.Scenario;

import static rpdtest.scenarios.Arena.c;

public class ExecutorImp implements Scenario {
	public String describe() { return "恶魔之力·执行者靠近流血者、保留收尾伤害和存读"; }

	public static class Target extends Rat {
		{ HP = HT = 800; state = PASSIVE; }
		boolean evade;
		@Override public int defenseSkill(Char ch) { return evade ? INFINITE_EVASION : 0; }
		@Override public int drRoll() { return 0; }
	}

	private int stored() {
		DeadKnight.Sentence buff = Dungeon.hero.buff(DeadKnight.Sentence.class);
		return buff == null ? 0 : Integer.parseInt(buff.iconTextDisplay());
	}

	private void kill(H h, int exp, int rank, int expected) {
		Target foe = h.spawn(new Target(), c(exp == 1 ? 12 : 11, 10));
		h.world("亲手收尾 " + exp, () -> {
			Hero hero = Dungeon.hero;
			hero.talents.get(3).put(Talent.LINGERING_SENTENCE, rank);
			foe.EXP = exp;
			foe.HP = 1;
			if (exp == 1) hero.shoot(foe, new ThrowingKnife());
			else hero.attack(foe, 0f, 30f, Float.POSITIVE_INFINITY);
			h.check(!foe.isAlive() && stored() == expected, "余刑 +" + rank + " 基础经验 " + exp + " 保留 " + expected);
		});
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.RECTOR);
		Rat one = Arena.dummy(h, c(14, 10));
		Rat two = Arena.dummy(h, c(14, 11));
		h.world("转职执行者", () -> {
			Hero hero = Dungeon.hero;
			hero.lvl = 30;
			hero.subClass = HeroSubClasses.DEAD_KNIGHT;
			hero.powerOfImp = true;
			Talent.initSubclassTalents(hero);
			Talent.initT4Talents(hero);
			h.check(hero.talentPointsAvailable(4) == 12 && hero.talents.get(3).containsKey(Talent.BLOOD_PURSUIT)
					&& hero.talents.get(3).containsKey(Talent.LINGERING_SENTENCE), "四阶专属补齐，满级可投12点");
			hero.belongings.weapon = new Dagger();
			Buff.affect(one, Bleeding.class).set(12);
			Buff.affect(two, Bleeding.class).set(12);
			float interval = hero.attackDelay();
			for (int rank = 1; rank <= 4; rank++) {
				hero.talents.get(3).put(Talent.BLOOD_PURSUIT, rank);
				h.check(Math.abs(DeadKnight.pursuitSpeed(hero, hero.pos, c(11, 10)) - (1 + 0.15f * rank)) < 0.001f,
						"追血 +" + rank + " 接近两个流血敌人只加速一次");
			}
			h.check(hero.attackDelay() == interval && DeadKnight.pursuitSpeed(hero, hero.pos, c(9, 10)) == 1,
					"攻击和走远不加速");
			Dungeon.level.heroFOV[one.pos] = Dungeon.level.heroFOV[two.pos] = false;
			h.check(DeadKnight.pursuitSpeed(hero, hero.pos, c(11, 10)) == 1, "不能追踪视野外的流血敌人");
			Dungeon.observe();
			one.invisible++;
			two.alignment = Char.Alignment.ALLY;
			h.check(DeadKnight.pursuitSpeed(hero, hero.pos, c(11, 10)) == 1, "隐身敌人和友军流血都不加速");
			one.invisible--;
			two.alignment = Char.Alignment.ENEMY;
		});
		float t = h.now();
		h.tap(c(11, 10));
		h.check(h.heroPos() == c(11, 10) && Math.abs(h.now() - t - 0.625f) < 0.001f, "实际向流血敌人迈一步耗时0.625");
		t = h.now();
		h.tap(c(10, 10));
		h.check(Math.abs(h.now() - t - 1) < 0.001f, "反方向一步恢复正常耗时");
		h.world("群伤清场", () -> {
			Hero hero = Dungeon.hero;
			hero.talents.get(3).put(Talent.LINGERING_SENTENCE, 4);
			hero.rectorDeadKngithDeadMode = true;
			one.HP = two.HP = 1;
			one.EXP = two.EXP = 6;
			one.damage(new DamageInfo(10, DamageType.TRUE, hero, null, hero));
			h.check(!one.isAlive() && !two.isAlive() && stored() == 0, "连锁闪电清场不冒领余刑");
			hero.rectorDeadKngithDeadMode = false;
		});
		kill(h, 12, 4, 0);
		h.world("切到执行模式", () -> Dungeon.hero.rectorDeadKngithDeadMode = true);
		kill(h, 0, 4, 0);
		h.world("启用经验灌注", () -> {
			Dungeon.hero.lvl = 1;
			Dungeon.hero.exp = 0;
			Dungeon.hero.talents.get(2).put(Talent.EXP_IMPOTION, 1);
		});
		kill(h, 5, 1, 2);
		h.check(h.get(() -> Dungeon.hero.exp == 6 && stored() == 2), "实际获得6点灌注经验，余刑仍只按5点基础经验计算");
		h.world("升至经验上限", () -> Dungeon.hero.lvl = 30);
		kill(h, 12, 2, 6);
		kill(h, 1, 3, 6);
		kill(h, 9, 3, 7);
		kill(h, 30, 4, 12);
		h.saveAndReload();
		h.check(h.get(() -> stored() == 12), "余刑读档保留上限12点");
		Target foe = h.spawn(new Target(), c(11, 10));
		h.world("投掷、落空与第一次近战", () -> {
			Hero hero = Dungeon.hero;
			hero.rectorDeadKngithDeadMode = false;
			h.check(hero.shoot(foe, new ThrowingKnife()) && stored() == 12, "正常模式投武命中不消耗余刑");
			DeadKnight.Sentence ready = hero.buff(DeadKnight.Sentence.class);
			h.check(ready.name().contains("余刑") && ready.desc().contains("12"), "余刑状态说明和实值一致");
			foe.evade = true;
			h.check(!hero.attack(foe) && stored() == 12, "近战落空仍保留余刑");
			foe.evade = false;
			int hp = foe.HP;
			hero.attack(foe, 0f, 20f, Float.POSITIVE_INFINITY);
			h.check(hp - foe.HP == 32 && stored() == 0, "近战命中附加12点并清空");
			hp = foe.HP;
			hero.attack(foe, 0f, 20f, Float.POSITIVE_INFINITY);
			h.check(hp - foe.HP == 20, "第二次命中不再附加");
		});
	}
}
