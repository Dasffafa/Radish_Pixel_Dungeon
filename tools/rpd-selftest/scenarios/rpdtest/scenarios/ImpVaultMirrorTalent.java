package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CardConversionBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.events.ReadScrollEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import rpdtest.H;
import rpdtest.Scenario;

public class ImpVaultMirrorTalent implements Scenario {
	public String describe() { return "镜像抽卡期间点的永久天赋与库内临时操作分开保存"; }

	private static boolean reward(CardDeck deck, int power) {
		return deck.count(CardType.IDENTIFY) == 1 && deck.drawPile.get(deck.drawPile.size() - 1).type == CardType.IDENTIFY
				&& deck.drawPile.get(deck.drawPile.size() - 1).power == power && deck.deletesLeft == 1;
	}

	public void run(H h) {
		ImpVaultMirrorCards.prepare(h, 12);
		h.world("封存时读卷轴", () -> {
			Hero hero = Dungeon.hero;
			hero.lvl = 15;
			hero.upgradeTalent(Talent.SCROLL_CONDITIONING);
			hero.upgradeTalent(Talent.ADVANCED_FOOD);
			CardConversionBuff.gain(hero, 1);
			Talent.onCardScrollRead(new ReadScrollEvent(hero, new ScrollOfUpgrade()));
			h.check(hero.cardDeck.freeDraws == 2, "封存时不积攒额外抽牌");
		});
		h.useAndWait(h.give(new Food()), Food.AC_EAT);
		h.check(h.get(() -> ImpVaultCards.originalHand(Dungeon.hero.cardDeck)
				&& Dungeon.hero.buff(CardConversionBuff.class) != null), "封存期间正常进食，不消耗转卡次数");
		h.world("领取前先点两级口粮和两级僵化", () -> {
			Hero hero = Dungeon.hero;
			hero.upgradeTalent(Talent.FOOD_CARD);
			hero.upgradeTalent(Talent.FOOD_CARD);
			hero.upgradeTalent(Talent.RIGID_CARD);
			hero.upgradeTalent(Talent.RIGID_CARD);
		});
		ImpVaultMirror.claim(h);
		h.check(h.get(() -> Dungeon.hero.buff(CardEffects.CardStorage.class) != null), "取得镜像时主线存储卡尚未到期");
		h.rest(13);
		h.check(h.get(() -> Dungeon.hero.buff(CardEffects.CardStorage.class) == null), "主线临时管理在使用镜像期间到期");
		h.world("点鉴定卡和精简", () -> {
			Hero hero = Dungeon.hero;
			Talent.onCardScrollRead(new ReadScrollEvent(hero, new ScrollOfUpgrade()));
			CardDeck deck = hero.cardDeck;
			h.check(deck.totalSize() == 23 && deck.count(CardType.BLANK) == 20 && deck.count(CardType.SMALL_RATION) == 2
					&& deck.count(CardType.RIGID) == 1 && deck.held != null && deck.held.type == CardType.RIGID
					&& deck.held.power == 2, "逐级补发口粮，强化卡只发一张并按顺序置顶");
			h.check(deck.freeDraws == 2, "镜像开放后能产生独立的临时抽牌次数");
			h.require(hero.talentPointsAvailable(1) >= 2 && hero.talentPointsAvailable(3) > 0, "两层均有可分配点数");
			hero.upgradeTalent(Talent.IDENTIFY_CARD);
			hero.upgradeTalent(Talent.STREAMLINE);
			h.check(reward(hero.cardDeck, 1), "宝库当前牌组得到一张鉴定卡和一次删牌");
		});
		h.saveAndReload();
		h.world("再升级鉴定卡并在库内删牌", () -> {
			Hero hero = Dungeon.hero;
			hero.upgradeTalent(Talent.IDENTIFY_CARD);
			h.check(reward(hero.cardDeck, 2), "库内升级且不重复发牌");
			hero.cardDeck.drawPile.remove(0);
			hero.cardDeck.deletesLeft--;
		});
		h.saveAndReload();
		ImpVault.takeStatue(h);
		ImpVault.leave(h);
		h.saveAndReload();
		h.world("检查返程天赋收益", () -> {
			Hero hero = Dungeon.hero;
			h.check(hero.pointsInTalent(Talent.IDENTIFY_CARD) == 2 && hero.pointsInTalent(Talent.STREAMLINE) == 1, "返程保留天赋点");
			h.check(hero.cardDeck.stored.isEmpty() && hero.cardDeck.drawPile.get(0).type == CardType.SPIN
					&& hero.cardDeck.count(CardType.SPIN) == 1, "已到期的存储卡回到主线牌堆底，不会卡在存储槽");
			h.check(reward(hero.cardDeck, 2) && hero.cardDeck.count(CardType.BLANK) == 1 && hero.cardDeck.freeDraws == 2
					&& hero.cardDeck.count(CardType.SMALL_RATION) == 2 && hero.cardDeck.count(CardType.RIGID) == 1,
					"永久加点奖励各结算一次，临时删牌不影响原卡和主线次数");
		});
	}
}
