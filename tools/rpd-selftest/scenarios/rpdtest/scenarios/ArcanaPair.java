package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Obfuscation;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Resonance;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.BlackBelt;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModState;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModType;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import rpdtest.H;
import rpdtest.Scenario;

public class ArcanaPair implements Scenario {

	@Override
	public String describe() {
		return "共鸣凑齐后奥术之戒同时强化增伤和主甲格挡，过重、纹章和魔免分别结算";
	}

	public static class FixedArmor extends ClothArmor {
		int req = 1;

		@Override public int DRMin(int level) { return 20; }
		@Override public int DRMax(int level) { return 20; }
		@Override public int STRReq() { return req; }
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		Rat enemy = Arena.dummy(h, Arena.c(11, 10));
		h.world("固定主甲 20 和次甲 7，改变共鸣和戒指", () -> {
			Hero hero = Dungeon.hero;
			Sword sword = new Sword();
			sword.identify();
			hero.belongings.weapon = sword;
			int base = sword.displayDamage(true);
			sword.enchant(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Resonance());
			FixedArmor armor = new FixedArmor();
			hero.belongings.armor = armor;
			armor.identify();
			BlackBelt other = new BlackBelt();
			other.blockMin = other.blockMax = 7;
			hero.belongings.secondaryArmor = other;
			h.check(sword.proc(hero, enemy, 20) == 20 && hero.drRoll() == 27, "单件不增伤或格挡");

			armor.inscribe(new Resonance());
			h.check(sword.proc(hero, enemy, 20) == 30 && hero.drRoll() == 37, "无戒指仍各加一半");
			Sword spare = new Sword();
			spare.identify();
			spare.enchant(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Resonance());
			ModType conduit = ModType.WEAPON_CONDUIT;
			ModState.ensure(spare).add(conduit, conduit.life, conduit.parts, conduit.energy > 0);
			h.check(spare.displayDamage(true) == 2 * base, "背包武器按自身导能回路预览");
			hero.belongings.weapon = spare;
			h.check(sword.displayDamage(true) == Math.round(1.5f * base), "背包武器不借用手持武器的回路");
			hero.belongings.weapon = sword;
			armor.req = hero.STR() + 12;
			int heavy = hero.drRoll();
			h.check(heavy == 7, "主甲过重不能倒扣次甲，实际 " + heavy);
			armor.req = hero.STR() + 2;
			h.check(hero.drRoll() == 31, "先扣力量差，再按有效格挡增幅");
			armor.req = 1;

			RingOfArcana ring = new RingOfArcana();
			ring.level(4);
			hero.belongings.ring = ring;
			ring.activate(hero);
			float power = RingOfArcana.enchantPowerMultiplier(hero);
			h.require(Math.abs(power - Math.pow(1.175, 5)) < 0.0001f, "奥术之戒 +4");
			int attack = sword.proc(hero, enemy, 20);
			int defense = hero.drRoll();
			h.check(attack == 42 && defense == 49, "武器和主甲各吃一次奥术，实际 " + attack + " 和 " + defense);
			h.check(sword.displayDamage(true) == Math.round(base * 1.5f), "未鉴定戒指不泄露实际增幅");
			h.check(sword.enchantment.weaponDesc().contains("50%") && armor.glyph.desc().contains("50%"),
					"未鉴定戒指不改变两侧说明");
			ring.identify();
			h.check(sword.displayDamage(true) == Math.round(base * (1f + 0.5f * power)), "已鉴定面板与伤害一致");
			String percent = com.shatteredpixel.shatteredpixeldungeon.messages.Messages.decimalFormat("0.##", power * 50) + "%";
			h.check(sword.enchantment.weaponDesc().contains(percent) && armor.glyph.desc().contains(percent)
					&& new Resonance().desc().contains("50%"), "穿戴后说明显示实际加成，图鉴仍为基础值");
			Buff.affect(hero, MagicImmune.class, 5f);
			h.check(sword.proc(hero, enemy, 20) == 20 && hero.drRoll() == 27 && sword.displayDamage(true) == base,
					"魔免同时阻断两端效果");
			Buff.detach(hero, MagicImmune.class);

			BrokenSeal seal = new BrokenSeal();
			armor.affixSeal(seal);
			armor.inscribe(new Obfuscation());
			seal.setGlyph(new Resonance());
			hero.talents.get(1).put(Talent.RUNIC_TRANSFERENCE, 2);
			h.check(sword.proc(hero, enemy, 20) == 42 && hero.drRoll() == 55, "共鸣在纹章时也能配对，精巧纹章只增强格挡");
			armor.inscribe(new Resonance());
			h.check(hero.drRoll() == 55, "同种刻印不重复触发");
			seal.setGlyph(null);
			ring.level(0);
			h.check(sword.proc(hero, enemy, 20) == 32 && hero.drRoll() == 39, "零级戒指也增强两端");
			ring.cursed = true;
			float weakened = RingOfArcana.enchantPowerMultiplier(hero);
			int reduced = Math.round(20 + 10 * weakened);
			h.check(weakened < 1 && sword.proc(hero, enemy, 20) == reduced && hero.drRoll() == reduced + 7,
					"诅咒戒指削弱加成，保留次甲");
			sword.enchant(null);
			h.check(hero.drRoll() == 27 && sword.proc(hero, enemy, 20) == 20, "更换附魔后不保留加成");
		});
	}
}
