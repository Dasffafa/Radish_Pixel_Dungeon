package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Gloves;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scimitar;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import rpdtest.H;
import rpdtest.Scenario;

public class CardFuror implements Scenario {
	public String describe() { return "伤害投牌只吃狂怒戒指，空投、免费牌、诅咒戒指、剑舞与读档各自结算一次"; }

	private void play(H h, CardType type, Integer cell, float expected) {
		Hero hero = Dungeon.hero;
		Card card = new Card(type);
		h.world("准备" + type, () -> hero.cardDeck.held = card);
		float start = h.get(() -> Statistics.duration + Actor.now());
		h.input("使用" + type, () -> CardEffects.play(hero, card, cell));
		h.waitReady();
		h.frames(5);
		h.world("只结算一次", () -> {
			float delay = Statistics.duration + Actor.now() - start;
			h.check(hero.ready && hero.cardDeck.held != card && hero.cardDeck.drawPile.contains(card)
					&& Math.abs(delay - expected) < 0.001f, type + " 耗时 " + delay + "，期望 " + expected);
		});
	}

	@Override public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		int hit = Arena.c(14, 10), empty = Arena.c(10, 14);
		Arena.dummy(h, hit);
		h.world("高速手套", () -> Dungeon.hero.belongings.weapon = new Gloves());
		play(h, CardType.ATTACK, hit, 1f);
		h.world("戴上普通狂怒戒指", () -> {
			Hero hero = Dungeon.hero;
			RingOfFuror ring = new RingOfFuror();
			hero.belongings.ring = ring;
			ring.activate(hero);
		});
		for (CardType type : new CardType[]{CardType.ATTACK, CardType.BLANK, CardType.GRAND_FINALE}) {
			play(h, type, hit, 1f / 1.2f);
			play(h, type, empty, 1f / 1.2f);
		}
		h.world("换武器并开剑舞", () -> {
			Dungeon.hero.belongings.weapon = new WornShortsword();
			Buff.affect(Dungeon.hero, Scimitar.SwordDance.class);
		});
		play(h, CardType.ATTACK, hit, 1f / 1.2f);
		play(h, CardType.RIGID, hit, 1f);
		play(h, CardType.DEFENSE, null, 1f);
		play(h, CardType.IDENTIFY, null, 1f);
		play(h, CardType.RATION, null, 3f);
		h.world("下次攻击卡免费", () -> Buff.affect(Dungeon.hero, CardEffects.NextAttackFree.class));
		play(h, CardType.ATTACK, hit, 0f);
		play(h, CardType.ATTACK, empty, 1f / 1.2f);
		h.world("第二枚狂怒戒指", () -> {
			Hero hero = Dungeon.hero;
			RingOfFuror second = new RingOfFuror();
			hero.belongings.misc = second;
			second.activate(hero);
		});
		h.saveAndReload();
		play(h, CardType.BLANK, hit, 1f / 1.4f);
		h.world("双诅咒", () -> {
			Dungeon.hero.belongings.ring.cursed = true;
			Dungeon.hero.belongings.misc.cursed = true;
		});
		play(h, CardType.ATTACK, hit, 5f);
		h.world("魔免", () -> Buff.affect(Dungeon.hero, MagicImmune.class, 4f));
		play(h, CardType.GRAND_FINALE, hit, 1f);
	}
}
