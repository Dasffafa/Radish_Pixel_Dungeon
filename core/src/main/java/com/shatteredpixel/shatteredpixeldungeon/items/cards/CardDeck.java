package com.shatteredpixel.shatteredpixeldungeon.items.cards;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.Map;

/**
 * 单一牌堆模型：牌堆顶 = drawPile 末尾，牌堆底 = drawPile 开头。
 *
 * 打出的卡置于牌堆底。天赋和变换通常将新卡置顶，第二张小口粮错开放入。
 * 不再使用弃牌堆（discardPile 仅保留用于兼容旧存档，读入后并入牌堆）。
 */
public class CardDeck implements Bundlable {

	public final ArrayList<Card> drawPile = new ArrayList<>();
	/** 旧存档兼容字段，新逻辑不再写入。 */
	public final ArrayList<Card> discardPile = new ArrayList<>();
	public Card held;
	/** 「紧急避险」临时替换下来的原卡。 */
	public Card stashedCard;

	public int deletesLeft;
	public int freeDraws;
	/** 数据清洗次数（恶魔之力 T4）。 */
	public int cleansesLeft;
	// 转化冷却和上次出牌随牌组保存，主线与宝库镜像各自计时。
	private float spinReady;

	public int spinCooldown() {
		return (int) Math.ceil(spinLeft());
	}

	private float spinLeft() {
		return spinReady < 0 ? -spinReady : Math.max(0, spinReady - (Statistics.duration + Actor.now()));
	}

	void startSpinCooldown() {
		spinReady = Statistics.duration + Actor.now() + 100;
	}

	// 入库时改存剩余时间，出库时再换回绝对回合。读档和零耗时操作都不会多扣一回合。
	public void pauseSpin() {
		spinReady = -spinLeft();
	}

	public void resumeSpin() {
		if (spinReady < 0) spinReady = Statistics.duration + Actor.now() - spinReady;
	}

	boolean lastPlayedSpin;
	private boolean legacySpin;
	// 主动删过的专属卡不会因重抽天赋或读档重新出现。
	private int finalesGranted;
	private boolean swapGranted;

	/** 保留轮换计数，用于旧档判断是否已开始抽牌。 */
	public int drawCountThisCycle;
	public int cycleSize;
	public int cycles;

	/** 临时存储槽（护甲技能「临时管理」）。 */
	public final ArrayList<Card> stored = new ArrayList<>();

	public static CardDeck starterDeck() {
		CardDeck deck = new CardDeck();
		for (int i = 0; i < 20; i++) {
			deck.drawPile.add(CardFactory.blank());
		}
		deck.cycleSize = deck.drawPile.size();
		return deck;
	}

	public CardDeck mirrorDeck(Hero hero) {
		CardDeck deck = starterDeck();
		// 存档没有加点时间。按天赋面板顺序逐级发牌，兼顾强化已有卡和满级额外发牌。
		for (Map<Talent, Integer> tier : hero.talents) {
			for (Map.Entry<Talent, Integer> choice : tier.entrySet()) {
				for (int rank = 1; rank <= choice.getValue(); rank++) {
					deck.applyTalent(choice.getKey(), rank);
				}
			}
		}
		// 只继承剩余次数，不能靠换镜像补回已用的删卡或清洗。
		deck.deletesLeft = deletesLeft;
		deck.cleansesLeft = cleansesLeft;
		deck.cycleSize = deck.deckSize();
		return deck;
	}

	public int totalSize() {
		return drawPile.size() + discardPile.size() + stored.size() + (held == null ? 0 : 1);
	}

	/** 牌堆（不含手牌与存储槽）的大小。 */
	public int deckSize() {
		return drawPile.size() + discardPile.size();
	}

	public int count(CardType type) {
		int count = 0;
		for (Card c : allCards()) {
			if (c.type == type) count++;
		}
		return count;
	}

