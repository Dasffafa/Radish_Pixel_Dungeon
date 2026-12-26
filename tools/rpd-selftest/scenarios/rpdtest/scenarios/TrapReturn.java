package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeldCardTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardTargeter;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.SummoningTrap;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import rpdtest.H;
import rpdtest.Scenario;

import java.util.Collections;

public class TrapReturn implements Scenario {
	public String describe() { return "从角色回合和手动取消两条路径放回召唤陷阱卡，避免重复确认和重复消耗"; }

	private Card aim(H h, int rank) {
		Card card = new Card(CardType.TRAP);
		card.trapClass = SummoningTrap.class;
		h.world("精挑细选 " + rank, () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.JOKER;
			hero.talents.get(2).put(Talent.CAREFUL_SELECTION, rank);
			hero.cardDeck.held = card;
			hero.cardDeck.drawPile.clear();
			hero.cardDeck.addToBottom(new Card(CardType.BLANK));
			Buff.prolong(hero, CardDrawer.DrawCooldown.class, 12f);
			HeldCardTracker.sync(hero);
		});
		h.input("开始选格", () -> CardTargeter.playHeld(Dungeon.hero));
		return card;
	}

	private void confirm(H h) {
		h.frames(8);
		h.require(h.findWindow(WndOptions.class) != null && h.windowNames().size() == 1, "只有一次确认");
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		Hero hero = Dungeon.hero;
		Card first = aim(h, 2);
		// 选格被 Hero.ready 重置时，回调在 Actor 线程执行。
		h.input("回合结束清空选格", () -> hero.spendAndNext(1f));
		h.waitReady();
		confirm(h);
		h.screenshot("actor-cancel");
		float initial = h.now();
		h.chooseOption(1);
		h.frames(6);
		h.check(h.get(() -> hero.cardDeck.held == first && hero.cardDeck.drawPile.size() == 1)
				&& h.now() == initial, "取消确认，手牌和耗时不变");

		for (int rank : new int[]{2, 3, 4}) {
			Card card = aim(h, rank);
			h.input("主动取消选格", GameScene::cancelCellSelector);
			confirm(h);
			float now = h.now();
			h.chooseOption(0);
			h.waitReady();
			h.frames(5);
			h.check(h.get(() -> hero.cardDeck.drawPile.get(0) == card
					&& Collections.frequency(hero.cardDeck.allCards(), card) == 1 && hero.cardDeck.held != card),
					"召唤陷阱卡回到底部且只有一张 " + rank);
			h.check(h.now() - now == (rank == 4 ? 0 : 1), "放回耗时 " + rank);
			h.check(h.get(() -> rank == 2 ? hero.buff(CardDrawer.DrawCooldown.class) != null
					: hero.buff(CardDrawer.DrawCooldown.class) == null || hero.cardDeck.held != null), "冷却符合天赋 " + rank);
		}

		aim(h, 2);
		Card replacement = new Card(CardType.BLANK);
		h.input("取消后同帧换牌", () -> {
			GameScene.cancelCellSelector();
			hero.cardDeck.held = replacement;
			HeldCardTracker.sync(hero);
		});
		h.frames(6);
		h.check(h.windowNames().isEmpty() && h.get(() -> hero.cardDeck.held == replacement), "过期回调不碰新手牌");
	}
}
