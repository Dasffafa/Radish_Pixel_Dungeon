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
			armor.identify();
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
			h.check(armor.proc(undead, hero, 100) == 51 && armor.proc(new Succubus(), hero, 100) == 51,
					"四级奥术增强邪秽，亡灵与恶魔一致");
			h.check(armor.glyph.desc().equals(new Profane().desc()), "未知戒指只显示基础值");
			ring.identify();
			h.check(!armor.glyph.desc().equals(new Profane().desc()), "鉴定后已穿的护甲显示实值");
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
			h.check(armor.proc(undead, hero, 100) == 51 && armor.proc(new Succubus(), hero, 100) == 51
					&& armor.proc(new Wraith(), hero, 100) == 0, "安魂同样增强并保留怨灵免伤");
			armor.checkSeal().setGlyph(new Profane());
			h.check(armor.proc(undead, hero, 100) == 51, "未点天赋时只有主甲生效");
			hero.talents.get(1).put(Talent.RUNIC_TRANSFERENCE, 1);
			h.check(armor.proc(undead, hero, 100) == 26, "安魂和邪秽逐项削减剩余伤害");
			ring.level(9);
			h.check(armor.proc(undead, hero, 100) == 10 && armor.proc(undead, hero, 1) == 1,
					"双刻印高强化仍保留正伤害");
			hero.talents.get(1).put(Talent.RUNIC_TRANSFERENCE, 2);
			h.check(armor.proc(undead, hero, 100) == 9, "只强化纹章上的邪秽");
			hero.talents.get(1).put(Talent.RUNIC_TRANSFERENCE, 0);
			armor.checkSeal().setGlyph(null);
			ring.level(15);
			h.check(armor.proc(undead, hero, 100) == 20, "单枚加十五约减免八成");
			ring.level(30);
			h.check(armor.proc(undead, hero, 100) == 11 && armor.proc(undead, hero, 0) == 0,
					"高强化仍有递减收益，不抬高零伤");
			ring.level(0);
			ring.cursed = true;
			h.check(armor.proc(undead, hero, 100) == 76 && adrenaline(sword, hero, rat) == 7,
					"诅咒戒指缩短狂热并削弱安魂");
			armor.inscribe(new Profane());
			h.check(armor.proc(undead, hero, 100) == 76, "诅咒戒指同样削弱邪秽");
			armor.inscribe(new Requiem());
			ring.onLoss(hero);
			hero.belongings.ring = null;
			hero.talents.get(1).put(Talent.RUNIC_TRANSFERENCE, 2);
			armor.checkSeal().setGlyph(new Requiem());
			h.check(armor.proc(undead, hero, 100) == 65, "摘戒后同名纹章只生效一次");
		});
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.belongings.armor().proc(new Skeleton(), Dungeon.hero, 100) == 65),
				"纹章与刻印重载后倍率不变");
	}
}