	public ArrayList<Card> allCards() {
		ArrayList<Card> all = new ArrayList<>();
		all.addAll(drawPile);
		all.addAll(discardPile);
		all.addAll(stored);
		if (held != null) all.add(held);
		return all;
	}

	public boolean applyTalent(Talent talent, int points) {
		if (talent == Talent.FOOD_CARD) {
			addSmallRation(points);
		} else if (talent == Talent.IDENTIFY_CARD) {
			if (points == 1) {
				addToDiscard(CardFactory.identify());
			} else {
				enhanceCard(CardType.IDENTIFY, CardFactory.identify());
			}
		} else if (talent == Talent.RIGID_CARD) {
			if (points == 1) {
				addToDiscard(CardFactory.rigid());
			} else {
				enhanceCard(CardType.RIGID, CardFactory.rigid());
			}
		} else if (talent == Talent.HORMONE_CARD) {
			if (points == 1) {
				addToDiscard(CardFactory.hormone());
			} else {
				enhanceCard(CardType.HORMONE, CardFactory.hormone());
			}
		} else if (talent == Talent.BLANK_FILL) {
			addToDiscard(CardFactory.blank());
		} else if (talent == Talent.STREAMLINE) {
			deletesLeft++;
		} else if (talent == Talent.GRAND_FINALE) {
			int total = points >= 3 ? 2 : points >= 1 ? 1 : 0;
			while (finalesGranted < total) {
				addToTop(CardFactory.grandFinale());
				finalesGranted++;
			}
		} else if (talent == Talent.FANCY_SHUFFLE && points == 4) {
			if (!swapGranted) addToTop(CardFactory.swap());
			swapGranted = true;
		} else if (talent == Talent.GAZE_CARD) {
			if (points == 1) {
				addToTop(CardFactory.gaze());
			}
		} else if (talent == Talent.MINIMALISM) {
			deletesLeft++;
		} else if (talent == Talent.DATA_CLEANSE) {
			cleansesLeft++;
		} else {
			return false;
		}
		return true;
	}

	private void addSmallRation(int points) {
		Card ration = CardFactory.smallRation();
		// 两张小口粮共用百回合冷却。只在获得第二张时错开半圈，保留其余牌序。
		if (points == 2) {
			int size = drawPile.size();
			if (held != null && held.type == CardType.SMALL_RATION) {
				drawPile.add(size / 2, ration);
				return;
			}
			for (int i = 0; i < size; i++) {
				if (drawPile.get(i).type == CardType.SMALL_RATION) {
					int slot = i + (size + 1) / 2;
					drawPile.add(slot > size ? slot - size : slot, ration);
					return;
				}
			}
		}
		addToTop(ration);
	}

	private void enhanceCard(CardType type, Card fallback) {
		fallback.power = 2;
		for (Card c : allCards()) {
			if (c.type == type) {
				c.power = 2;
				return;
			}
		}
		addToDiscard(fallback);
	}

	public boolean canDraw() {
		return held == null && deckSize() > 0;
	}

	public Card draw() {
		if (!canDraw()) return null;

		if (drawPile.isEmpty()) {
			if (!reshuffle()) return null;
		}

		Card c = drawPile.remove(drawPile.size() - 1);
		held = c;
		noteCycle(1);
		return c;
	}

	/** 旧存档的弃牌堆并入牌堆。 */
	public boolean reshuffle() {
		if (discardPile.isEmpty()) return false;
		drawPile.addAll(discardPile);
		discardPile.clear();
		com.watabou.utils.Random.shuffle(drawPile);
		return true;
	}

	public void playDone(Card card) {
		if (card == null) return;
		held = null;
		addToBottom(card);
	}

	/** 获得/变换得到的卡置于牌堆顶。 */
	public void addToTop(Card card) {
		if (card != null) drawPile.add(card);
	}

	/** 置于牌堆底。 */
	public void addToBottom(Card card) {
		if (card == null) return;
		card.fromStorage = false;
		drawPile.add(0, card);
	}

