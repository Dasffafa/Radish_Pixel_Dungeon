package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MailArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.BlazingFury;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Clash;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Eclipse;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Harmony;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Midas;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Pulse;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Refined;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Saturation;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Seeking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.SoulRend;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import rpdtest.H;
import rpdtest.Scenario;

public class ArcanaDamage implements Scenario {

	public String describe() { return "奥术增幅只算额外部分，面板、条件、魔免和反击保持一致"; }

	private static int strike(Sword w, Rat rat) {
		DamageInfo info = new DamageInfo(100);
		w.modifyDamageInfo(Dungeon.hero, rat, info);
		return w.proc(Dungeon.hero, rat, info.getDamage());
	}

	private static void check(H h, Sword w, Rat rat, Weapon.Enchantment enchant, float base, String label) {
		Hero hero = Dungeon.hero;
		w.enchant(enchant);
		float power = RingOfArcana.enchantPowerMultiplier(hero);
		int expected = Math.round(100 * (1f + base * power));
		int damage = strike(w, rat);
		h.check(damage == expected, label + " 额外部分全额吃奥术，预期 " + expected + " 实际 " + damage);
		h.check(Math.abs(enchant.panelDamageMultiplier(w, hero, true) - (1f + base * power)) < 0.0001f,
				label + " 面板与实战同倍率");
		Buff.affect(hero, MagicImmune.class, 3f);
		h.check(strike(w, rat) == 100 && enchant.panelDamageMultiplier(w, hero, false) == 1f,
				label + " 魔免停用增伤");
		Buff.detach(hero, MagicImmune.class);
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		Rat rat = Arena.dummy(h, Arena.c(11, 10));
		Rat other = Arena.dummy(h, Arena.c(10, 12));
		h.world("交锋与有条件的伤害倍率", () -> {
			Hero hero = Dungeon.hero;
			Sword w = new Sword();
			w.identify();
			hero.STR = 22;
			hero.belongings.setWeapon(w);
			check(h, w, rat, new Clash(), 0.4f, "无戒交锋");
			RingOfArcana ring = new RingOfArcana();
			ring.level(4);
			hero.belongings.ring = ring;
			ring.activate(hero);
			h.check(strike(w, rat) == 190 && w.enchantment.panelDamageMultiplier(w, hero, true) == 1.4f
					&& w.enchantment.weaponDesc().contains("40%"), "未鉴定戒指只在实战生效");
			ring.identify();
			check(h, w, rat, new Clash(), 0.4f, "交锋");
			h.check(w.enchantment.weaponDesc().contains("89.59%") && new Clash().weaponDesc().contains("40%"),
					"已装备时显示当前增幅，图鉴仍显示基础增幅");
			DamageInfo riposte = new DamageInfo(100);
			rat.buff(Clash.ClashMark.class).modifyOutgoingAttackDamage(rat, hero, riposte);
			h.check(riposte.getDamage() == 150 && rat.buff(Clash.ClashMark.class) == null, "敌人只强化下一击，仍为五成");
			check(h, w, rat, new Refined(), 0.5f, "精制");
			int req = w.STRReq();
			check(h, w, rat, new Saturation(), 0.05f * (hero.STR() - req) + 0.02f * (req - 8), "饱和");
			hero.STR = 70;
			check(h, w, rat, new Saturation(), 1f, "饱和封顶后再增幅");
			Armor armor = hero.belongings.armor;
			int gap = Math.abs(armor.buffedLvl() - w.buffedLvl()) + Math.abs(armor.STRReq() - req);
			check(h, w, rat, new Harmony(), Math.max(0, 0.3f - 0.04f * gap), "协调");
			hero.belongings.armor = null;
			check(h, w, rat, new Harmony(), 0.06f, "无甲协调");
			hero.belongings.armor = armor;
			w.enchant(new SoulRend());
			int before = rat.HP;
			h.check(strike(w, rat) == 100 && before - rat.HP == 22, "夺灵只增强追加真伤，主伤害不重复增幅");
			w.proc(hero, rat, 1);
			h.check(before - rat.HP == 23, "夺灵小伤仍至少一点");
			w.enchant(new Eclipse());
			before = other.HP;
			int primary = rat.HP;
			h.check(strike(w, rat) == 100 && other.HP == before - 45 && rat.HP == primary, "日蚀只增幅可见的其他敌人");
			ring.level(0);
			check(h, w, rat, new Clash(), 0.4f, "零级戒指交锋");
			ring.level(8);
			check(h, w, rat, new Clash(), 0.4f, "八级戒指交锋");
			for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
				Messages.setup(lang);
				for (Weapon.Enchantment e : new Weapon.Enchantment[]{new Clash(), new Pulse(), new Refined(),
						new Saturation(), new Harmony(), new SoulRend(), new Eclipse(), new BlazingFury(),
						new Seeking(), new Midas(), new Crystal()}) {
					w.enchant(e);
					h.check(EnchantmentText.readable(e.weaponDesc(), lang == Languages.CHINESE),
							lang + " " + e.getClass().getSimpleName() + " 已鉴定的主手说明");
				}
			}
			Messages.setup(Languages.CHINESE);
			String single = ring.statsInfo();
			RingOfArcana hidden = new RingOfArcana();
			hidden.level(5);
			hero.belongings.misc = hidden;
			hidden.activate(hero);
			h.require(!hidden.isIdentified(), "第二枚奥术未鉴定");
			h.check(ring.statsInfo().equals(single), "查看第一枚戒指不能反推出第二枚的等级");
			hidden.identify();
			h.check(!ring.statsInfo().equals(single), "双戒都鉴定后恢复合计显示");
			w.enchant(new Harmony());
			Armor mail = new MailArmor();
			hero.belongings.armor = mail;
			int plain = w.displayDamage(true);
			int plainHit = strike(w, rat);
			mail.level(3);
			h.require(!mail.levelKnown, "护甲等级未知");
			h.check(w.displayDamage(true) == plain && strike(w, rat) != plainHit, "协调预览不能反推未鉴定主甲的等级");
			mail.identify();
			h.check(w.displayDamage(true) != plain, "鉴定后按真实护甲等级计算");
		});
	}
}
