package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Succubus;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Profane;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Requiem;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Euphoria;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Striking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.watabou.utils.Random;

import rpdtest.H;
import rpdtest.Scenario;

public class ArcanaPower implements Scenario {
	public String describe() { return "奥术之戒、零级武器和对亡灵及恶魔的减伤"; }

	private float strike(Weapon weapon, Hero hero, Rat target, long seed) {
		weapon.enchant(new Striking());
		Random.pushGenerator(seed);
		try {
			weapon.proc(hero, target, 1);
			Paralysis p = target.buff(Paralysis.class);
			if (p == null) return 0;
			float left = p.cooldown();
			p.detach();
			return left;
		} finally {
			Random.popGenerator();
		}
	}

	private float adrenaline(Weapon weapon, Hero hero, Rat target) {
		weapon.enchant(new Euphoria());
		weapon.proc(hero, target, target.HP + 1);
		Adrenaline rush = hero.buff(Adrenaline.class);
		if (rush == null) return 0;
		float left = rush.cooldown();
		rush.detach();
		return left;
	}

	public void run(H h) {
		Arena.start(h);
		Rat rat = Arena.dummy(h, Arena.c(11, 10));
		h.world("同一次掷骰下对照戒指", () -> {
			Hero hero = Dungeon.hero;
			Armor armor = hero.belongings.armor();
			armor.inscribe(new Profane());
			Skeleton undead = new Skeleton();
			Sword sword = new Sword();
			sword.identify();
			hero.belongings.weapon = sword;
			long mid = 0;
			for (; mid < 10000; mid++) {
				Random.pushGenerator(mid);
				float value = Random.Float();
				Random.popGenerator();
				if (value > 0.22f && value < 0.30f) break;
			}
			h.require(mid < 10000, "固定掷骰落在两种概率之间");
			h.check(strike(sword, hero, rat, mid) == 0 && adrenaline(sword, hero, rat) == 6, "不戴戒指保持原效果");
			h.check(armor.proc(undead, hero, 100) == 70 && armor.proc(undead, hero, 5) == 4, "无戒指减伤三成");
			RingOfArcana ring = new RingOfArcana();
			ring.level(4);
			hero.belongings.ring = ring;
			ring.activate(hero);
			float power = RingOfArcana.enchantPowerMultiplier(hero);
			h.require(Math.abs(power - Math.pow(1.175, 5)) < 0.0001f, "奥术之戒 +4");
			h.check(strike(sword, hero, rat, mid) == 4, "零级重击增强基础几率");
			h.check(adrenaline(sword, hero, rat) == 14, "零级狂热增强基础时长");
			sword.level(3);
			h.check(adrenaline(sword, hero, rat) == 21, "武器等级与基础持续时间一起乘算");
			h.check(strike(sword, hero, rat, mid) == 7, "概率未满时不额外延长重击");
			ring.level(12);
			float chance = 0.24f * RingOfArcana.enchantPowerMultiplier(hero);
			h.check(chance > 1f && Math.abs(strike(sword, hero, rat, mid) - 7f * chance) < 0.002f,
					"重击的溢出几率延长麻痹");
			ring.level(4);
			h.check(armor.proc(undead, hero, 100) == 70 && armor.proc(new Succubus(), hero, 100) == 70,
					"邪秽的三成减伤不随奥术增强");
			h.check(armor.proc(rat, hero, 100) == 100 && armor.proc(null, hero, 100) == 100,
					"普通敌人和无来源伤害不减免");
			undead.pos = Arena.c(12, 10);
			h.check(!Profane.hides(undead, hero), "两格内可察觉");
			undead.pos = Arena.c(13, 10);
			h.check(Profane.hides(undead, hero), "两格外隐藏");
			Buff.affect(hero, MagicImmune.class, 5f);
			h.check(armor.proc(undead, hero, 100) == 100 && !Profane.hides(undead, hero), "魔免关闭刻印");
			Buff.detach(hero, MagicImmune.class);
			armor.inscribe(new Requiem());
			h.check(armor.proc(undead, hero, 100) == 70 && armor.proc(new Succubus(), hero, 100) == 70
					&& armor.proc(new Wraith(), hero, 100) == 0, "安魂固定减伤三成并保留怨灵免伤");
			ring.level(30);
			h.check(armor.proc(undead, hero, 100) == 70 && armor.proc(undead, hero, 0) == 0,
					"高强化不增加安魂减伤，也不抬高零伤");
			ring.level(0);
			ring.cursed = true;
			h.check(armor.proc(undead, hero, 100) == 70 && adrenaline(sword, hero, rat) == 7,
					"诅咒戒指会缩短狂热，但不削弱安魂");
			armor.inscribe(new Profane());
			h.check(armor.proc(undead, hero, 100) == 70, "诅咒戒指不削弱邪秽");
			armor.inscribe(new Requiem());
			ring.onLoss(hero);
			hero.belongings.ring = null;
			hero.talents.get(1).put(Talent.RUNIC_TRANSFERENCE, 2);
			armor.checkSeal().setGlyph(new Requiem());
			h.check(armor.proc(undead, hero, 100) == 70, "同名纹章保留固定减伤");
		});
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.belongings.armor().proc(new Skeleton(), Dungeon.hero, 100) == 70),
				"纹章与刻印重载后倍率不变");
	}
}
