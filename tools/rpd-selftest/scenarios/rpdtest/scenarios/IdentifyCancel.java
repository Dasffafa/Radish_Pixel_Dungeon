package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeldCardTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.utils.Point;
import java.util.ArrayList;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class IdentifyCancel implements Scenario {
	public String describe() { return "强化鉴定卡点窗外、返回、再出牌和明确保留或销毁"; }

	private static WndOptions open(H h) {
		h.frames(5);
		h.input("从手牌按钮出牌", () -> Reflect.call(Reflect.get(Game.scene(), "action"), "onClick", new Class<?>[0]));
		h.frames(5);
		WndOptions options = h.findWindow(WndOptions.class);
		h.require(options != null, "弹出强化鉴定卡去留");
		return options;
	}

	private static void choose(H h, WndOptions options, int index) {
		Point pos = h.get(() -> {
			List<Gizmo> members = Reflect.get(options, "members");
			RedButton button = members.stream().filter(RedButton.class::isInstance)
					.map(RedButton.class::cast).skip(index).findFirst().orElseThrow();
			return button.camera().cameraToScreen(button.left()+button.width()/2,button.top()+button.height()/2);
		});
		Feedback_ChallengeTouch.tap(h,pos);
		h.waitReady();
		h.frames(5);
	}

	@Override
	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		Hero hero = Dungeon.hero;
		Card card = new Card(CardType.IDENTIFY,2);
		Ring ring = new RingOfFuror();
		CardDeck deck = hero.cardDeck;
		h.world("手中强化鉴定卡，背包只有一件未鉴定物品", () -> {
			for (Item item : hero.belongings) {
				if (item instanceof Potion || item instanceof Ring || item instanceof Scroll) item.identify();
			}
			h.require(ring.collect() && !ring.isIdentified(),"有可鉴定戒指");
			deck.held = card;
			HeldCardTracker.sync(hero);
			Buff.affect(hero, CardDrawer.DrawCooldown.class, 9);
		});
		ArrayList<Card> pile = new ArrayList<>(deck.drawPile);
		int cycle = deck.drawCountThisCycle;
		float start = h.get(() -> Statistics.duration + Actor.now());
		float cooldown = h.get(() -> hero.buff(CardDrawer.DrawCooldown.class).cooldown());
		for (int n=0; n<2; n++) {
			WndOptions window = open(h);
			if (n==0) {
				h.screenshot("prompt");
				Feedback_ChallengeTouch.tap(h,new Point(8,8));
			} else {
				h.input("返回", window::onBackPressed);
			}
			h.frames(9);
			h.check(h.findWindow(WndOptions.class)==null, "弹窗关闭");
			h.check(h.get(() -> deck.held==card && deck.drawPile.equals(pile) && deck.drawCountThisCycle==cycle),
					"原卡在手，牌堆和轮换进度不变");
			h.check(h.get(() -> !ring.isIdentified() && hero.ready && ActionIndicator.action instanceof HeldCardTracker),
					"未鉴定，能继续行动并再次出牌");
			h.check(h.get(() -> Math.abs(Statistics.duration+Actor.now()-start)<0.001f
					&& hero.buff(CardDrawer.DrawCooldown.class).cooldown()==cooldown), "零耗时且冷却未变");
			h.require(deck.held==card, "取消后可继续操作同一张牌");
		}
		h.screenshot("cancelled");
		WndOptions keep = open(h);
		choose(h,keep,1);
		h.input("旧弹窗回调重复到达", () -> Reflect.call(keep,"onSelect",new Class[]{int.class},0));
		h.frames(4);
		h.check(ring.isIdentified() && deck.held==null && deck.drawPile.get(0)==card
				&& deck.drawPile.size()==pile.size()+1, "明确保留时鉴定并回到底部");
		h.check(h.get(() -> Math.abs(Statistics.duration+Actor.now()-start-1)<0.001f), "保留出牌只花一回合");
		Card second = new Card(CardType.IDENTIFY,2);
		h.world("再手持一张强化鉴定卡", () -> {
			deck.held=second;
			HeldCardTracker.sync(hero);
		});
		choose(h,open(h),0);
		h.check(deck.held==null && !deck.drawPile.contains(second) && deck.drawPile.size()==pile.size()+1,
				"明确销毁不回牌堆");
		h.check(h.get(() -> Math.abs(Statistics.duration+Actor.now()-start-2)<0.001f), "销毁出牌只花一回合");
	}
}
