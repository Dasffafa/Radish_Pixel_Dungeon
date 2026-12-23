package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WheelchairCrashBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.InversionBeta;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RottenLance;
import com.watabou.utils.Random;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Scenario;

public class RotwoodRelease implements Scenario {
	public String describe() { return "朽木长枪解除后可立即移动，其他来源的定身仍保留"; }
	private int[] protection(Hero hero) {
		int[] rolls = new int[32];
		Random.pushGenerator(4536);
		try {
			for (int i = 0; i < rolls.length; i += 2) {
				rolls[i] = hero.drRoll();
				rolls[i+1] = InversionBeta.betaHP(hero);
			}
		} finally {
			Random.popGenerator();
		}
		return rolls;
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.ROGUE);
		int origin = Dungeon.hero.pos;
		h.setTerrain(origin, Terrain.GRASS);
		RottenLance weapon = new RottenLance();
		h.world("装备长枪", () -> {
			weapon.identify();
			Dungeon.hero.STR = 15;
			Dungeon.hero.belongings.setWeapon(weapon);
		});
		h.use(weapon, "WS");
		h.waitReady();
		h.rest(2);
		h.check(h.get(() -> Dungeon.hero.rooted && Dungeon.hero.buff(RottenLance.Root.class) != null
				&& Dungeon.hero.buff(Roots.class) == null && weapon.reachFactor(Dungeon.hero) == 3), "扎根期间不能移动");
		h.saveAndReload();
		Hero hero = Dungeon.hero;
		RottenLance lance = (RottenLance) hero.belongings.weapon;
		h.check(hero.rooted && lance.reachFactor(hero) == 3, "读档保留扎根");
		h.useAndWait(lance, "WS");
		h.check(!hero.rooted && hero.buff(Roots.class) == null && lance.reachFactor(hero) == 2, "主动解除不追加缠绕");
		h.tap(origin + 1);
		h.check(hero.pos == origin + 1, "解除后的下一次操作可以移动");
		h.world("外部定身独立解除", () -> {
			Buff.affect(hero, RottenLance.Root.class);
			hero.talents.get(0).put(Talent.HOLD_FAST, 2);
			h.require(hero.hasTalent(Talent.HOLD_FAST), "不动如山生效");
			int[] rooted = protection(hero);
			Buff.affect(hero, Roots.class, 3f);
			h.check(java.util.Arrays.equals(rooted, protection(hero)), "仅武器扎根也享受完整的不动如山和转化物防御");
			Buff.detach(hero, RottenLance.Root.class);
			h.check(hero.rooted && hero.buff(Roots.class) != null && hero.buff(Roots.class).cooldown() <= 3,
					"解除武器不会清除或延长外部缠绕");
			Buff.affect(hero, RottenLance.Root.class);
			Buff.detach(hero, Roots.class);
			h.check(hero.rooted, "外部缠绕结束时武器仍然扎根");
			Buff.affect(hero, WheelchairCrashBuff.class, 2f);
			Buff.detach(hero, RottenLance.Root.class);
			h.check(hero.rooted, "解除武器时翻车仍生效");
			Buff.detach(hero, WheelchairCrashBuff.class);
			h.check(!hero.rooted, "最后一个来源解除才能移动");
			Buff.affect(hero, RottenLance.Root.class);
			Buff.affect(hero, Burning.class).reignite(hero);
		});
		h.rest(1);
		h.check(!hero.rooted && hero.buff(RottenLance.Root.class) == null && hero.buff(Roots.class) == null,
				"烧断根系时不追加缠绕");
	}
}
