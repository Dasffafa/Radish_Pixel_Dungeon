package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Fluctuation;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Lamp;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Meteor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Meteor.MeteorBuff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Overwrite;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Overwrite.OverwriteMark;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.NamelessSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class ArcanaTiming implements Scenario {
	public String describe() { return "明灯、覆写、流星和波动的上下界、当前面板及计时存读"; }

	private void sight(H h, Hero hero, int bonus) {
		hero.updateViewDistance();
		h.check(hero.viewDistance == Dungeon.level.viewDistance + bonus,
				"明灯额外视距 " + bonus + "，实际 " + (hero.viewDistance - Dungeon.level.viewDistance));
	}

	private void swing(H h, Hero hero, Rat rat, Sword sword, float high, float preview) {
		Fluctuation e = new Fluctuation();
		sword.enchant(e);
		h.check(Math.abs(e.panelDamageMultiplier(sword, hero, true) - preview) < 0.001f
				&& Math.abs(e.panelDamageMultiplier(sword, hero, false) - 0.67f) < 0.001f,
				"波动低谷不变，显示上限 " + preview);
		Random.pushGenerator(3958);
		float unit = Random.Float();
		Random.popGenerator();
		Random.pushGenerator(3958);
		try {
			DamageInfo hit = DamageInfo.of(1000, DamageType.PHYSICAL, hero, sword);
			e.modifyDamageInfo(sword, hero, rat, hit);
			h.check(hit.getDamage() == Math.round((0.67f + unit * (high - 0.67f)) * 1000),
					"同一掷点按新上界 " + high + " 取值，实际 " + hit.getDamage());
		} finally {
			Random.popGenerator();
		}
	}

	private void mark(H h, Hero hero, Rat rat, Sword sword, int turns) {
		sword.enchant(new Overwrite());
		h.check(sword.proc(hero, rat, 41) == 41 && sword.proc(hero, rat, 9) == 41, "覆写不提高记录值");
		OverwriteMark m = rat.buff(OverwriteMark.class);
		h.check(m != null && m.cooldown() == turns && m.floor == 41, "覆写记忆 " + turns + " 回合");
	}

	private void boost(H h, Hero hero, Sword sword, float turns) {
		sword.enchant(new Meteor());
		Meteor.onLanding(hero);
		MeteorBuff b = hero.buff(MeteorBuff.class);
		h.check(b != null && Math.abs(b.cooldown() - turns) < 0.001f, "流星持续 " + turns + " 回合");
		if (b != null) {
			DamageInfo hit = DamageInfo.of(100, DamageType.PHYSICAL, hero, sword);
			b.modifyOutgoingAttackDamage(hero, null, hit);
			h.check(hit.getDamage() == 150, "流星的增伤仍为五成");
		}
	}

	public void run(H h) {
		Arena.start(h);
		Rat rat = Arena.dummy(h, Arena.c(11, 10));
		h.world("持续和视距", () -> {
			Hero hero = Dungeon.hero;
			Sword sword = new Sword();
			sword.identify();
			hero.belongings.setWeapon(sword);
			sword.enchant(new Lamp());
			sight(h, hero, 3);
			for (int lvl : new int[]{-1, 2, 3, 5, 6, 9}) {
				sword.level(lvl);
				sight(h, hero, lvl < 3 ? 3 : lvl < 6 ? 4 : lvl < 9 ? 5 : 6);
			}
			NamelessSword nameless = new NamelessSword();
			nameless.enchant(new Lamp());
			nameless.level(9);
			hero.belongings.setWeapon(nameless);
			sight(h, hero, 6);
			hero.belongings.setWeapon(sword);
			sword.level(0);
			swing(h, hero, rat, sword, 1.5f, 1.5f);
			mark(h, hero, rat, sword, 20);
			boost(h, hero, sword, 5);
			RingOfArcana ring = new RingOfArcana();
			ring.level(4);
			hero.belongings.ring = ring;
			ring.activate(hero);
			float power = RingOfArcana.enchantPowerMultiplier(hero);
			float high = 1.5f + 0.125f * (power - 1);
			swing(h, hero, rat, sword, high, 1.5f);
			mark(h, hero, rat, sword, 26);
			h.check(sword.enchantment.weaponDesc().contains("20"), "未鉴定戒指不改变覆写预览");
			ring.identify();
			h.check(sword.enchantment.weaponDesc().contains("26"), "覆写预览 26 回合");
			swing(h, hero, rat, sword, high, high);
			sword.enchant(new Lamp());
			sight(h, hero, 4);
			h.check(sword.enchantment.weaponDesc().contains(Messages.get(Lamp.class, "extra", 1)), "已鉴定时显示明灯额外视距");
			ring.level(20);
			sight(h, hero, 5);
			h.check(sword.enchantment.weaponDesc().contains(Messages.get(Lamp.class, "extra", 2)), "明灯的面板和实际加成一同封顶");
			sword.level(9);
			sight(h, hero, 8);
			sword.level(0);
			Buff.affect(hero, Blindness.class, 5);
			sight(h, hero, 0);
			Buff.detach(hero, Blindness.class);
			Buff.affect(hero, MagicImmune.class, 5);
			sight(h, hero, 0);
			Buff.detach(hero, MeteorBuff.class);
			sword.enchant(new Meteor());
			Meteor.onLanding(hero);
			hero.damage(DamageInfo.of(1, DamageType.FALL, null, Meteor.class));
			h.check(hero.buff(MeteorBuff.class) == null, "魔免时落地和坠落伤害都不触发流星");
			Buff.detach(hero, MagicImmune.class);
			swing(h, hero, rat, sword, 1.75f, 1.75f);
			mark(h, hero, rat, sword, 30);
			sword.enchant(new Meteor());
			hero.damage(DamageInfo.of(1, DamageType.FALL, null, Meteor.class));
			MeteorBuff fromFall = hero.buff(MeteorBuff.class);
			h.check(fromFall != null && fromFall.cooldown() == 7.5f, "真实坠落伤害事件触发流星");
			Meteor.onLanding(hero);
			h.check(hero.buff(MeteorBuff.class) == fromFall && fromFall != null && fromFall.cooldown() == 7.5f,
					"同刻再次落地只刷新，不重复累加");
			boost(h, hero, sword, 7.5f);
			h.check(sword.enchantment.weaponDesc().contains("7.5"), "流星显示半回合");
			hero.belongings.ring.onLoss(hero);
			hero.belongings.ring = null;
		});
		h.saveAndReload();
		h.world("持续时间按触发时的强度保存", () -> {
			MeteorBuff b = Dungeon.hero.buff(MeteorBuff.class);
			Rat saved = (Rat) Actor.findChar(Arena.c(11, 10));
			OverwriteMark m = saved.buff(OverwriteMark.class);
			h.check(b != null && b.cooldown() == 7.5f, "流星存读保留半回合");
			h.check(m != null && m.cooldown() == 30f && m.floor == 41, "覆写存读兼顾时间和记录值");
		});
	}
}
