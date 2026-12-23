package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import rpdtest.H;
import rpdtest.Scenario;

public class CardAnimation implements Scenario {
	public String describe() { return "投牌与用牌各播一次对应动作，结算后恢复待机并保留原耗时"; }

	private static class Counter extends HeroSprite {
		int throwsPlayed, usesPlayed;
		@Override public void play(Animation anim) {
			if (anim != null && anim == zap) throwsPlayed++;
			if (anim != null && anim == operate) usesPlayed++;
			super.play(anim);
		}
		boolean resting() { return curAnim == idle; }
	}

	private void play(H h, Counter sprite, CardType type, Rat rat, boolean free) {
		Hero hero = Dungeon.hero;
		Card card = new Card(type);
		h.world("准备手牌", () -> {
			if (free) Buff.affect(hero, CardEffects.NextAttackFree.class);
			hero.cardDeck.held = card;
			sprite.throwsPlayed = sprite.usesPlayed = 0;
		});
		float before = h.get(() -> Statistics.duration + Actor.now());
		h.input("出牌", () -> CardEffects.play(hero, card, rat == null ? null : rat.pos));
		h.waitReady();
		h.frames(42);
		h.world("检查动作和时间", () -> {
			String tag = type + (free ? " 免费" : "");
			h.check(sprite.throwsPlayed == (rat == null ? 0 : 1) && sprite.usesPlayed == (rat == null ? 1 : 0),
					tag + " 挥手和使用动作次数 " + sprite.throwsPlayed + "/" + sprite.usesPlayed);
			h.check(sprite.resting() && hero.ready && hero.cardDeck.held != card, tag + " 牌离手并恢复待机");
			float cost = Statistics.duration + Actor.now() - before;
			h.check(cost == (free ? 0 : type.time), tag + " 耗时 " + cost);
		});
	}

	@Override public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		Rat rat = Arena.dummy(h, Arena.c(14, 10));
		Counter sprite = h.get(() -> {
			CharSprite original = Dungeon.hero.sprite;
			original.visible = false;
			Counter counter = new Counter();
			original.parent.add(counter);
			return counter;
		});
		play(h, sprite, CardType.ATTACK, rat, false);
		play(h, sprite, CardType.ATTACK, rat, true);
		play(h, sprite, CardType.BLANK, rat, false);
		play(h, sprite, CardType.GRAND_FINALE, rat, false);
		play(h, sprite, CardType.RIGID, rat, false);
		play(h, sprite, CardType.DEFENSE, null, false);
		play(h, sprite, CardType.SMALL_RATION, null, false);
	}
}
