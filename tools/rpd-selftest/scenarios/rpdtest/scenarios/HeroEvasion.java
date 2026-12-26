package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoSubclass;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoTalent;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUseItem;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.moonlight.FatedDraw.FatedDrawTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech.Shredded;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PaperCutter;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndHero;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndHeroInfo;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Image;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.List;

public class HeroEvasion implements Scenario {
	public String describe() { return "闪避值和闪避削减，图标与文字属性、招架、注定一抽和戏卡者介绍"; }

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.CARDTRICKSTER, "RPDTEST");
		int saved = h.get(() -> Dungeon.challenges);
		boolean old = h.get(SPDSettings::graphicStats);
		Hero hero = Dungeon.hero;
		h.world("闪避面板只查看属性", () -> {
			Dungeon.challenges |= Challenges.TEST_MODE;
			Reflect.set(hero, "defenseSkill", 17);
			hero.belongings.armor = null;
			h.check(hero.currentEvasion() == 17, "无装备闪避");
			Reflect.set(Buff.affect(hero, Shredded.class), "loss", 20);
			h.check(hero.currentEvasion() == 0, "扣减下限为零");
			Reflect.set(hero.buff(Shredded.class), "loss", 2);
			h.check(hero.currentEvasion() == 15, "显示当前值，已扣两点");
			Buff.prolong(hero, Bless.class, 5f);
			h.check(hero.currentEvasion() == 18.75f, "先扣削减再乘祝福");
			Buff.affect(hero, FatedDrawTracker.class).activate(hero);
			WndHero.lastIdx = 0;
		});
		for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
			String tag = lang == Languages.CHINESE ? "zh" : "en";
			h.world("切换语言", () -> Messages.setup(lang));
			for (boolean icons : new boolean[]{true, false}) {
				h.input("英雄属性", () -> {
					SPDSettings.graphicStats(icons);
					GameScene.show(new WndHero());
				});
				h.frames(5);
				WndHero w = h.findWindow(WndHero.class);
				h.require(w != null, "属性窗口出现");
				h.world("闪避与窗口边界", () -> {
					List<Gizmo> elements = Reflect.get(Reflect.get(w, "stats"), "members");
					boolean found = false, inside = true;
					for (Gizmo element : elements) if (element instanceof RenderedTextBlock) {
						RenderedTextBlock txt = (RenderedTextBlock)element;
						if (txt.text().equals("18.75")) found = true;
						inside &= txt.bottom() <= 160 && txt.right() <= 121;
					}
					h.check(found && inside, tag+" "+icons+" 显示包含祝福与削减的数值，文字未越界");
				});
				h.screenshot(tag + (icons ? "-icons" : "-text"));
				h.closeWindows();
			}
			h.input("戏卡者介绍", () -> GameScene.show(new WndHeroInfo(HeroClasses.CARDTRICKSTER)));
			h.frames(5);
			WndHeroInfo w = h.findWindow(WndHeroInfo.class);
			h.check(h.get(() -> {
				Object details = Reflect.get(w, "heroInfo");
				return Reflect.<Image[]>get(details, "icons").length == 3 && Reflect.<Object[]>get(details, "info").length == 3;
			}), tag + " 抽卡器、初始装备、鉴定物品各自对应图标");
			h.screenshot(tag + "-cards");
			h.closeWindows();
			h.input("裁纸刀", () -> GameScene.show(new WndInfoItem(new PaperCutter().identify())));
			h.frames(4);
			h.screenshot(tag + "-cutter");
			h.closeWindows();
			h.input("抽卡器", () -> GameScene.show(new WndUseItem(null, hero.belongings.getItem(CardDrawer.class))));
			h.frames(4);
			h.screenshot(tag + "-drawer");
			h.closeWindows();
			h.input("食物卡片", () -> GameScene.show(new WndInfoTalent(Talent.FOOD_CARD, 0, null)));
			h.frames(4);
			h.check(h.get(() -> Talent.FOOD_CARD.desc(false).split("\\n\\n").length == 2
					&& Talent.FOOD_CARD.desc(false).contains("100") && !CardType.BLANK.desc().contains("\n")),
					tag + " 食物卡片两段，空白卡只保留基础用法");
			h.screenshot(tag + "-food");
			h.closeWindows();
			h.input("收藏家", () -> GameScene.show(new WndInfoSubclass(HeroClasses.CARDTRICKSTER, HeroSubClasses.ILLUSIONIST)));
			h.frames(4);
			h.screenshot(tag + "-collector");
			h.closeWindows();
		}
		h.world("招架不会触发还击", () -> {
			Messages.setup(Languages.CHINESE);
			Buff.prolong(hero, Combo.ParryTracker.class, 1f);
			h.check(hero.currentEvasion() == Char.INFINITE_EVASION && hero.buff(Combo.RiposteTracker.class) == null,
					"必闪不受削减影响，也不登记反击");
			h.check(hero.buff(FatedDrawTracker.class).remainingChecks == 4, "查看不会消耗注定一抽");
			Buff.detach(hero, Combo.ParryTracker.class);
			Buff.detach(hero, Bless.class);
			Buff.detach(hero, Shredded.class);
			h.check(hero.currentEvasion() == 17, "清除后立即恢复");
			SPDSettings.graphicStats(old);
			Dungeon.challenges = saved;
		});
	}
}