	/** 兼容旧调用：新逻辑中一律视为置于牌堆顶。 */
	public void addToDiscard(Card card) {
		addToTop(card);
	}

	public void putHeldBack(Card card) {
		if (held == card) held = null;
		addToBottom(card);
	}

	// 先取出整批卡，避免短牌堆重复空转同一张或把换位后的牌又算一次。
	ArrayList<Card> spin(int amount) {
		ArrayList<Card> cards = peekTop(amount);
		drawPile.subList(drawPile.size() - cards.size(), drawPile.size()).clear();
		for (Card card : cards) addToBottom(card);
		noteCycle(cards.size());
		return cards;
	}

	/** 检视顶 n 张（从顶到底）。 */
	public ArrayList<Card> peekTop(int n) {
		ArrayList<Card> top = new ArrayList<>();
		for (int i = drawPile.size() - 1; i >= Math.max(0, drawPile.size() - n); i--) {
			top.add(drawPile.get(i));
		}
		return top;
	}

	public void noteCycle(int amount) {
		if (amount <= 0) return;
		drawCountThisCycle += amount;
		int size = Math.max(1, deckSize());
		while (drawCountThisCycle >= size) {
			drawCountThisCycle -= size;
			cycles++;
		}
	}

	public boolean delete(Card card) {
		if (card == null) return false;
		if (card == held) {
			held = null;
			return true;
		}
		return drawPile.remove(card) || discardPile.remove(card) || stored.remove(card);
	}

	public int blankCount() {
		return count(CardType.BLANK);
	}

	private static final String DRAW_PILE = "draw_pile";
	private static final String DISCARD_PILE = "discard_pile";
	private static final String HELD = "held";
	private static final String STASHED = "stashed";
	private static final String DELETES = "deletes";
	private static final String CLEANSES = "cleanses";
	private static final String FREE_DRAWS = "free_draws";
	private static final String DRAW_COUNT = "draw_count";
	private static final String CYCLE_SIZE = "cycle_size";
	private static final String CYCLES = "cycles";
	private static final String SPIN_COOLDOWN = "spin_cooldown";
	private static final String LAST_SPIN = "last_spin";
	private static final String FINALES_GRANTED = "finales_granted";
	private static final String SWAP_GRANTED = "swap_granted";
	private static final String STORED = "stored";

	@Override
	public void storeInBundle(Bundle bundle) {
		bundle.put(DRAW_PILE, new ArrayList<Bundlable>(drawPile));
		bundle.put(DISCARD_PILE, new ArrayList<Bundlable>(discardPile));
		bundle.put(STORED, new ArrayList<Bundlable>(stored));
		bundle.put(HELD, held);
		bundle.put(STASHED, stashedCard);
		bundle.put(DELETES, deletesLeft);
		bundle.put(CLEANSES, cleansesLeft);
		bundle.put(FREE_DRAWS, freeDraws);
		bundle.put(DRAW_COUNT, drawCountThisCycle);
		bundle.put(CYCLE_SIZE, cycleSize);
		bundle.put(CYCLES, cycles);
		if (!legacySpin) bundle.put(SPIN_COOLDOWN, spinReady);
		bundle.put(LAST_SPIN, lastPlayedSpin);
		bundle.put(FINALES_GRANTED, finalesGranted);
		bundle.put(SWAP_GRANTED, swapGranted);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		drawPile.clear();
		discardPile.clear();
		stored.clear();
		for (Bundlable b : bundle.getCollection(DRAW_PILE)) {
			if (b instanceof Card) drawPile.add((Card) b);
		}
		for (Bundlable b : bundle.getCollection(DISCARD_PILE)) {
			if (b instanceof Card) discardPile.add((Card) b);
		}
		for (Bundlable b : bundle.getCollection(STORED)) {
			if (b instanceof Card) stored.add((Card) b);
		}
		// 旧存档兼容：弃牌堆已经移除，读入后并入牌堆底。
		// 留在 discardPile 里的卡只有牌堆抽空时才会洗回来，而现在打出的卡回牌堆底，牌堆基本不会空
		if (!discardPile.isEmpty()) {
			drawPile.addAll(0, discardPile);
			discardPile.clear();
		}
		held = (Card) bundle.get(HELD);
		stashedCard = (Card) bundle.get(STASHED);
		deletesLeft = bundle.getInt(DELETES);
		cleansesLeft = bundle.getInt(CLEANSES);
		freeDraws = bundle.getInt(FREE_DRAWS);
		drawCountThisCycle = bundle.getInt(DRAW_COUNT);
		cycleSize = bundle.getInt(CYCLE_SIZE);
		cycles = bundle.getInt(CYCLES);
		legacySpin = !bundle.contains(SPIN_COOLDOWN);
		spinReady = bundle.getFloat(SPIN_COOLDOWN);
		lastPlayedSpin = bundle.getBoolean(LAST_SPIN);
		finalesGranted = bundle.getInt(FINALES_GRANTED);
		swapGranted = bundle.getBoolean(SWAP_GRANTED);
	}

