package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BarkskinToyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HealingBlocked;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal.WarriorShield;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.WeaponFamily;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RavenousHydra;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RavenousHydra.Recovery;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import rpdtest.H;
import rpdtest.Scenario;

import java.util.Arrays;

public class Hydra implements Scenario {
	public String describe() { return "贪欲九头蛇命中加盾，分层扣盾，缓回与药水独立并可读档"; }

	public static class Target extends Rat {
		boolean evade;
		@Override public int defenseSkill(Char attacker) { return evade ? INFINITE_EVASION : 0; }
	}

	private void info(H h, RavenousHydra axe, Languages lang) {
		h.world("查看武器", () -> {
			Messages.setup(lang);
			String text = axe.info();
			h.check(!text.contains("!!!") && !text.contains("%d") && text.contains("20%")
					&& text.contains(WeaponFamily.Form.SLASH.label()), lang + " 武器效果与分类");
			GameScene.show(new WndInfoItem(axe));
		});
		h.frames(5);
		WndInfoItem window = h.findWindow(WndInfoItem.class);
		h.check(window != null && h.get(() -> window.camera.height <= PixelScene.uiCamera.height
				&& window.camera.width <= PixelScene.uiCamera.width), lang + " 物品窗不超屏");
		h.screenshot("hydra-" + lang);
		h.closeWindows();
	}

	private int pending(Char ch) {
		Recovery healing = ch.buff(Recovery.class);
		return healing == null ? 0 : Integer.parseInt(healing.iconTextDisplay());
	}

	@Override public void run(H h) {
		Arena.start(h, HeroClasses.ROGUE);
		Hero hero = Dungeon.hero;
		RavenousHydra axe = new RavenousHydra();
		Target rat = new Target();
		rat.HT = rat.HP = 800;
		rat.state = rat.PASSIVE;
		h.spawn(rat, Arena.c(11, 10));
		Languages original = h.get(Messages::lang);
		h.world("武器属性与掉落池", () -> {
			for (Category deck : new Category[]{Category.WEP_T5, Category.WEP_T5_NEW}) {
				int i = Arrays.asList(deck.classes).indexOf(RavenousHydra.class);
				h.check(i >= 0 && deck.classes.length == deck.probs.length && deck.probs[i] == 5,
						deck.name() + " 五阶武器权重");
			}
			h.check(Catalog.MELEE_WEAPONS.items().contains(RavenousHydra.class), "图鉴收录");
			h.check(axe.tier == 5 && axe.STRReq(0) == 20 && axe.STRReq(3) == 18, "五阶与力量需求");
			h.check(axe.min(0) == 4 && axe.max(0) == 40 && axe.min(3) == 7 && axe.max(3) == 58, "基础与成长");
			h.check(WeaponFamily.of(axe) == WeaponFamily.AXE, "斩击斧");
			hero.STR = 20;
			axe.identify();
			hero.belongings.weapon = axe;
			Buff.detach(hero, Regeneration.class);
			hero.HP = 50;
		});
		info(h, axe, Languages.CHINESE);
		info(h, axe, Languages.ENGLISH);
		h.world("闪避与连续命中", () -> {
			Messages.setup(original);
			rat.evade = true;
			h.check(!hero.attack(rat) && hero.shielding() == 0 && pending(hero) == 0, "未命中不触发");
			rat.evade = false;
			h.require(hero.attack(rat, 1, 0, Char.INFINITE_ACCURACY), "普通攻击命中");
			h.check(hero.shielding() == 3 && pending(hero) == 1 && hero.HP == 50, "先加四盾再转一点，不立即回血");
			hero.attack(rat, 1, 0, Char.INFINITE_ACCURACY);
			hero.attack(rat, 1, 0, Char.INFINITE_ACCURACY);
			h.check(hero.shielding() == 8 && pending(hero) == 4, "连续命中按总盾转化，未结算部分累积");
			h.check(rat.shielding() == 0 && pending(rat) == 0, "效果只给持有者");
			Buff.detach(hero, Barrier.class);
			Buff.affect(hero, WarriorShield.class).setShield(40);
			Buff.affect(hero, Healing.class).setHeal(9, 0, 3);
			hero.attack(rat, 1, 0, Char.INFINITE_ACCURACY);
			h.check(hero.buff(Barrier.class) == null && hero.buff(WarriorShield.class).shielding() == 35
					&& hero.shielding() == 35 && pending(hero) == 13, "四十四盾取整转九点，先扣奥术护盾");
			h.check(hero.buff(Healing.class).iconTextDisplay().equals("9"), "不覆盖原有治疗药水");
			HealingBlocked.block(hero, 2);
			rat.state = rat.PASSIVE;
		});
		h.rest(1);
		h.check(hero.HP == 50 && pending(hero) == 13, "禁疗时不消耗待回复量");
		h.world("解除禁疗", () -> Buff.detach(hero, HealingBlocked.class));
		h.rest(1);
		h.check(hero.HP == 54 && pending(hero) == 12 && hero.buff(Healing.class).iconTextDisplay().equals("6"),
				"药水每回合三点与九头蛇每回合一点各自生效");
		h.world("升级武器", () -> axe.level(3));
		h.saveAndReload();
		h.world("重载", () -> {
			Hero loaded = Dungeon.hero;
			h.check(loaded.belongings.weapon instanceof RavenousHydra && loaded.belongings.weapon.level() == 3,
					"重载保留武器和等级");
			h.check(pending(loaded) == 12 && loaded.buff(Healing.class).iconTextDisplay().equals("6"),
					"重载保留两种待回复量");
			Buff.detach(loaded, WarriorShield.class);
			loaded.attack(Dungeon.level.findMob(Arena.c(11, 10)), 1, 0, Char.INFINITE_ACCURACY);
			h.check(loaded.shielding() == 6 && pending(loaded) == 13, "三级命中获得七盾再转一点");
			Buff.detach(loaded, Recovery.class);
			Buff.detach(loaded, Barrier.class);
			Buff.affect(loaded, BarkskinToyBuff.class);
			int hp = loaded.HP;
			loaded.attack(Dungeon.level.findMob(Arena.c(11, 10)), 1, 0, Char.INFINITE_ACCURACY);
			h.check(loaded.buff(Barrier.class) == null && pending(loaded) == 0, "树肤下命中不会留下隐形盾或凭空回血");
			loaded.damage(new DamageInfo(5, DamageType.PHYSICAL_NO_ARMOR, null, null, this));
			h.check(loaded.HP == hp - 5, "禁盾时受击正常掉血");
		});
	}
}
