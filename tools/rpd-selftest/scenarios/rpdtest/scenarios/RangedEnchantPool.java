package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.DoubleEdged;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Heavy;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Slippery;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Ultralight;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wayward;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import rpdtest.H;
import rpdtest.Scenario;

public class RangedEnchantPool implements Scenario {
	public String describe() { return "逐项筛查短弓和投掷物的附魔与诅咒，核对三选一、过滤耗尽和旧档"; }

	private boolean allowed(Weapon w, Class<?> c) {
		if (c == Jealousy.class || c == Survival.class || c == Reversal.class) return false;
		if (w instanceof MissileWeapon && (c == Seeking.class || c == Insight.class)) return false;
		if (w instanceof SpiritBow && (c == Heavy.class || c == Ultralight.class)) return false;
		if (w instanceof Sword) return true;
		return !Arrays.asList(FlowingLight.class, Pulse.class, Sweeping.class, Propulsion.class, Lamp.class,
				Refined.class, Meteor.class, DoubleEdged.class, Slippery.class).contains(c);
	}

	@SuppressWarnings("unchecked")
	private void checkPool(H h, Weapon w, Class<?>[] pool) {
		ArrayList<Class<?>> allowed = new ArrayList<>();
		for (Class<?> c : pool) {
			Enchantment enchant = (Enchantment) Reflection.newInstance(c);
			boolean valid = allowed(w, c);
			h.check(enchant.canEnchant(w) == valid, w.getClass().getSimpleName() + " / " + c.getSimpleName());
			if (valid) allowed.add(c);
			else {
				w.enchant(enchant);
				h.check(w.enchantment.canEnchant(w) && w.enchantment.curse() == enchant.curse(), "替换不兼容效果时不混用附魔和诅咒");
			}
		}
		Class[] skip = allowed.toArray(new Class[0]);
		Enchantment none = pool == Enchantment.common ? Enchantment.randomCommon(w, skip)
				: pool == Enchantment.uncommon ? Enchantment.randomUncommon(w, skip)
				: pool == Enchantment.rare ? Enchantment.randomRare(w, skip) : Enchantment.randomCurseFor(w, skip);
		h.check(none == null, "排除全部可用效果后不回退到不适用的池子");
		h.note(w.getClass().getSimpleName() + " 候选 " + allowed.size() + "/" + pool.length);
	}

	private void choices(H h, Weapon w) {
		boolean valid = true;
		Set<Class<?>> rolled = new HashSet<>();
		for (int i = 0; i < 512; i++) {
			w.enchant();
			Enchantment[] options = Enchantment.choices(w);
			if (options == null || !allowed(w, w.enchantment.getClass())) {
				valid = false;
				break;
			}
			Set<Class<?>> unique = new HashSet<>();
			unique.add(w.enchantment.getClass());
			for (Enchantment e : options) {
				valid &= allowed(w, e.getClass()) && unique.add(e.getClass());
				rolled.add(e.getClass());
			}
			valid &= Arrays.asList(Enchantment.common).contains(options[0].getClass());
			valid &= Arrays.asList(Enchantment.uncommon).contains(options[1].getClass());
			Enchantment curse = Enchantment.randomCurseFor(w);
			valid &= curse.curse() && allowed(w, curse.getClass());
		}
		h.check(valid, "连续512次抽取和三选一均合规，排除原附魔且不重复");
		if (w instanceof SpiritBow) {
			h.check(rolled.contains(Seeking.class) && rolled.contains(Insight.class), "追寻和心眼仍能在弓上出现");
		}
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		Rat target = Arena.dummy(h, Arena.c(15, 10));
		h.world("测试可用集合", () -> {
			Random.pushGenerator(3901L);
			try {
				for (Weapon w : new Weapon[]{new Sword(), new SpiritBow(), new ThrowingKnife()}) {
					for (Class<?>[] pool : new Class<?>[][]{Enchantment.common, Enchantment.uncommon, Enchantment.rare, Enchantment.curses}) {
						checkPool(h, w, pool);
					}
					choices(h, w);
				}
			} finally {
				Random.popGenerator();
			}
			Hero hero = Dungeon.hero;
			SpiritBow bow = hero.belongings.getItem(SpiritBow.class);
			hero.STR = 20;
			hero.lvl = 21;
			hero.updateHT(false);
			hero.HP = hero.HT / 2;
			bow.enchant(new Survival());
			MissileWeapon arrow = bow.knockArrow();
			h.require(bow.buffedLvl() > 0, "高等级猎手的短弓等级大于零");
			float acc = arrow.accuracyFactor(hero, target);
			Buff.affect(hero, MagicImmune.class, 3f);
			float base = arrow.accuracyFactor(hero, target);
			Buff.detach(hero, MagicImmune.class);
			h.check(Math.abs(acc / base - Survival.accuracyMultiplier(hero, bow.buffedLvl())) < 0.0001f,
					"求生按发射弓等级结算，魔免时失效");
			bow.enchant(new Wayward());
			Buff.prolong(hero, Wayward.WaywardBuff.class, 5f);
			h.check(Math.abs(arrow.accuracyFactor(hero, target) * 5 - base) < 0.0001f, "妄为诅咒作用于发射弓的箭");
			Buff.detach(hero, Wayward.WaywardBuff.class);
			bow.enchantment = new Pulse();
			SpiritBow old = new SpiritBow();
			old.enchantment = new Meteor();
			h.require(old.collect(), "保存两把旧弓");
		});
		h.saveAndReload();
		h.world("兼容旧档", () -> {
			boolean pulse = false, meteor = false;
			for (SpiritBow bow : Dungeon.hero.belongings.getAllItems(SpiritBow.class)) {
				pulse |= bow.enchantment instanceof Pulse;
				meteor |= bow.enchantment instanceof Meteor;
				bow.enchant();
				h.check(allowed(bow, bow.enchantment.getClass()), "旧弓重抽只获得可用附魔");
			}
			h.check(pulse && meteor, "读档保留已有脉冲和流星，不暗中替换");
		});
	}
}
