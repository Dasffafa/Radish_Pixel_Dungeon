package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AdrenalineSurge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.custom.dict.Dict;
import com.shatteredpixel.shatteredpixeldungeon.custom.dict.DictionaryJournal;
import com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Pasty;
import com.shatteredpixel.shatteredpixeldungeon.items.food.PhantomMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SupplyRation;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.DaughterWine;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShielding;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Vampiric;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.HealingDart;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.shatteredpixel.shatteredpixeldungeon.utils.Holiday;
import com.watabou.utils.Random;
import rpdtest.Reflect;

import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_HealingTargets implements Scenario {

	@Override
	public String describe() {
		return "伤痛难愈只限制英雄自身，治疗队友不削减总量和每回合回复";
	}

	private int remaining(Char target) {
		return Reflect.get(target.buff(Healing.class), "healingLeft");
	}

	private int drain(Char attacker, Char defender) {
		int start = attacker.HP;
		for (int n = 0; n < 100 && attacker.HP == start; n++) {
			new Vampiric().proc(null, attacker, defender, 20);
		}
		return attacker.HP - start;
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		h.check(h.get(() -> DictionaryJournal.ALCHEMY.keyList().contains("phantom_meat")
				&& !Messages.get(Dict.class, "phantom_meat").equals(Messages.NO_TEXT_FOUND)
				&& !Messages.get(Dict.class, "phantom_meat_d").equals(Messages.NO_TEXT_FOUND)), "神秘指南能查到幻影鱼肉及说明");
		h.world("体质合剂、女儿红和幻影鱼肉在普通和伤痛难愈下的效果", () -> {
			Hero hero = Dungeon.hero;
			hero.updateHT(false);
			for (boolean challenge : new boolean[]{false, true}) {
				if (challenge) Dungeon.challenges |= Challenges.DAMAGE_NO;
				hero.HP = 5;
				int old = hero.HT;
				new PotionOfShielding().apply(hero);
				int gain = hero.HT - old;
				h.check(gain >= 4 && gain <= 7 && hero.buff(Poison.class) == null, "上限提升且不中毒 " + challenge);
				h.check(hero.HP == 5 + (challenge ? 1 : gain), "体质合剂当前血量 " + challenge);

				hero.HP = 1;
				new DaughterWine().apply(hero);
				h.check(hero.HP == (challenge ? 2 : 21), "女儿红按挑战限制回复 " + challenge);
				h.check(hero.buff(AdrenalineSurge.class).boost() == 2, "女儿红仍增加两点力量 " + challenge);
				Buff.detach(hero, AdrenalineSurge.class);
				hero.HP = hero.HT;
				new DaughterWine().apply(hero);
				h.check(hero.HP == hero.HT, "满血饮用不会超过生命上限 " + challenge);
				Buff.detach(hero, AdrenalineSurge.class);

				hero.HP = 1;
				Buff.affect(hero, Poison.class).set(5);
				PhantomMeat.effect(hero);
				h.check(hero.HP == 1 + (challenge ? 1 : hero.HT / 4),
						"幻影鱼肉实际治疗 " + (hero.HP - 1) + "，伤痛难愈 " + challenge);
				h.check(hero.buff(Barkskin.class).level() == hero.HT / 4 && hero.buff(Invisibility.class) != null
						&& hero.buff(Poison.class) == null, "树肤、隐形和解毒不受影响 " + challenge);
				Buff.detach(hero, Barkskin.class);
				Buff.detach(hero, Invisibility.class);
				hero.HP = 1;
				Reflect.call(new SupplyRation(), "satisfy", new Class<?>[]{Hero.class}, hero);
				h.check(hero.HP == (challenge ? 2 : 6), "备用口粮治疗 " + (hero.HP - 1) + "，伤痛难愈 " + challenge);
				hero.HP = 1;
				Random.pushGenerator(15);
				try {
					for (int n = 0; n < 50 && hero.HP == 1; n++) FrozenCarpaccio.effect(hero);
					h.check(hero.HP == 1 + (challenge ? 1 : hero.HT / 4), "冷冻生肉片治疗分支保持原效果 " + challenge);
				} finally {
					Random.popGenerator();
					Buff.detach(hero, Barkskin.class);
					Buff.detach(hero, Invisibility.class);
				}
				hero.HP = 1;
				Holiday date = Holiday.getCurrentHoliday();
				try {
					Reflect.setStatic(Holiday.class, "cached", Holiday.HALLOWEEN);
					Reflect.call(new Pasty(), "satisfy", new Class<?>[]{Hero.class}, hero);
					h.check(hero.HP == 1 + (challenge ? 1 : Math.max(3, hero.HT / 20)),
							"南瓜派治疗 " + (hero.HP - 1) + "，伤痛难愈 " + challenge);
				} finally {
					Reflect.setStatic(Holiday.class, "cached", date);
				}
				hero.HP = hero.HT;
			}
		});
		Rat ally = h.spawn(new Rat(), Arena.c(11, 10));
		h.world("比较英雄与友方实际回复", () -> {
			Char hero = Dungeon.hero;
			ally.alignment = Char.Alignment.ALLY;
			hero.HT = ally.HT = 100;
			hero.HP = ally.HP = 10;
			Dungeon.challenges |= Challenges.DAMAGE_NO;
			PotionOfHealing.heal(hero);
			PotionOfHealing.heal(ally);
			h.check(remaining(hero) == 18 && remaining(ally) == 94, "药水只削减英雄的治疗总量");
			hero.buff(Healing.class).act();
			ally.buff(Healing.class).act();
			h.check(hero.HP == 11 && ally.HP == 34, "英雄首回合回复一点，盟友正常回复二十四点");
			Buff.detach(hero, Healing.class);
			Buff.detach(ally, Healing.class);
			new HealingDart().proc(hero, ally, 1);
			new HealingDart().proc(ally, hero, 1);
			h.check(remaining(hero) == 16 && remaining(ally) == 80, "治疗飞镖按受益者判断");
			for (Char target : new Char[]{hero, ally}) {
				Sungrass grass = new Sungrass();
				grass.pos = target.pos;
				grass.activate(target);
				int amount = Reflect.get(target.buff(Sungrass.Health.class), "level");
				h.check(amount == (target == hero ? 20 : 100), "阳春草的总回复量 " + amount);
			}
			Random.pushGenerator(599L);
			try {
				h.check(drain(ally, hero) == 10 && drain(hero, ally) == 1, "吸血附魔只限制英雄");
			} finally {
				Random.popGenerator();
			}
			Dungeon.challenges = 0;
			PotionOfHealing.heal(hero);
			h.check(remaining(hero) == 94, "关闭挑战后英雄恢复正常");
		});
	}
}
