package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SnipersMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.custom.dict.Dict;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.EtherealChains;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Tonfa;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoBuff;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.EnchantmentText.readable;

public class HuntressText implements Scenario {

	public String describe() { return "女猎手与教授的武器说明、狙击标记、圆球及充能数值"; }

	private void check(H h, Languages language) {
		Messages.setup(language);
		boolean zh = language == Languages.CHINESE;
		String summary = HeroClasses.HUNTRESS.shortDesc(0);
		h.check(readable(summary, zh) && (!zh || summary.contains("投掷武器")), language + " 女猎手简介");
		String sphere = HeroClasses.MOONLIGHT.desc(HeroClasses.MOONLIGHT_SKIN_SPHERE);
		h.check(readable(sphere, zh) && sphere.contains("16%") && sphere.contains(zh ? "2回合" : "2 turns"),
				language + " 圆球的麻痹时间");
		String stats = new Tonfa().statsInfo();
		h.check(readable(stats, zh) && stats.contains("20%") && stats.contains("5%"), language + " 东方棍充能");

		SpiritBow bow = Dungeon.hero.belongings.getItem(SpiritBow.class);
		SnipersMark mark = new SnipersMark();
		String sniper = HeroSubClasses.SNIPER.desc();
		h.check(readable(sniper, zh) && readable(mark.desc(), zh) && sniper.contains(zh ? "不相邻" : "adjacent"),
				language + " 远程穿甲条件");
		String delay = zh ? "基础耗时" : "base attack time";
		h.check(sniper.contains(delay) && mark.desc().contains(delay), language + " 标明追击的基础耗时");
		for (Weapon.Augment augment : Weapon.Augment.values()) {
			bow.augment = augment;
			String action = mark.actionName();
			h.check(readable(action, zh) && mark.desc().contains(action) && sniper.contains(action),
					language + " 狙击标记说明和实际动作一致 " + action);
		}
		bow.augment = Weapon.Augment.NONE;
		String normal = bow.info();
		h.check(readable(normal, zh) && normal.contains(zh ? "每支箭" : "Each arrow"), language + " 灵能短弓");
		int skin = Dungeon.hero.skin;
		try {
			Dungeon.hero.skin = HeroClasses.HUNTRESS_SKIN_PROFESSOR;
			String chalk = bow.info();
			h.check(readable(chalk, zh) && chalk.contains(zh ? "每截粉笔" : "Each piece")
					&& !chalk.contains(zh ? "弓" : "bow") && !chalk.contains(zh ? "箭" : "arrow"),
					language + " 盒装粉笔的专属说明");
			if (zh) GameScene.show(new WndInfoItem(bow));
		} finally {
			Dungeon.hero.skin = skin;
		}
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		h.world("核对女猎手和皮肤的实际词条", () -> {
			check(h, Languages.ENGLISH);
			check(h, Languages.CHINESE);
		});
		h.frames(24);
		h.screenshot("chalk");
		h.closeInfoWindows();

		h.world("核对锁链经验充能和手册", () -> {
			EtherealChains chains = new EtherealChains();
			EtherealChains.chainsRecharge buff = chains.new chainsRecharge();
			Reflect.set(buff, "target", Dungeon.hero);
			buff.gainExp(1f);
			float earned = Reflect.get(chains, "partialCharge");
			h.check(earned == 10 && Dict.description("artifact_chain").contains((int) earned + "点充能"),
					"阈值处的锁链每级经验充能与手册一致");
			Reflect.set(chains, "charge", 10);
			buff.gainExp(1f);
			float total = Reflect.get(chains, "partialCharge");
			h.check(total - earned == 5, "两倍阈值时经验充能减半");
		});
		h.world("核对追击耗时与攻速加成", () -> {
			SpiritBow bow = Dungeon.hero.belongings.getItem(SpiritBow.class);
			bow.sniperSpecial = true;
			bow.augment = Weapon.Augment.SPEED;
			h.check(bow.delayFactor(Dungeon.hero) == 1f, "齐射基础耗时1回合");
			bow.augment = Weapon.Augment.DAMAGE;
			h.check(bow.delayFactor(Dungeon.hero) == 2f, "强射基础耗时2回合");
			Dungeon.hero.belongings.ring = new RingOfFuror();
			Dungeon.hero.belongings.ring.activate(Dungeon.hero);
			h.check(bow.delayFactor(Dungeon.hero) < 2f, "攻速提高后强射耗时缩短");
			bow.augment = Weapon.Augment.SPEED;
			h.check(bow.delayFactor(Dungeon.hero) < 1f, "攻速提高后齐射耗时缩短");
			bow.augment = Weapon.Augment.NONE;
			h.check(bow.delayFactor(Dungeon.hero) == 0f, "速射不耗时");
			bow.sniperSpecial = false;
			GameScene.show(new WndInfoBuff(new SnipersMark()));
		});
		h.frames(24);
		h.screenshot("mark");
		h.closeInfoWindows();
	}
}