	public void migrateSpin(Hero hero) {
		if (!legacySpin) return;
		legacySpin = false;
		// 旧版有备无患改作交换卡；未解锁换位时留在原位退为空白卡。
		boolean swap = hero.pointsInTalent(Talent.FANCY_SHUFFLE) >= 4;
		ArrayList<Card> all = allCards();
		if (stashedCard != null) all.add(stashedCard);
		for (Card card : all) {
			if (card.type == CardType.SWAP) {
				if (swap && !swapGranted) swapGranted = true;
				else card.type = CardType.BLANK;
			}
		}
		// 原戏卡者在一级发过一张（可能已删除），旧版杂散没有这份奖励。
		int rank = hero.pointsInTalent(Talent.GRAND_FINALE);
		finalesGranted = count(CardType.GRAND_FINALE);
		if (stashedCard != null && stashedCard.type == CardType.GRAND_FINALE) finalesGranted++;
		if (rank > 0 && hero.heroClass == HeroClasses.CARDTRICKSTER) finalesGranted = Math.max(1, finalesGranted);
		applyTalent(Talent.GRAND_FINALE, rank);
		if (swap) applyTalent(Talent.FANCY_SHUFFLE, 4);
	}

	public static boolean sealedInVault(Hero hero) {
		return EscapeCrystal.sealsCards(hero);
	}

	public static boolean available(Hero hero) {
		return hero != null && hero.belongings.getItem(CardDrawer.class) != null && !sealedInVault(hero);
	}

	public static boolean canPlay(Hero hero, Card card) {
		return card != null && available(hero) && hero.cardDeck != null && hero.cardDeck.held == card;
	}

	static boolean canCollect(Hero hero, Card card) {
		return hero == Dungeon.hero && canPlay(hero, card) && hero.isAlive()
				&& card.type == CardType.BLANK && hero.hasSubClass(HeroSubClasses.ILLUSIONIST);
	}

	public static CardDeck getOrCreate(Hero hero) {
		if (hero.cardDeck == null) {
			hero.cardDeck = starterDeck();
			// 杂散可能先放下变身得到的抽卡器，之后才第一次初始化牌组。
			if (hero.belongings.getItem(CardDrawer.class) == null && !sealedInVault(hero)
					&& !hero.talentRequirementItems.contains(CardDrawer.class.getName())) {
				new CardDrawer().collect(hero.belongings.backpack);
			}
		}
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(hero,
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CardAutoDraw.class);
		return hero.cardDeck;
	}

	public String summary() {
		return Messages.get(CardDeck.class, "summary", drawPile.size(), discardPile.size(), held == null ? 0 : 1);
	}
}
