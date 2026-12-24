package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.WeaponFamily;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ZombieHand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ZombieHand.Infection;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import rpdtest.H;
import rpdtest.Scenario;

import java.util.Arrays;

public class ZombieHandCombat implements Scenario {
	public String describe() { return "僵尸之手命中计时、腐化与定命互斥、净化和读档"; }

	public static class Resistant extends Rat {
		boolean evade;
		@Override public boolean isImmune(Class effect) {
			return effect == Corruption.class || super.isImmune(effect);
		}
		@Override public int defenseSkill(Char attacker) { return evade ? INFINITE_EVASION : 0; }
	}

	public void run(H h) {
		Arena.start(h);
		Hero hero = Dungeon.hero;
		ZombieHand hand = new ZombieHand();
		Rat rat = Arena.dummy(h, Arena.c(11,10));
		Resistant immune = h.spawn(new Resistant(), Arena.c(9,10));
		Rat cleansed = Arena.dummy(h, Arena.c(10,9));
		Rat changed = Arena.dummy(h, Arena.c(10,11));
		int killed = Statistics.enemiesSlain;
		h.world("初始属性、命中与刷新", () -> {
			for (Category cat : new Category[]{Category.WEP_T3, Category.WEP_T3_NEW}) {
				int i = Arrays.asList(cat.classes).indexOf(ZombieHand.class);
				h.check(i >= 0 && cat.classes.length == cat.probs.length && cat.probs[i] == 5, cat.name() + " 权重");
			}
			h.check(Catalog.MELEE_WEAPONS.items().contains(ZombieHand.class)
					&& WeaponFamily.of(hand) == WeaponFamily.FIST, "图鉴和打击分类");
			h.check(hand.tier == 3 && hand.STRReq(0) == 14 && hand.min(0) == 2 && hand.max(0) == 20
					&& hand.min(3) == 8 && hand.max(3) == 29, "初始属性与成长");
			hero.STR = 20;
			hero.belongings.weapon = hand;
			hand.level(24);
			h.check(hand.statsInfo().contains("100"), "鉴定前不泄露等级");
			hand.identify();
			h.check(hand.statsInfo().contains("4"), "鉴定后显示倒计时");
			immune.state = immune.PASSIVE;
			immune.HP = immune.HT = 999;
			immune.evade = true;
			h.check(!hero.attack(immune) && immune.buff(Infection.class) == null, "未命中不感染");
			immune.evade = false;
			h.require(hero.attack(rat, 1, 0, Char.INFINITE_ACCURACY), "命中");
			Infection first = rat.buff(Infection.class);
			h.require(first != null, "施加感染");
			h.check(first.cooldown() == 4, "24级倒计时为4，实际 " + first.cooldown());
			hand.level(0);
			hero.attack(rat, 1, 0, Char.INFINITE_ACCURACY);
			h.check(rat.buff(Infection.class) == first && first.cooldown() == 4, "重复攻击不延长也不重置");
			hand.level(24);
			hero.attack(cleansed, 1, 0, Char.INFINITE_ACCURACY);
			cleansed.buff(Infection.class).detach();
			hero.attack(changed, 1, 0, Char.INFINITE_ACCURACY);
			changed.alignment = Char.Alignment.ALLY;
			hand.level(25);
			h.require(hero.attack(immune, 1, 0, Char.INFINITE_ACCURACY), "命中免疫腐化目标");
			h.check(immune.buff(Doom.class) != null && immune.buff(Corruption.class) == null
					&& immune.buff(Infection.class) == null, "零等待立刻对免疫目标施加定命");
			hero.attack(immune, 1, 0, Char.INFINITE_ACCURACY);
			h.check(immune.buff(Infection.class) == null, "已经定命不重复感染");
			rat.state = rat.PASSIVE;
			immune.state = immune.PASSIVE;
			cleansed.state = cleansed.PASSIVE;
			changed.state = changed.PASSIVE;
		});
		h.rest(1);
		h.saveAndReload();
		Rat target = h.get(() -> (Rat) Actor.findChar(Arena.c(11,10)));
		h.require(target != null && target.buff(Infection.class) != null, "感染跨读档");
		h.check(h.get(() -> target.buff(Infection.class).cooldown() == 3), "倒计时读档无重置");
		h.rest(2);
		h.check(h.get(() -> target.alignment == Char.Alignment.ENEMY), "倒计时到期前仍为敌对");
		h.rest(2);
		h.world("到期时重新检查目标", () -> {
			h.check(target.alignment == Char.Alignment.ALLY && target.buff(Corruption.class) != null
					&& target.buff(Infection.class) == null && target.buff(Doom.class) == null, "腐化成功");
			h.check(Actor.findChar(Arena.c(10,9)).buff(Corruption.class) == null, "净化不转化");
			h.check(Actor.findChar(Arena.c(10,11)).buff(Corruption.class) == null, "提前友善不转化");
			h.check(Statistics.enemiesSlain == killed + 1, "只结算一次击败奖励");
		});
	}
}
