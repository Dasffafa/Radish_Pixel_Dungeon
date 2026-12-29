package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Midas;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SilentPriceBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WhiteKingGodSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WhiteKingGodSword.FallingSword;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ArcanaProcs implements Scenario {

	public String describe() { return "沉默的代价主动附伤和白帝落剑按主目标实际扣血结算点金"; }

	private static int coins(int hp) { return Math.min(50, Math.round(hp / 3f)); }

	@Override
	public void run(H h) {
		Arena.start(h);
		Rat left = Arena.dummy(h, Arena.c(9, 10));
		Rat right = Arena.dummy(h, Arena.c(11, 10));
		h.world("第十三击的附伤和主伤害共用一个上限", () -> {
			Hero hero = Dungeon.hero;
			hero.STR = 18;
			SilentPriceBlade blade = new SilentPriceBlade();
			blade.identify();
			blade.enchant(new Midas());
			hero.belongings.setWeapon(blade);
			for (Rat rat : new Rat[]{left, right}) {
				if (rat == right) rat.HT = rat.HP = 14;
				for (int n = 0; n < SilentPriceBlade.HITS_TO_CHARGE; n++) blade.proc(hero, rat, 1);
				int before = rat.HP;
				int balance = Dungeon.gold;
				hero.attack(rat, 0f, 12, Float.POSITIVE_INFINITY);
				int hp = before - rat.HP;
				int gold = Dungeon.gold - balance;
				h.require(rat == left ? hp > 24 : hp == 14 && !rat.isAlive(), "触发第十三击，扣血 " + hp);
				h.check(gold == coins(hp), "同一击实扣 " + hp + "，应获 " + coins(hp) + "，实际 " + gold);
			}
		});
		Rat north = Arena.dummy(h, Arena.c(10, 8));
		h.world("两道落剑分别记账", () -> {
			WhiteKingGodSword sword = new WhiteKingGodSword();
			sword.level(4);
			sword.identify();
			sword.enchant(new Midas());
			Dungeon.hero.belongings.setWeapon(sword);
			Buff.affect(Dungeon.hero, WhiteKingGodSword.OnlyOneEyeAttack.class);
		});
		int hp1 = left.HP, hp2 = north.HP, before = Dungeon.gold;
		h.rest(1);
		h.check(h.get(() -> left.HP < hp1 && north.HP < hp2), "两道落剑都造成了伤害");
		int expected = Math.min(50, Math.round((hp1-left.HP)*5f/7f)) + Math.min(50, Math.round((hp2-north.HP)*5f/7f));
		h.check(Dungeon.gold - before == expected && expected > 0, "两剑各算金币，应获 " + expected + "，实际 " + (Dungeon.gold - before));
		h.world("濡湿先于落剑伤害击杀", () -> {
			Hero hero = Dungeon.hero;
			Buff.detach(hero, WhiteKingGodSword.OnlyOneEyeAttack.class);
			hero.subClass = HeroSubClasses.LITTLE_KNIGHT;
			hero.talents.get(2).put(Talent.WET_ENCHANT, 2);
			north.HP = 3;
			FallingSword fall = Buff.append(north, FallingSword.class);
			Reflect.set(fall, "animated", true);
			Reflect.set(fall, "weapon", hero.belongings.weapon);
			Reflect.set(fall, "damage", 0);
			int balance = Dungeon.gold;
			long seed = 0;
			for (; seed < 1000; seed++) {
				Random.pushGenerator(seed);
				int roll = Random.IntRange(0, 4);
				Random.popGenerator();
				if (roll == 4) break;
			}
			Random.pushGenerator(seed);
			try {
				fall.act();
			} finally {
				Random.popGenerator();
			}
			h.require(!north.isAlive(), "目标只受濡湿附伤");
			h.check(Dungeon.gold - balance == 2, "落剑的濡湿单独击杀也获得金币");
			hero.subClass = HeroSubClasses.NONE;
			hero.talents.get(2).remove(Talent.WET_ENCHANT);
			hero.belongings.setWeapon(new Sword());
		});
		KingRituals.enter(h);
		RegionBossSupport.advance(h, 1);
		h.world("国王第一阶段只剩一点可扣", () -> {
			Hero hero = Dungeon.hero;
			DwarfKing king = KingRituals.king();
			king.HP = 51;
			Sword sword = (Sword) hero.belongings.weapon;
			sword.enchant(new Midas());
			int balance = Dungeon.gold;
			AttackBundle hit = new AttackBundle(hero, king,
					new DamageInfo(30, DamageType.PHYSICAL_NO_ARMOR, hero, sword, hero), sword, null, null, null);
			AttackBundle old = AttackBundle.begin(hit);
			try {
				sword.proc(hero, king, 30);
				hit.applyToTarget();
			} finally {
				AttackBundle.end(old);
			}
			h.require(king.HP == 50 && king.shielding() > 0, "国王转阶段并锁血");
			h.check(Dungeon.gold == balance, "只按实际扣掉的一点结算，不能按锁血前的伤害发钱");
		});
	}
}
