package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.items.FlashCrystal;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.Artificer;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.talents.moonlight.SharpeningEdgeTalent;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipmentTransmuter;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Aberforth;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTransmutation;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class MiningPickaxe implements Scenario {
	public String describe() { return "铁匠镐子不能在交还前收录、吞噬或嬗变，正常交回时保留原件"; }

	static void accept(H h) {
		h.newGame(HeroClasses.CARDTRICKSTER, "RPDTEST");
		h.gotoLevel(h.get(() -> Dungeon.layout.at(14)), CavesLevel.class);
		h.world("向铁匠领取镐子", () -> {
			Dungeon.hero.subClass = HeroSubClasses.ILLUSIONIST;
			Talent.initSubclassTalents(Dungeon.hero);
			for (Mob mob : Dungeon.level.mobs) if (mob instanceof Blacksmith) {
				mob.interact(Dungeon.hero);
				return;
			}
			throw new AssertionError("未生成铁匠");
		});
		h.frames(6);
		h.closeWindows();
		h.frames(6);
		h.closeWindows();
		h.waitReady();
		h.require(h.get(() -> Blacksmith.Quest.given() && Dungeon.hero.belongings.getItem(Pickaxe.class) != null), "接取任务");
		h.check(h.get(() -> Pickaxe.neededForQuest(Dungeon.hero.belongings.getItem(Pickaxe.class))), "入矿前保护同样生效");
	}

	static void enter(H h) {
		h.world("进入矿洞", () -> Dungeon.level.activateTransition(Dungeon.hero,
				Dungeon.level.requireTransition("mining:main-" + Blacksmith.Quest.entranceDepth())));
		h.frames(5);
		h.chooseOption(0);
		h.waitReady();
		h.closeWindows();
		h.require(h.get(() -> Dungeon.level instanceof MiningLevel && Blacksmith.Quest.started()), "矿洞已生成");
	}

	private static WndBag.ItemSelector select(H h, Item item, String action) {
		h.use(item, action);
		h.frames(6);
		WndBag bag = h.findWindow(WndBag.class);
		h.require(bag != null, "装备选择窗口正常打开");
		WndBag.ItemSelector selector = h.get(() -> Reflect.get(bag, "selector"));
		h.input("收起选择窗口", bag::hide);
		h.frames(4);
		return selector;
	}

	static void exit(H h) {
		h.world("爬上矿洞出口", () -> Dungeon.level.activateTransition(Dungeon.hero,
				Dungeon.level.requireTransition("mining:main-" + Blacksmith.Quest.entranceDepth())));
		h.frames(7);
	}

	private static void beforeEntry(H h) {
		Hero hero = Dungeon.hero;
		Pickaxe pick = hero.belongings.getItem(Pickaxe.class);
		FlashCrystal flash = h.give(new FlashCrystal());
		WndBag.ItemSelector selector = select(h, flash, FlashCrystal.AC_APPLY);
		h.world("下矿前的闪晶、砥砺锋芒、十手和即用改装", () -> {
			h.check(!selector.itemSelectable(pick), "闪晶不能摧毁未强化的任务镐子");
			selector.onSelect(pick);
			h.check(hero.belongings.contains(flash) && hero.belongings.contains(pick) && pick.trueLevel() == 0,
					"过期的闪晶选择不扣物品也不改变等级");
			pick.level(1);
			h.check(selector.itemSelectable(pick), "降级不会摧毁时仍可使用闪晶");
			pick.level(0);

			hero.talents.get(0).put(Talent.SHARPENING_EDGE, 1);
			Sword target = new Sword();
			h.require(target.collect() && !target.isIdentified(), "准备未鉴定武器");
			h.check(!pick.actions(hero).contains(Pickaxe.AC_SHARPENING_EDGE)
					&& !SharpeningEdgeTalent.canUse(hero, pick), "不能牺牲镐子来鉴定");
			SharpeningEdgeTalent.execute(hero, pick, target);
			h.check(hero.belongings.contains(pick) && !target.isIdentified(), "直接调用也不牺牲镐子");
			hero.talents.get(0).remove(Talent.SHARPENING_EDGE);
			hero.subClass = HeroSubClasses.ARTIFICER;
			hero.talents.get(2).put(Talent.READY_MODIFICATION, 1);
			Rat ally = new Rat();
			ally.alignment = Char.Alignment.ALLY;
			h.check(!pick.actions(hero).contains(Pickaxe.AC_READY_THROW)
					&& !Artificer.canReadyModify(hero, ally, pick) && Artificer.canReadyModify(hero, ally, target),
					"即用改装允许普通武器，不允许将镐子交给友军");
			hero.talents.get(2).remove(Talent.READY_MODIFICATION);
			hero.subClass = HeroSubClasses.JUTTE_CHAMPION;
			h.check(!pick.actions(hero).contains(Pickaxe.AC_CONVERT_TO_JUTTE), "不可将镐子转换为十手");
			pick.execute(hero, Pickaxe.AC_CONVERT_TO_JUTTE);
			h.check(hero.belongings.contains(pick), "直调转换也保留镐子");
			hero.subClass = HeroSubClasses.ILLUSIONIST;
		});
	}

	public void run(H h) {
		accept(h);
		beforeEntry(h);
		enter(h);
		Hero hero = Dungeon.hero;
		Pickaxe pick = hero.belongings.getItem(Pickaxe.class);
		h.world("准备空白卡", () -> {
			if (hero.cardDeck.held == null) CardDrawer.drawCard(hero);
			h.require(hero.cardDeck.held != null && hero.cardDeck.held.type == CardType.BLANK, "抽到空白卡");
		});
		WndBag.ItemSelector card = select(h, hero.belongings.getItem(CardDrawer.class), CardDrawer.AC_TRANSFORM);
		h.world("收录确认时再次校验", () -> {
			h.check(!card.itemSelectable(pick), "收录列表禁用镐子");
			card.onSelect(pick);
			h.check(hero.cardDeck.held.type == CardType.BLANK && hero.belongings.contains(pick), "原卡和镐子都保留");
		});
		Aberforth blade = h.give(new Aberforth());
		WndBag.ItemSelector devour = select(h, blade, Aberforth.AC_ADSORB);
		h.world("吞噬、旧快捷操作与嬗变", () -> {
			h.check(!devour.itemSelectable(pick), "魔剑不能选中镐子");
			devour.onSelect(pick);
			h.check(hero.belongings.contains(pick), "魔剑确认时同样拦截");
			pick.execute(hero, Item.AC_DROP);
			pick.execute(hero, Item.AC_THROW);
			h.check(hero.belongings.contains(pick) && !pick.actions(hero).contains(Item.AC_THROW)
					&& !pick.actions(hero).contains(Item.AC_DROP), "快捷操作不能丢弃或投掷镐子");
			h.check(ScrollOfTransmutation.changeItem(pick) == null, "拒绝直接嬗变");
			EquipmentTransmuter.transmuteAll(hero);
			h.check(hero.belongings.getItem(Pickaxe.class) == pick && Pickaxe.miningTool(hero) == pick,
					"整包嬗变保留任务镐子");
		});
		h.give(new DarkGold().quantity(5));
		h.world("测试装备中的诅咒镐子", () -> {
			pick.detachAll(hero.belongings.backpack);
			hero.belongings.setWeapon(pick);
			pick.cursed = true;
			pick.level(3);
		});
		exit(h);
		h.chooseOption(0);
		h.waitReady();
		h.closeWindows();
		h.world("检查镐子回购", () -> {
			h.check(Blacksmith.Quest.completed() && Dungeon.depth == Dungeon.layout.at(14)
					&& Blacksmith.Quest.favor == 250 && Statistics.questScores[2] == 250, "正常返回并结算暗金");
			h.check(hero.belongings.getItem(Pickaxe.class) == null && Blacksmith.Quest.pickaxe == pick
					&& pick.cursed && pick.level() == 3, "铁匠保留交还的实体及属性");
			h.check(!Pickaxe.neededForQuest(pick) && ScrollOfTransmutation.changeItem(pick) != null, "任务完成后恢复普通用途");
		});
	}
}
