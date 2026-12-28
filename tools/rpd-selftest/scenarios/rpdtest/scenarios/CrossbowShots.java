package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlessAWP;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Crossbow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ScorpionCrossbow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Javelin;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Trident;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.PoisonDart;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Random;
import java.util.Arrays;
import rpdtest.H;
import rpdtest.Scenario;

public class CrossbowShots implements Scenario {
	public String describe() { return "换弩、投掷、遗失背包与未鉴定弹药面板"; }

	private int[] gamblerRolls(Hero hero, MissileWeapon ammo) {
		int[] rolls = new int[32];
		hero.skin = HeroClasses.ROGUE_SKIN_GAMBLER;
		hero.belongings.thrownWeapon = ammo;
		Random.pushGenerator(1047);
		try {
			for (int i = 0; i < rolls.length; i++) rolls[i] = hero.damageRoll();
		} finally {
			Random.popGenerator();
			hero.belongings.thrownWeapon = null;
			hero.skin = 0;
		}
		return rolls;
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.ROGUE);
		Rat rat = h.spawn(new Rat(), Arena.c(13, 10));
		h.world("弩的加成只取当前持弩者的主手", () -> {
			Hero hero = Dungeon.hero;
			hero.STR = 10;
			for (MissileWeapon ammo : new MissileWeapon[]{new ThrowingSpear(), new Javelin(),
					new Trident(), new Dart(), new PoisonDart()}) {
				boolean dart = ammo instanceof Dart;
				String name = ammo.name();
				hero.belongings.setWeapon(null);
				ammo.info();
				int low = dart ? 1 : 2 * ammo.tier;
				int high = dart ? 2 : 5 * ammo.tier;
				float acc = ammo.accuracyFactor(hero, rat);
				float other = ammo.accuracyFactor(rat, hero);
				MeleeWeapon bow = dart ? new Crossbow() : new ScorpionCrossbow();
				bow.level(3);
				bow.identify();
				int best = dart ? 21 : high + 30;
				hero.belongings.setWeapon(bow);
				h.check(ammo.min() == low + 6 && ammo.max() == best, name + " 装备后不必先打开详情");
				h.check(ammo.accuracyFactor(hero, rat) == acc * (dart ? 1 : 1.5f), name + " 立即更新精准");
				Buff.affect(hero, BlessAWP.WeaponGetReady.class).set(100, 1);
				int preview = ammo.displayDamage(true);
				hero.belongings.thrownWeapon = ammo;
				try {
					h.check(preview == best && ammo.max() == preview, name + " 主手祝福不抬高弹药预览");
				} finally {
					hero.belongings.thrownWeapon = null;
					Buff.detach(hero, BlessAWP.WeaponGetReady.class);
				}
				ammo.throwPos(hero, rat.pos);
				h.check(ammo.accuracyFactor(rat, hero) == other, name + " 怪物不借用英雄精准");
				hero.belongings.thrownWeapon = ammo;
				try {
					ammo.info();
					h.check(ammo.min() == low + 6 && ammo.max() == best, name + " 结算时主手没有变成弹药");
				} finally {
					hero.belongings.thrownWeapon = null;
				}
				ammo.info();
				bow.level(30);
				int roll = ammo.damageRoll(rat);
				bow.level(3);
				h.check(roll >= low && roll <= high, name + " 其他角色掷点不借弩");
				MeleeWeapon spare = dart ? new Crossbow() : new ScorpionCrossbow();
				spare.identify();
				hero.belongings.setWeapon(spare);
				h.check(ammo.min() == low + 3 && ammo.max() == (dart ? 12 : high + 15), name + " 同种弩也只读当前等级");
				hero.belongings.setWeapon(dart ? new ScorpionCrossbow() : new Crossbow());
				h.check(ammo.min() == low && ammo.max() == high && ammo.accuracyFactor(hero, rat) == acc,
						name + " 换上不匹配的弩立即清空加成");
				hero.belongings.setWeapon(bow);
				ammo.info();
				Buff.affect(hero, LostInventory.class);
				h.check(ammo.min() == low && ammo.max() == high, name + " 遗失背包时无加成");
				Buff.detach(hero, LostInventory.class);
				ammo.augment = Weapon.Augment.DAMAGE;
				bow.levelKnown = false;
				bow.level(0);
				String typical = ammo.info();
				int shown = ammo.displayDamage(true);
				bow.level(30);
				h.check(ammo.info().equals(typical) && ammo.displayDamage(true) == shown, name + " 面板不泄露弩等级");
				h.check(ammo.damageRoll(hero) > high && ammo.info().equals(typical), name + " 实战按真实强化，之后面板仍隐藏等级");
				int[] unknownRolls = gamblerRolls(hero, ammo);
				bow.levelKnown = true;
				int cap = dart ? 102 : high + 165;
				h.check(Arrays.equals(unknownRolls, gamblerRolls(hero, ammo)) && Arrays.stream(unknownRolls).max().getAsInt() == cap,
						name + " 赌徒按真实上限掷点，鉴定前后一致且不计增幅");
				Languages original = Messages.lang();
				for (Languages lang : new Languages[]{Languages.ENGLISH, Languages.CHINESE}) {
					Messages.setup(lang);
					for (boolean known : new boolean[]{false, true}) {
						bow.levelKnown = known;
						String bonus = ammo.statsInfo();
						String separator = lang == Languages.CHINESE ? "~" : "-";
						h.check(bonus.contains(ammo.displayDamage(false) + separator + ammo.displayDamage(true))
								&& !bonus.contains("%%") && (dart || bonus.contains("50%")),
								name + " " + lang + " 加成文字匹配增幅后的面板 " + known);
					}
				}
				Messages.setup(original);
				bow.levelKnown = true;
				h.check(ammo.displayDamage(true) > shown && !ammo.info().equals(typical), name + " 鉴定后显示真实加成");
				hero.belongings.setWeapon(null);
				h.check(ammo.max() == high && ammo.min() == low, name + " 卸弩即清空加成");
			}
		});
	}
}
