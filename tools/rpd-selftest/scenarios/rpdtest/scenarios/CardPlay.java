package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import rpdtest.H;
import rpdtest.Scenario;

public class CardPlay implements Scenario {
	@Override
	public String describe() {
		return "攻击、防御与功能卡打出后正常结算";
	}

	private void play(H h, CardType type, Integer cell) {
		Card card = new Card(type);
		h.world("手持卡牌", () -> Dungeon.hero.cardDeck.held = card);
		h.input("出牌", () -> CardEffects.play(Dungeon.hero, card, cell));
		h.waitReady();
		h.check(h.get(() -> Dungeon.hero.cardDeck.held != card), type + " 正常离手");
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.CARDTRICKSTER, "RPDTEST");
		play(h, CardType.DEFENSE, null);
		h.check(h.get(() -> Dungeon.hero.buff(Barrier.class) != null), "防御获得护盾");
		play(h, CardType.HORMONE, null);
		h.check(h.get(() -> Dungeon.hero.buff(Haste.class) != null), "激素获得极速");
		Rat rat = h.spawn(new Rat(), h.heroPos() + 3);
		play(h, CardType.ATTACK, h.get(() -> rat.pos));
	}
}
