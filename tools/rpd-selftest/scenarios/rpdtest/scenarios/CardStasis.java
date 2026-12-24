package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeldCardTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardFactory;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.watabou.noosa.Game;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class CardStasis implements Scenario {
	public String describe() { return "沙漏静止中抽卡冷却到期，醒来能从快捷栏打出实际手牌"; }

	private boolean active(Hero hero) {
		HeldCardTracker tracker = hero.buff(HeldCardTracker.class);
		return tracker != null && ActionIndicator.action == tracker && ActionIndicator.count() == 1;
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		TimekeepersHourglass glass = h.give(new TimekeepersHourglass());
		h.useAndWait(glass, EquipableItem.AC_EQUIP);
		Hero hero = Dungeon.hero;
		Card card = CardFactory.defense();
		h.world("准备三回合后抽到防御卡", () -> {
			h.require(CardDrawer.drawCard(hero), "先开抽卡器，启用自动抽牌");
			hero.cardDeck.playDone(hero.cardDeck.held);
			HeldCardTracker.clear(hero);
			CardDrawer.cancelCooldown(hero);
			hero.cardDeck.addToTop(card);
			Buff.affect(hero, CardDrawer.DrawCooldown.class, 3);
		});
		int size = hero.cardDeck.drawPile.size();
		h.use(glass, TimekeepersHourglass.AC_ACTIVATE);
		h.chooseOption(0);
		h.waitReady();
		h.frames(6);
		h.screenshot("stasis-wake");
		h.world("恢复行动", () -> {
			h.check(hero.buff(TimekeepersHourglass.timeStasis.class) == null && hero.paralysed == 0, "已脱离静止");
			h.check(hero.cardDeck.held == card && hero.cardDeck.drawPile.size() == size - 1, "只抽了一次防御卡");
			h.check(active(hero), "唯一出牌按钮绑定当前英雄");
			hero.cardDeck.addToTop(CardFactory.smallRation());
			CardDrawer.DrawCooldown cd = hero.buff(CardDrawer.DrawCooldown.class);
			h.check(cd != null && cd.cooldown() >= 9 && cd.cooldown() <= 10, "醒来抽卡正常开始冷却");
		});
		h.input("点击恢复后的出牌按钮", () ->
				Reflect.call(Reflect.get(Game.scene(), "action"), "onClick", new Class<?>[0]));
		h.waitReady();
		h.check(h.get(() -> hero.buff(Barrier.class) != null && hero.cardDeck.held != null
				&& hero.cardDeck.held.type == CardType.SMALL_RATION
				&& hero.cardDeck.drawPile.get(0) == card), "实际打出防御卡并回到底部");
		Card held = hero.cardDeck.held;
		h.use(glass, TimekeepersHourglass.AC_ACTIVATE);
		h.chooseOption(0);
		h.waitReady();
		h.check(h.get(() -> hero.cardDeck.held == held && active(hero)), "已有手牌不重抽、不多出空按钮");
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.cardDeck.held.type == CardType.SMALL_RATION && active(Dungeon.hero)),
				"读档后仍为同一张小口粮卡");
	}
}
