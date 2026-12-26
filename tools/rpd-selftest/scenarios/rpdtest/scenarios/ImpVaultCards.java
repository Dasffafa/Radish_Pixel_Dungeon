package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeldCardTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.TalentRequirement;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ImpVaultCards implements Scenario {
	public String describe() { return "宝库封存手牌，停止抽牌，返程恢复牌堆与按钮"; }

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.CARDTRICKSTER, "RPDTEST");
		h.world("准备攻击卡、下一张防御卡和免费抽牌次数", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.SPIN_MASTER;
			Talent.initSubclassTalents(hero);
			CardDeck deck = CardDeck.getOrCreate(hero);
			deck.held = new Card(CardType.ATTACK, 23);
			deck.drawPile.clear();
			deck.addToTop(new Card(CardType.BLANK));
			deck.addToTop(new Card(CardType.DEFENSE, 11));
			deck.freeDraws = 2;
			HeldCardTracker.sync(hero);
		});
		ImpVault.openEntrance(h, 23);
		h.require(h.get(() -> ActionIndicator.action instanceof HeldCardTracker), "主线攻击卡按钮可用");
		h.world("转化还有 49 回合", () -> Reflect.set(Dungeon.hero.cardDeck, "spinReady", Statistics.duration + Actor.now() + 49f));
		ImpVault.confirmEntrance(h);
		int remaining = h.get(() -> Dungeon.hero.cardDeck.spinCooldown());
		h.require(remaining >= 47 && remaining <= 49, "实际入库封存转化冷却 " + remaining);
		checkSealed(h, "进库");
		h.screenshot("vault");
		h.world("模拟旧版在宝库内补发抽卡器并保留手牌操作", () -> {
			Hero hero = Dungeon.hero;
			if (hero.belongings.getItem(CardDrawer.class) == null) new CardDrawer().collect(hero.belongings.backpack);
			ActionIndicator.setAction(Buff.affect(hero, HeldCardTracker.class));
		});
		h.saveAndReload();
		checkSealed(h, "旧档重载");
		h.world("尝试从遗留出牌回调打出攻击卡", () -> {
			Hero hero = Dungeon.hero;
			CardEffects.play(hero, hero.cardDeck.held, hero.pos + Dungeon.level.width());
		});
		h.frames(15);
		h.waitReady();
		h.check(h.get(() -> originalHand(Dungeon.hero.cardDeck)), "库内遗留回调不能消耗手牌");
		Card original = h.get(() -> Dungeon.hero.cardDeck.held);
		h.world("模拟空手入库且抽牌冷却结束", () -> {
			Hero hero = Dungeon.hero;
			hero.cardDeck.held = null;
			HeldCardTracker.clear(hero);
			CardDrawer.cancelCooldown(hero);
		});
		h.rest(2);
		h.waitReady();
		h.world("自动与手动抽牌均暂停", () -> {
			Hero hero = Dungeon.hero;
			h.check(hero.cardDeck.held == null && hero.cardDeck.freeDraws == 2, "未自动抽牌或消耗免费次数");
			h.check(hero.cardDeck.spinCooldown() == remaining, "空转大师的计时在宝库中暂停");
			h.check(!CardDrawer.drawCard(hero) && hero.cardDeck.held == null, "不能手动抽牌");
			Card stored = new Card(CardType.BLANK);
			hero.cardDeck.stored.add(stored);
			CardEffects.playStored(hero, stored);
			h.check(hero.cardDeck.held == null && hero.cardDeck.stored.contains(stored), "存储槽不能绕过封存出牌");
			h.check(!CardDrawer.compress(hero) && hero.cardDeck.stored.remove(stored), "封存期间不能压缩空白卡");
			hero.cardDeck.held = original;
			HeldCardTracker.sync(hero);
			h.check(!(ActionIndicator.action instanceof HeldCardTracker), "重新同步也不显示手牌");
		});
		h.world("库内首次满足抽卡器天赋需求", () -> {
			Hero hero = Dungeon.hero;
			hero.talents.get(2).put(Talent.SPIN_CARD, 1);
			TalentRequirement.sync(hero);
			h.check(hero.belongings.getItem(CardDrawer.class) == null
					&& !hero.talentRequirementItems.contains(CardDrawer.class.getName()), "新天赋不提前发放或登记抽卡器");
		});
		h.saveAndReload();
		checkSealed(h, "再次重载");
		ImpVault.takeStatue(h);
		ImpVault.leave(h);
		checkRestored(h, "出库");
		h.screenshot("restored");
		h.saveAndReload();
		checkRestored(h, "主线读档");
		int resumed = h.get(() -> Dungeon.hero.cardDeck.spinCooldown());
		h.check(resumed > 0 && resumed <= remaining, "出库恢复原冷却");
		h.rest(2);
		h.check(h.get(() -> Dungeon.hero.cardDeck.spinCooldown()) == resumed - 2, "出库继续计时");
		h.world("返程后可以继续抽牌", () -> {
			Hero hero = Dungeon.hero;
			hero.cardDeck.playDone(hero.cardDeck.held);
			HeldCardTracker.clear(hero);
			h.check(CardDrawer.drawCard(hero) && hero.cardDeck.held.type == CardType.DEFENSE
					&& hero.cardDeck.freeDraws == 1 && ActionIndicator.action instanceof HeldCardTracker,
					"下一张仍是原定防御卡，仅消耗一次免费抽牌");
		});
	}

	static boolean originalHand(CardDeck deck) {
		return deck.held != null && deck.held.type == CardType.ATTACK && deck.held.power == 23
				&& deck.drawPile.size() == 2 && deck.drawPile.get(0).type == CardType.BLANK
				&& deck.drawPile.get(1).type == CardType.DEFENSE && deck.drawPile.get(1).power == 11
				&& deck.freeDraws == 2;
	}

	private static void checkSealed(H h, String phase) {
		h.check(h.get(() -> originalHand(Dungeon.hero.cardDeck)), phase + " 保留手牌、顺序及免费抽牌次数");
		h.check(h.get(() -> Dungeon.hero.belongings.getItem(CardDrawer.class) == null), phase + " 不补发抽卡器");
		h.check(h.get(() -> !(ActionIndicator.action instanceof HeldCardTracker)
				&& Dungeon.hero.buff(HeldCardTracker.class) == null), phase + " 隐藏手牌操作");
	}

	private static void checkRestored(H h, String phase) {
		h.check(h.get(() -> originalHand(Dungeon.hero.cardDeck)), phase + " 牌堆及手牌恢复");
		h.check(h.get(() -> Dungeon.hero.talentRequirementItems.contains(CardDrawer.class.getName())), phase + " 新天赋在主线登记原抽卡器");
		h.check(h.get(() -> Dungeon.hero.belongings.getAllItems(CardDrawer.class).size() == 1
				&& Dungeon.quickslot.getItem(0) == Dungeon.hero.belongings.getItem(CardDrawer.class)), phase + " 唯一抽卡器与快捷键恢复");
		h.check(h.get(() -> ActionIndicator.action instanceof HeldCardTracker
				&& ActionIndicator.action == Dungeon.hero.buff(HeldCardTracker.class)), phase + " 唯一攻击卡按钮恢复");
	}
}
