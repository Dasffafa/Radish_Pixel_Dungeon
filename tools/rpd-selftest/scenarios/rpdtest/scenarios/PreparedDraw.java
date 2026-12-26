package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardFactory;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCardSelect;
import com.watabou.noosa.Gizmo;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.List;

public class PreparedDraw implements Scenario {
	public String describe() { return "交换卡选两张才确认，取消、返回、过期窗口、短牌堆和免费出牌"; }

	private void play(H h, String action, int size) {
		Hero hero = Dungeon.hero;
		CardDeck deck = new CardDeck();
		Card swap = CardFactory.swap();
		h.world("准备换位", () -> {
			hero.subClass = HeroSubClasses.SPIN_MASTER;
			hero.talents.get(3).put(Talent.FANCY_SHUFFLE, 4);
			hero.cardDeck = deck;
			for (int n = 0; n < size; n++) deck.addToTop(CardFactory.blank());
			deck.addToTop(swap);
			CardDrawer.cancelCooldown(hero);
			h.require(CardDrawer.drawCard(hero) && hero.buff(CardDrawer.DrawCooldown.class) != null, "带抽卡冷却");
		});
		CardDrawer.DrawCooldown original = h.get(() -> hero.buff(CardDrawer.DrawCooldown.class));
		float start = h.get(() -> Statistics.duration + Actor.now());
		List<Card> before = deck.peekTop(size);
		h.input("打出交换卡", () -> CardEffects.play(hero, swap, hero.pos));
		h.frames(6);
		if (size >= 2) {
			WndCardSelect win = h.findWindow(WndCardSelect.class);
			h.require(win != null, "显示换位窗口");
			if (action.equals("confirm")) h.screenshot("swap");
			h.input("选择两张后 " + action, () -> {
				List<RedButton> cards = Reflect.get(win, "buttons");
				RedButton confirm = Reflect.get(win, "confirm");
				Reflect.call(cards.get(0), "onClick", new Class<?>[0]);
				h.check(!confirm.active, "选择一张不能确认");
				Reflect.call(cards.get(2), "onClick", new Class<?>[0]);
				h.check(confirm.active, "选择两张才能确认");
				if (action.equals("back")) {
					win.onBackPressed();
				} else {
					if (action.equals("stale")) hero.cardDeck = new CardDeck();
					List<Gizmo> children = Reflect.get(win, "members");
					String key = action.equals("cancel") ? "cancel" : "confirm";
					for (Gizmo child : children) {
						if (child instanceof RedButton && ((RedButton)child).text().equals(Messages.get(WndCardSelect.class, key))) {
							Reflect.call(child, "onClick", new Class<?>[0]);
							return;
						}
					}
					throw new AssertionError("未找到 " + action);
				}
			});
		}
		h.waitReady();
		h.frames(5);
		h.world("核对手牌、冷却和顺序", () -> {
			float time = Statistics.duration + Actor.now() - start;
			boolean done = action.equals("confirm") || size < 2;
			h.check(Math.abs(time) < .01f && deck.totalSize() == size + 1 && deck.count(CardType.SWAP) == 1,
					action + " 牌数不变，耗时 " + time);
			CardDrawer.DrawCooldown current = hero.buff(CardDrawer.DrawCooldown.class);
			h.check(done ? current != original && (current == null || deck.held != null)
					: current == original, action + " 只消除本次抽卡冷却，自动续抽可另起冷却");
			h.note(action + " 旧冷却 " + (current == original) + " 新冷却 " + (current != null && current != original)
					+ " 当前手牌 " + (deck.held == null ? "无" : deck.held.type));
			if (!done) {
				h.check(deck.held == swap && deck.peekTop(size).equals(before), action + " 不扣手牌，不移牌");
			} else {
				if (size >= 2) java.util.Collections.swap(before, 0, 2);
				before.add(swap);
				List<Card> after = deck.peekTop(size+1);
				if (deck.held != null) after.add(0, deck.held);
				h.check(after.equals(before), action + " 按抽牌顺序只交换指定的两张");
			}
		});
	}

	@Override public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		for (String action : new String[]{"cancel","back","stale","confirm"}) play(h,action,20);
		play(h,"single",1);
		play(h,"empty",0);
	}
}
