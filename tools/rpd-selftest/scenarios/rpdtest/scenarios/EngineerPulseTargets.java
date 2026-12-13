package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerRules;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ArmoredStatue;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CausticSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalGuardian;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalWisp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM200;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM201;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Golem;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.DM175;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Slime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.stats.DM100H;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Embers;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong.Enthralled;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GuardianTrap;
import com.watabou.utils.Random;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerPulseTargets implements Scenario {

	@Override
	public String describe() {
		return "沉沦名单与水晶守卫的特殊免疫、恢复和存档";
	}

	private static void pulse(Mob target) {
		for (int k = 0; k < 100; k++) {
			Random.pushGenerator(65537L * k);
			float roll = Random.Float();
			Random.popGenerator();
			if (roll >= 0.10f) continue;
			Random.pushGenerator(65537L * k);
			try {
				EngineerRules.applyPulse(Dungeon.hero, target, 0);
			} finally {
				Random.popGenerator();
			}
			return;
		}
		throw new AssertionError("未找到命中概率区间的种子");
	}

	private static int embers(int cell) {
		if (Dungeon.level.heaps.get(cell) == null) return 0;
		return Dungeon.level.heaps.get(cell).items.stream()
				.filter(i -> i instanceof Embers).mapToInt(i -> i.quantity()).sum();
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		int cell = h.heroPos() + 2;
		CrystalGuardian guardian = h.spawn(new CrystalGuardian(), cell);
		h.world("骇客的沉沦范围", () -> {
			Dungeon.hero.subClass = HeroSubClasses.HACKER;
			for (Mob mob : new Mob[]{new DM100(), new DM200(), new DM201(), new DM175(), new DM100H(),
					new Golem(), new Statue(), new GuardianTrap.Guardian(), new Elemental.FireElemental(),
					new Elemental.FrostElemental(), new Elemental.ShockElemental(), new Elemental.ChaosElemental(),
					new Elemental.NewbornFireElemental(), guardian, new CrystalWisp(), new Slime()}) {
				h.check(EngineerRules.canEnthrall(Dungeon.hero, mob), "允许沉沦 " + mob.getClass().getSimpleName());
			}
			for (Mob mob : new Mob[]{new DM300(), new ArmoredStatue(), new CausticSlime(), new Rat()}) {
				h.check(!EngineerRules.canEnthrall(Dungeon.hero, mob), "排除 " + mob.getClass().getSimpleName());
			}
			h.check(guardian.isImmune(Enthralled.class), "普通魅惑不能绕过小头目免疫");
			pulse(guardian);
			h.check(guardian.alignment == Char.Alignment.ALLY && !guardian.buffs(Enthralled.class).isEmpty(),
					"骇客成功沉沦水晶守卫");
			guardian.HP = 0;
			h.check(guardian.isAlive() && guardian.recovering() && !guardian.buffs(Enthralled.class).isEmpty(),
					"水晶守卫进入恢复状态时保留沉沦");
		});
		int ritual = h.heroPos() - 2;
		Elemental.NewbornFireElemental fire = h.spawn(new Elemental.NewbornFireElemental(), ritual);
		h.world("新生火元素沉沦后结算任务", () -> {
			h.check(fire.isImmune(Enthralled.class), "普通魅惑仍受新生火元素免疫限制");
			pulse(fire);
			h.check(fire.alignment == Char.Alignment.ALLY && embers(ritual) == 1, "转为友军时掉落一份余烬");
		});
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.level.findMob(cell).alignment == Char.Alignment.ALLY
				&& !Dungeon.level.findMob(cell).buffs(Enthralled.class).isEmpty()), "恢复中的水晶守卫读档后仍为友方");
		h.world("任务物品不重复掉落", () -> {
			Mob ally = Dungeon.level.findMob(ritual);
			h.check(ally.alignment == Char.Alignment.ALLY && embers(ritual) == 1, "新生火元素与余烬读档保留");
			ally.die(Dungeon.hero);
			h.check(embers(ritual) == 1, "友军死亡不重复发放余烬");
		});
		Elemental.NewbornFireElemental foe = h.spawn(new Elemental.NewbornFireElemental(), ritual - 1);
		h.world("未沉沦时的任务掉落", () -> {
			foe.die(Dungeon.hero);
			h.check(embers(ritual - 1) == 1, "直接击杀仍然发放余烬");
		});
	}
}
