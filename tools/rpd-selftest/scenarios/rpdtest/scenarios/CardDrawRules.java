package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeldCardTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.events.ReadScrollEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardFactory;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import rpdtest.H;
import rpdtest.Scenario;

import java.util.ArrayList;

public class CardDrawRules implements Scenario {
	public String describe() { return "食物卡片的牌序和存储卡、免冷却次数的抽牌边界"; }

	private void rations(H h) {
		Hero hero = Dungeon.hero;
		hero.lvl = 6;
		CardDeck deck = hero.cardDeck = CardDeck.starterDeck();
		hero.upgradeTalent(Talent.FOOD_CARD);
		Card first = deck.peekTop(1).get(0);
		h.require(first.type == CardType.SMALL_RATION, "第一级仍置顶");
		hero.upgradeTalent(Talent.FOOD_CARD);
		h.check(deck.drawPile.size() == 22 && deck.drawPile.get(21) == first
				&& deck.drawPile.get(10).type == CardType.SMALL_RATION, "连续加点时两张口粮之间隔十张牌");

		CardDeck held = CardDeck.starterDeck();
		held.held = first;
		held.applyTalent(Talent.FOOD_CARD, 2);
		h.check(held.held == first && held.drawPile.get(10).type == CardType.SMALL_RATION, "手里有口粮也错开");
		CardDeck removed = CardDeck.starterDeck();
		removed.applyTalent(Talent.FOOD_CARD, 2);
		h.check(removed.count(CardType.SMALL_RATION) == 1 && removed.peekTop(1).get(0).type == CardType.SMALL_RATION,
				"第一张已删时只补第二张并置顶");
		for (int size : new int[]{1, 2, 3, 10, 19, 20, 21}) {
			for (int at = 0; at < size; at++) {
				CardDeck pile = new CardDeck();
				for (int i = 0; i < size; i++) pile.addToTop(i == at ? first : CardFactory.blank());
				ArrayList<Card> old = new ArrayList<>(pile.drawPile);
				pile.applyTalent(Talent.FOOD_CARD, 2);
				Card added = null;
				for (Card card : pile.drawPile) {
					if (card != first && card.type == CardType.SMALL_RATION) added = card;
				}
				int gap = Math.abs(pile.drawPile.indexOf(first) - pile.drawPile.indexOf(added));
				h.check(Math.abs(gap * 2 - pile.deckSize()) <= 1 && pile.drawPile.remove(added)
						&& old.equals(pile.drawPile), "均分牌组且其余牌顺序不变 " + size + "/" + at);
			}
		}
	}

	private void stored(H h) {
		Hero hero = Dungeon.hero;
		CardDeck deck = hero.cardDeck = new CardDeck();
		CardDrawer.cancelCooldown(hero);
		HeldCardTracker.clear(hero);
		deck.stored.add(CardFactory.rigid());
		Buff.affect(hero, CardEffects.CardStorage.class, 20);
		deck.freeDraws = 2;
		h.check(!deck.canDraw() && !CardDrawer.autoDraw(hero) && !CardDrawer.drawCard(hero)
				&& deck.freeDraws == 2 && deck.stored.size() == 1, "空抽不消耗存储卡和次数");
		deck.freeDraws = 0;
		h.check(!CardDrawer.autoDraw(hero) && hero.buff(CardDrawer.DrawCooldown.class) == null,
				"没有免冷却次数也不会空转冷却");

		deck.addToTop(CardFactory.blank());
		Buff.affect(hero, CardDrawer.DrawCooldown.class, 10);
		hero.upgradeTalent(Talent.SCROLL_CONDITIONING);
		Talent.onCardScrollRead(new ReadScrollEvent(hero, new ScrollOfMagicMapping()));
		h.check(deck.freeDraws == 1 && hero.buff(CardDrawer.DrawCooldown.class) != null,
				"卷轴调理保留当前冷却，普通卷轴提供一次免冷却抽牌");
		deck.freeDraws = 0;
		Talent.onCardScrollRead(new ReadScrollEvent(hero, new ScrollOfUpgrade()));
		h.check(deck.freeDraws == 2, "升级卷轴提供双倍次数");
		h.check(!CardDrawer.autoDraw(hero) && deck.held == null && deck.freeDraws == 2,
				"冷却中不自动扣除免冷却次数");
		h.check(CardDrawer.drawCard(hero) && deck.held.type == CardType.BLANK && deck.freeDraws == 1
				&& hero.buff(CardDrawer.DrawCooldown.class) == null, "可以手动提前抽牌并清除冷却");
		deck.playDone(deck.held);
		h.check(CardDrawer.autoDraw(hero) && deck.freeDraws == 0 && hero.buff(CardDrawer.DrawCooldown.class) == null,
				"冷却结束后正常自动抽牌");
	}

	@Override public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		h.world("加点与牌序", () -> rations(h));
		h.world("旧档保留原有相邻口粮", () -> {
			CardDeck deck = Dungeon.hero.cardDeck;
			deck.addToTop(deck.drawPile.remove(10));
			deck.held = CardFactory.rigid();
			HeldCardTracker.sync(Dungeon.hero);
		});
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.cardDeck.peekTop(2).stream().allMatch(c -> c.type == CardType.SMALL_RATION)
				&& Dungeon.hero.cardDeck.deckSize() == 22), "读档不重排或补发旧口粮");
		h.world("临时管理和抽牌", () -> stored(h));
	}
}
