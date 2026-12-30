package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModState;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModType;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.PulseWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TrapHack;
import rpdtest.H;
import rpdtest.Scenario;

public class EngineerHackCost implements Scenario {
	public String describe() { return "纯骇入只需0.3充能和半回合，仍按实际落点判断敌人和陷阱"; }

	private static PulseWand wand() {
		return Dungeon.hero.belongings.getItem(PulseWand.class);
	}

	private static void place(int pos) {
		Level.set(pos, Terrain.TRAP);
		Dungeon.level.setTrap(new AlarmTrap().reveal(), pos);
	}

	private static boolean near(float a, float b) {
		return Math.abs(a - b) < 0.00001f;
	}

	private static void fire(H h, int cell, float cost, float turns, String label) {
		PulseWand wand = h.get(EngineerHackCost::wand);
		float before = h.get(() -> wand.curCharges + wand.partialCharge);
		float time = h.now();
		h.zap(wand, cell);
		float after = h.get(() -> wand.curCharges + wand.partialCharge);
		h.note(label + " 充能 " + before + " → " + after + "，耗时 " + (h.now() - time));
		h.check(near(before - after, cost), label + " 耗能 " + cost);
		h.check(near(h.now() - time, turns), label + " 耗时 " + turns);
	}

	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		int start = h.heroPos(), width = h.get(() -> Dungeon.level.width());
		int a = start + 2, b = a + 1, c = b + 1;
		h.world("布置连续的陷阱，暂停自然充能", () -> {
			place(a);
			place(b);
			place(c);
			PulseWand w = wand();
			w.stopCharging();
			w.curCharges = 0;
			for (float q : new float[]{0.29f, 0.3f, 0.8f, 0.999f}) {
				w.partialCharge = q;
				boolean allowed = q >= 0.3f;
				h.check(w.actions(Dungeon.hero).contains(Wand.AC_ZAP) == allowed, q + " 可用按钮");
				h.check(w.tryToZap(Dungeon.hero, a) == allowed, q + " 可骇入");
				h.check(!w.tryToZap(Dungeon.hero, start - 1), q + " 不可打空地");
			}
			w.cursed = true;
			h.check(!w.tryToZap(Dungeon.hero, a), "诅咒不打折");
			w.cursed = false;
			w.partialCharge = 0;
			w.curCharges = 1;
		});
		fire(h, a, 0.3f, 0.5f, "第一次");
		h.check(h.get(() -> TrapHack.isHacked(Dungeon.level.traps.get(a))
				&& !wand().tryToZap(Dungeon.hero, a)), "已骇入不能再用零头");
		h.check(h.get(() -> "0.7/1".equals(wand().status())), "剩余0.7可见");
		h.saveAndReload();
		h.world("读档后继续", () -> {
			PulseWand w = wand();
			w.stopCharging();
			h.check(w.curCharges == 0 && near(w.partialCharge, 0.7f), "小数充能读档保留");
		});
		if (!h.get(() -> wand().tryToZap(Dungeon.hero, b))) {
			h.check(false, "无法接着骇入第二处");
			return;
		}
		fire(h, b, 0.3f, 0.5f, "第二次");
		fire(h, c, 0.3f, 0.5f, "第三次");
		h.world("余量用尽", () -> {
			PulseWand w = wand();
			h.check(w.curCharges == 0 && near(w.partialCharge, 0.1f)
					&& !w.actions(Dungeon.hero).contains(Wand.AC_ZAP), "剩0.1，不能继续释放");
			w.partialCharge = 0.3f;
			place(a);
		});
		fire(h, a, 0.3f, 0.5f, "恰好0.3");
		h.check(h.get(() -> wand().curCharges == 0 && near(wand().partialCharge, 0)), "不会透支或残留负值");

		Rat rat = h.spawn(new Rat(), b);
		h.affect(rat, Paralysis.class, 30);
		h.world("骇客的混合目标", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.HACKER;
			Talent.initSubclassTalents(hero);
			place(b + width);
			PulseWand w = wand();
			w.partialCharge = 0.8f;
			h.check(!w.tryToZap(hero, b) && !w.tryToZap(hero, b + width)
					&& !w.tryToZap(hero, c), "敌人直击、溅射和沿途拦截均不能靠零头");
			w.curCharges = 1;
			w.partialCharge = 0;
		});
		fire(h, c, 1f, 1f, "命中敌人并骇入");
		h.check(h.get(() -> TrapHack.isHacked(Dungeon.level.traps.get(b + width))), "按拦截位置骇入旁边陷阱");
		h.world("多个陷阱与双牙", () -> {
			Hero hero = Dungeon.hero;
			for (int k = 0; k < 3; k++) hero.upgradeTalent(Talent.WAND_ENGINEERING);
			PulseWand w = wand();
			w.curCharges = 2;
			w.partialCharge = 0;
			ModType mod = ModType.TWIN_FANG;
			ModState.ensure(w).add(mod, mod.life, mod.parts, mod.energy > 0);
			place(start - 2);
			place(start - 3);
		});
		fire(h, start - 2, 0.3f, 0.5f, "多陷阱只计一次");
		h.check(h.get(() -> wand().curCharges == 1 && near(wand().partialCharge, 0.7f)
				&& TrapHack.isHacked(Dungeon.level.traps.get(start - 2))
				&& TrapHack.isHacked(Dungeon.level.traps.get(start - 3))
				&& ModState.find(wand(), ModType.TWIN_FANG).left == ModType.TWIN_FANG.life),
				"双牙不重复施法，剩余1.7");
	}
}
