package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.HellFiend;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.OversizedCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.RottingCorpse;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.SewerRabbit;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.WoodSpirit;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Wyvern;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.HighGrass;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class RegionalTraits implements Scenario {
	@Override public String describe() {
		return "食人兔保底、腐尸按实际掉血爆发、巨蟹隔墙、木灵视野、飞龙警觉、恶鬼护盾与存读档";
	}

	private static boolean primed(SewerRabbit rabbit) {
		return rabbit.description().contains(Messages.get(rabbit, "ready"));
	}

	private static int guards(HellFiend fiend) {
		return Reflect.get(fiend, "guards");
	}

	private static boolean canReach(OversizedCrab crab) {
		return Reflect.call(crab, "canAttack", new Class<?>[]{Char.class}, Dungeon.hero);
	}

	private static void trample(int cell, int terrain) {
		Level.set(cell, terrain);
		HighGrass.trample(Dungeon.level, cell);
	}

	@Override public void run(H h) {
		Arena.start(h);
		SewerRabbit rabbit = h.spawn(new SewerRabbit(), Arena.c(8, 7));
		Rat bait = Arena.dummy(h, Arena.c(9, 7));
		RottingCorpse corpse = h.spawn(new RottingCorpse(), Arena.c(14, 12));
		Rat near = Arena.dummy(h, Arena.c(13, 11));
		Rat far = Arena.dummy(h, Arena.c(14, 14));
		WoodSpirit spirit = h.spawn(new WoodSpirit(), Arena.c(4, 5));
		HellFiend fiend = h.spawn(new HellFiend(), Arena.c(16, 6));
		Wyvern wyvern = h.spawn(new Wyvern(), Arena.c(7, 9));
		OversizedCrab crab = h.spawn(new OversizedCrab(), Arena.c(12, 10));

		h.world("保底直到下一次命中，生命阈值不计护盾", () -> {
			for (Mob m : Dungeon.level.mobs) m.state = m.PASSIVE;
			for (int i = 0; i < 16 && !primed(rabbit); i++) {
				rabbit.attack(bait, 1f, 0f, Char.INFINITE_ACCURACY);
			}
			h.check(primed(rabbit) && rabbit.damageRoll() == 7, "低点命中后保底");
			bait.defenseSkill = Char.INFINITE_EVASION;
			h.check(!rabbit.attack(bait) && primed(rabbit), "闪避不消耗保底");
			bait.defenseSkill = 0;
			h.check(corpse.maxLvl == 10 && corpse.EXP == 4, "腐尸经验上限与狗、哥布林一致，每只仍给 4 点基础经验");
			corpse.maxLvl = 8; // 模拟旧档已经生成在楼层上的腐尸。
			Buff.affect(corpse, Barrier.class).setShield(5);
			corpse.damage(DamageInfo.physicalNoArmor(19, bait));
			h.check(corpse.HP == 16 && near.HP == 500, "护盾免去 5 点，损血不足 15 点");
			fiend.damage(DamageInfo.trueDamage(0));
			for (int i = 0; i < 2; i++) fiend.damage(DamageInfo.trueDamage(50));
			h.check(fiend.HP == 20 && guards(fiend) == 2, "零伤害不消耗抵挡，致命伤害也能挡下");
			Wyvern.AiState oldState = wyvern.state;
			wyvern.state = wyvern.SLEEPING;
			h.check(wyvern.defenseSkill(Dungeon.hero) == 0, "睡眠时不闪避");
			wyvern.state = wyvern.HUNTING;
			h.check(wyvern.defenseSkill(Dungeon.hero) == 15, "醒来恢复警觉");
			wyvern.state = oldState;
			h.check(wyvern.flying && !wyvern.surprisedBy(Dungeon.hero), "飞龙警觉");
			h.check(canReach(crab), "巨钳够到两格");
			Level.set(Arena.c(11, 10), Terrain.WALL);
			h.check(!canReach(crab), "巨钳不能穿墙");
			Level.set(Arena.c(11, 10), Terrain.EMPTY);
			int oldPos = far.pos;
			far.pos = Arena.c(11, 10);
			h.check(!canReach(crab), "巨钳不能穿过其他生物");
			far.pos = oldPos;
			h.check(canReach(crab), "挡路的生物离开后能再次够到");
			spirit.HP = 80;
			trample(Arena.c(5, 5), Terrain.HIGH_GRASS);
			h.check(spirit.HP == 90 && spirit.baseStats()[0].equals("5-13"), "木灵看到踩草，回复并成长");
			Level.set(Arena.c(5, 5), Terrain.WALL);
			trample(Arena.c(6, 5), Terrain.HIGH_GRASS);
			trample(Arena.c(3, 5), Terrain.FURROWED_GRASS);
			h.check(spirit.HP == 90 && spirit.baseStats()[0].equals("5-13"), "隔墙与矮草不触发");
		});
		h.saveAndReload();
		h.world("位置重查，继续跨档累计", () -> {
			SewerRabbit restored = (SewerRabbit) Actor.findChar(rabbit.pos);
			h.check(primed(restored) && restored.damageRoll() == 7, "读档保留保底");
			restored.attack(Actor.findChar(bait.pos), 1f, 0f, Char.INFINITE_ACCURACY);
			h.check(!primed(restored), "命中后重置");
			RottingCorpse body = (RottingCorpse) Actor.findChar(corpse.pos);
			h.check(body.maxLvl == 10 && body.EXP == 4, "读回旧档腐尸的经验上限");
			body.damage(DamageInfo.trueDamage(1));
			Char victim = Actor.findChar(near.pos);
			h.check(victim.HP == 498 && victim.buff(Vulnerable.class) != null
					&& victim.buff(Vulnerable.class).cooldown() == 2f, "读档后累计到 15，斜角受伤易伤两回合");
			h.check(Actor.findChar(far.pos).HP == 500, "两格外不受影响");
			WoodSpirit tree = (WoodSpirit) Actor.findChar(spirit.pos);
			h.check(tree.HP == 90 && tree.baseStats()[0].equals("5-13"), "读档保留成长");
			HellFiend demon = (HellFiend) Actor.findChar(fiend.pos);
			for (int i = 0; i < 2; i++) demon.damage(DamageInfo.trueDamage(50));
			h.check(demon.HP == 20 && guards(demon) == 0, "剩下两次抵挡");
			demon.damage(DamageInfo.trueDamage(7));
			h.check(demon.HP == 13, "第五次伤害照常扣血");
		});
		RottingCorpse fresh = h.spawn(new RottingCorpse(), Arena.c(9, 15));
		Rat adjacent = Arena.dummy(h, Arena.c(9, 16));
		h.world("一次伤害越过两道阈值", () -> {
			fresh.damage(DamageInfo.trueDamage(500));
			h.check(!fresh.isAlive() && adjacent.HP == 496 && adjacent.buff(Vulnerable.class) != null,
					"一次致命伤只爆发两次，周围掉血 " + (500 - adjacent.HP));
		});
	}
}
