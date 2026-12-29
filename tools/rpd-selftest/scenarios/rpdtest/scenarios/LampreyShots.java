package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Lamprey;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.HeavyBoomerang;

import java.util.ArrayList;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.advance;

public class LampreyShots implements Scenario {
	public String describe() { return "汲能回旋镖去程、返程和充能对象"; }

	private static HuntressHits.Target target(H h, int cell) {
		HuntressHits.Target rat = new HuntressHits.Target();
		rat.HP = rat.HT = 1;
		rat.state = rat.PASSIVE;
		return h.spawn(rat, cell);
	}

	private static void empty(Wand wand) {
		wand.curCharges = 0;
		wand.partialCharge = 0;
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.MAGE);
		MagesStaff staff = h.get(() -> Dungeon.hero.belongings.getItem(MagesStaff.class));
		HeavyBoomerang boom = h.give(new HeavyBoomerang());
		int origin = h.heroPos();
		HuntressHits.Target out = target(h, Arena.c(14, 10));
		h.world("只携带魔杖", () -> {
			Dungeon.hero.STR = 30;
			Reflect.set(Dungeon.hero, "attackSkill", Char.INFINITE_ACCURACY);
			boom.enchant(new Lamprey());
			empty(staff.wand);
			h.require(Dungeon.hero.belongings.getItem(Wand.class) == null, "没有独立法杖");
		});
		h.throwAt(boom, out.pos);
		h.world("去程检查", () -> {
			h.require(!out.isAlive(), "去程击杀");
			h.check(staff.wand.curCharges == 1, "去程超额伤害给灌注在魔杖中的法杖充一次能");
			h.require(Dungeon.hero.buff(HeavyBoomerang.CircleBack.class) != null, "回旋镖仍在飞行");
		});
		h.placeHero(Arena.c(10, 11));
		HuntressHits.Target back = target(h, origin);
		h.give(new WandOfMagicMissile());
		h.give(new WandOfFrost());
		ArrayList<Wand> rods = h.get(() -> Dungeon.hero.belongings.getAllItems(Wand.class));
		h.world("第一根已满，第二根缺电", () -> {
			h.require(rods.size() == 2, "两根独立法杖");
			rods.get(0).curCharges = rods.get(0).maxCharges;
			empty(rods.get(1));
		});
		advance(h, 3f);
		h.world("返程检查", () -> {
			h.require(!back.isAlive(), "返程击杀");
			Wand first = rods.get(0);
			Wand second = rods.get(1);
			h.check(first.curCharges == first.maxCharges && second.curCharges == 1, "返程略过满杖");
			h.check(staff.wand.curCharges == 1, "一次只充一根");
			Hero hero = Dungeon.hero;
			Rat rat = new Rat();
			empty(first);
			boom.proc(hero, rat, rat.HP - 1);
			h.check(first.partialCharge == 0 && first.curCharges == 0, "伤害差一点时不吸能");
			h.check(boom.proc(hero, rat, rat.HP) == rat.HP, "刚好致命不改伤害");
			h.check(first.curCharges == 1 && first.partialCharge == 0 && second.curCharges == 1,
					"刚好致命也只给一根法杖充能");
			empty(first);
			Rat dead = new Rat();
			dead.HP = 0;
			boom.proc(hero, dead, 0);
			boom.proc(hero, dead, 1);
			h.check(first.curCharges == 0 && first.partialCharge == 0, "目标已死不再吸能");
			Buff.affect(hero, MagicImmune.class, 5f);
			boom.proc(hero, rat, rat.HP);
			boom.proc(hero, rat, rat.HP + 1);
			h.check(first.curCharges == 0 && first.partialCharge == 0, "魔免封锁汲能");
			Buff.detach(hero, MagicImmune.class);
			RingOfArcana ring = new RingOfArcana();
			hero.belongings.ring = ring;
			ring.activate(hero);
			h.check(boom.proc(hero, rat, rat.HP + 1) == rat.HP + 1, "附魔不改伤害");
			h.check(first.curCharges == 1 && Math.abs(first.partialCharge - 0.175f) < 0.001f,
					"奥术之戒加成保留小数，只乘一次");
		});
		h.saveAndReload();
		h.world("充能上限", () -> {
			Hero hero = Dungeon.hero;
			Wand first = hero.belongings.getItem(Wand.class);
			h.check(first.curCharges == 1 && Math.abs(first.partialCharge - 0.175f) < 0.001f, "读档保留未满的一点");
			first.curCharges = first.maxCharges - 1;
			first.partialCharge = 0.75f;
			new Lamprey().proc(boom, hero, new Rat(), 100);
			h.check(first.curCharges == first.maxCharges && first.partialCharge == 0, "充满即止，不溢出");
		});
	}
}
