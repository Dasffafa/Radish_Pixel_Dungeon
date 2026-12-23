package rpdtest.scenarios;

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
	public String describe() { return "有备无患在确认、取消、返回和空牌堆时均按花式切牌等级结算一次"; }

	private void play(H h, int rank, String action) {
		int size = action.equals("empty") ? 0 : 5;
		h.world("准备检视", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.SPIN_MASTER;
			hero.talents.get(3).put(Talent.FANCY_SHUFFLE, rank);
			CardDeck deck = hero.cardDeck = new CardDeck();
			for (int n = 0; n < size; n++) deck.addToTop(CardFactory.blank());
			deck.addToTop(CardFactory.prepared());
			CardDrawer.cancelCooldown(hero);
			h.require(CardDrawer.drawCard(hero) && hero.buff(CardDrawer.DrawCooldown.class) != null, "带抽卡冷却");
		});
		float start = h.get(() -> Statistics.duration + Actor.now());
		h.input("打出有备无患", () -> CardEffects.play(Dungeon.hero, Dungeon.hero.cardDeck.held, Dungeon.hero.pos));
		h.frames(7);
		if (size > 0) {
			WndCardSelect win = h.findWindow(WndCardSelect.class);
			h.require(win != null, "检视窗口");
			h.input("选一张后 " + action, () -> {
				List<RedButton> cards = Reflect.get(win, "buttons");
				Reflect.call(cards.get(0), "onClick", new Class<?>[0]);
				if (action.equals("back")) {
					win.onBackPressed();
				} else {
					List<Gizmo> children = Reflect.get(win, "members");
					for (Gizmo child : children) {
						if (child instanceof RedButton && ((RedButton)child).text().equals(Messages.get(WndCardSelect.class, action))) {
							Reflect.call(child, "onClick", new Class<?>[0]);
							return;
						}
					}
					throw new AssertionError("未找到 " + action);
				}
			});
		}
		h.waitReady();
		h.frames(8);
		h.world("核对回合、手牌与轮换", () -> {
			CardDeck deck = Dungeon.hero.cardDeck;
			float time = Statistics.duration + Actor.now() - start;
			String message = "花式切牌+" + rank + " " + action;
			h.check(Math.abs(time - 1) < .01f && deck.totalSize() == size + 1
					&& deck.count(CardType.PREPARED) == 1, message + " 正好一次，耗时 " + time);
			h.check((deck.held != null) == (rank >= 4), message + " 按天赋决定是否续抽");
			if (size > 0) {
				int draws = rank >= 4 ? 2 : 1;
				h.check(deck.drawCountThisCycle == draws + (action.equals("confirm") ? 1 : 0),
						message + " 只有确认才把选中的牌计入轮换");
			}
		});
	}

	@Override public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		for (int rank : new int[]{3, 4}) {
			for (String action : new String[]{"confirm", "cancel", "back", "empty"}) play(h, rank, action);
		}
	}
}
