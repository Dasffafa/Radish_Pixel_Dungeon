package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidOakSage;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Shuriken;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class OakTiming implements Scenario {
	public String describe() { return "橡木智者和狂怒之戒的攻速作用于短弓和投武，近战与零耗时不重复结算"; }

	private static void check(H h, String label, float actual, float expected) {
		h.check(Math.abs(actual - expected) < 0.001f, label + "，实际 " + actual + "，期望 " + expected);
	}

	private static void timed(H h, String label, float expected, Runnable action) {
		float start = h.get(() -> Dungeon.hero.time);
		action.run();
		check(h, label, h.get(() -> Dungeon.hero.time) - start, expected);
	}

	private static SpiritBow bow(H h) {
		return h.get(() -> Dungeon.hero.belongings.getItem(SpiritBow.class));
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		int melee = Arena.c(11, 10), ranged = Arena.c(10, 6);
		Arena.dummy(h, melee);
		Arena.dummy(h, ranged);
		h.world("德鲁伊和 +1 狂怒之戒", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.DRUID;
			Talent.initSubclassTalents(hero);
			hero.STR = 20;
			Reflect.set(hero, "attackSkill", Char.INFINITE_ACCURACY);
			RingOfFuror ring = new RingOfFuror();
			ring.level(1);
			ring.identify();
			hero.belongings.ring = ring;
			ring.activate(hero);
		});
		float normal = 1f / 1.4f, faster = normal / 1.25f;
		timed(h, "仅狂怒短弓", normal, () -> h.useOn(bow(h), SpiritBow.AC_SHOOT, ranged));
		h.spawn(new DruidOakSage(), Arena.c(9, 11));
		h.rest(1);
		h.require(h.get(() -> Dungeon.hero.buff(Haste.class) != null
				&& Dungeon.hero.buff(DruidOakSage.OakAura.class) != null), "智者相邻，极速和光环均已生效");
		timed(h, "光环内短弓", faster, () -> h.useOn(bow(h), SpiritBow.AC_SHOOT, ranged));
		timed(h, "手套近战", faster * 0.5f, () -> h.tap(melee));
		ThrowingStone stone = h.give(new ThrowingStone());
		timed(h, "光环内投石", faster, () -> h.throwAt(stone, ranged));
		h.saveAndReload();
		h.require(h.get(() -> Dungeon.hero.buff(DruidOakSage.OakAura.class) != null), "重读后光环仍在");
		timed(h, "重读后短弓", faster, () -> h.useOn(bow(h), SpiritBow.AC_SHOOT, ranged));
		h.world("另一种弓箭和无耗时动作", () -> {
			Hero hero = Dungeon.hero;
			SpiritBow bow = hero.belongings.getItem(SpiritBow.class);
			check(h, "另一种灵能箭", bow.altknockArrow().castDelay(hero, ranged), faster);
			bow.sniperSpecial = true;
			bow.augment = Weapon.Augment.NONE;
			check(h, "瞬发狙击", bow.knockArrow().castDelay(hero, ranged), 0f);
			bow.sniperSpecial = false;
			hero.justMoved = true;
			check(h, "移动后手里剑", new Shuriken().castDelay(hero, ranged), 0f);
			hero.justMoved = false;
			RegionBossSupport.find(DruidOakSage.class).banish();
		});
		h.rest(2);
		h.check(h.get(() -> Dungeon.hero.buff(DruidOakSage.OakAura.class) == null), "光环到期");
		timed(h, "光环消失后短弓", normal, () -> h.useOn(bow(h), SpiritBow.AC_SHOOT, ranged));
	}
}
