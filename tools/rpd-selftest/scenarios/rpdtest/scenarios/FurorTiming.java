package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Gloves;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.JutteChampionWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scimitar;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class FurorTiming implements Scenario {

	public String describe() { return "狂怒之戒与剑舞只结算一次，核对女猎手实战、空手、十手、投掷和狙击追击"; }

	private void check(H h, String label, float actual, float expected) {
		h.check(Math.abs(actual - expected) < 0.001f, label + "，实际 " + actual + "，期望 " + expected);
	}

	private void strike(H h, int cell, float expected, String label) {
		float start = h.get(() -> Dungeon.hero.time);
		h.tap(cell);
		check(h, label, h.get(() -> Dungeon.hero.time) - start, expected);
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		int cell = Arena.c(11, 10);
		Arena.dummy(h, cell);
		h.world("基础手套和双诅咒", () -> {
			Hero hero = Dungeon.hero;
			Reflect.set(hero, "attackSkill", Char.INFINITE_ACCURACY);
			h.require(hero.belongings.weapon instanceof Gloves, "女猎手初始手套");
			check(h, "无戒指", hero.attackDelay(), 0.5f);
			RingOfFuror first = new RingOfFuror(), other = new RingOfFuror();
			hero.belongings.ring = first;
			first.identify();
			first.cursed = true;
			first.activate(hero);
			check(h, "一枚诅咒戒指", hero.attackDelay(), 0.5f / 0.6f);
			hero.belongings.misc = other;
			other.identify();
			other.cursed = true;
			other.activate(hero);
			check(h, "攻速剩余两成", RingOfFuror.attackSpeedMultiplier(hero), 0.2f);
			check(h, "武器手套", hero.belongings.weapon.delayFactor(hero), 2.5f);
			check(h, "女猎手英雄", hero.attackDelay(), 2.5f);
			for (Languages language : new Languages[]{Languages.ENGLISH, Languages.CHINESE}) {
				Messages.setup(language);
				String stats = first.statsInfo();
				h.check(stats.contains("40%") && stats.contains("80%") && !stats.contains("-")
						&& stats.contains(language == Languages.CHINESE ? "降低" : "reduce"), "诅咒单枚和合计减速 " + language);
			}
			GameScene.show(new WndInfoItem(first));
		});
		h.frames(18);
		h.screenshot("cursed");
		h.closeWindows();
		strike(h, cell, 2.5f, "手套近战一次");
		h.saveAndReload();
		h.world("读档后逐件比较", () -> {
			Hero hero = Dungeon.hero;
			Reflect.set(hero, "attackSkill", Char.INFINITE_ACCURACY);
			check(h, "读档手套", hero.attackDelay(), 2.5f);
			hero.belongings.weapon = null;
			check(h, "空手", hero.attackDelay(), 5f);
			hero.belongings.weapon = new JutteChampionWeapon();
			check(h, "十手", hero.attackDelay(), 3.75f);
			hero.belongings.weapon = new WornShortsword();
			check(h, "短剑", hero.attackDelay(), 5f);
			hero.belongings.abilityWeapon = new Gloves();
			check(h, "临时技能用手套", hero.attackDelay(), 2.5f);
			hero.belongings.abilityWeapon = null;
			hero.belongings.thrownWeapon = new ThrowingKnife();
			check(h, "投掷飞刀", hero.attackDelay(), 5f);
			SpiritBow bow = hero.belongings.getItem(SpiritBow.class);
			hero.belongings.thrownWeapon = bow.knockArrow();
			bow.sniperSpecial = true;
			bow.augment = Weapon.Augment.DAMAGE;
			check(h, "实际射击耗时", bow.knockArrow().castDelay(hero, cell), 10f);
			check(h, "狙击强射", hero.attackDelay(), 10f);
			bow.augment = Weapon.Augment.SPEED;
			check(h, "狙击齐射", hero.attackDelay(), 5f);
			bow.augment = Weapon.Augment.NONE;
			check(h, "狙击速射", hero.attackDelay(), 0f);
			bow.sniperSpecial = false;
			hero.belongings.thrownWeapon = null;
		});
		strike(h, cell, 5f, "短剑近战一次");
		h.world("增益与魔免", () -> {
			Hero hero = Dungeon.hero;
			Buff.affect(hero, MagicImmune.class, 3f);
			check(h, "魔免屏蔽戒指", hero.attackDelay(), 1f);
			Buff.detach(hero, MagicImmune.class);
			hero.belongings.ring.cursed = false;
			hero.belongings.misc.cursed = false;
			String stats = ((RingOfFuror)hero.belongings.ring).statsInfo();
			h.check(stats.contains("提升") && stats.contains("40%"),
					"正常戒指保留加速说明");
			check(h, "双正常戒指", hero.attackDelay(), 1f / 1.4f);
			Buff.affect(hero, Scimitar.SwordDance.class);
			check(h, "双戒加剑舞", hero.attackDelay(), 0.5f);
			hero.belongings.weapon = null;
			check(h, "空手双戒加剑舞", hero.attackDelay(), 0.5f);
			hero.belongings.weapon = new Gloves();
			check(h, "手套双戒加剑舞", hero.attackDelay(), 0.25f);
			Buff.detach(hero, Scimitar.SwordDance.class);
		});
		strike(h, cell, 0.5f / 1.4f, "正加成手套近战一次");
	}
}
