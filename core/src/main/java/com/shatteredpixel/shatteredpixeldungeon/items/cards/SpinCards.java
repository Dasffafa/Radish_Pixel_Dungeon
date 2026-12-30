package com.shatteredpixel.shatteredpixeldungeon.items.cards;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CardAutoDraw;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeldCardTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCardSelect;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;

public final class SpinCards {

	private SpinCards() {}

	static int amount(Hero hero) {
		return 2 + (hero == null ? 0 : hero.pointsInTalent(Talent.SPIN_CARD));
	}

	static boolean canConvert(Hero hero, Card card) {
		return hero == Dungeon.hero && CardDeck.canPlay(hero, card) && hero.isAlive()
				&& card.type == CardType.BLANK && hero.hasSubClass(HeroSubClasses.SPIN_MASTER);
	}

	static void selfTarget(Hero hero, Card card) {
		if (!canConvert(hero, card)) {
			CardEffects.collectorTransform(hero, card);
		} else if (CardDeck.canCollect(hero, card)) {
			// 杂散可以同时持有两种转职。
			GameScene.show(new WndOptions(card.name(), Messages.get(SpinCards.class, "choose"),
					Messages.get(CardDrawer.class, "ac_transform"), Messages.get(SpinCards.class, "convert")) {
				@Override
				protected void onSelect(int index) {
					if (index == 0) CardEffects.collectorTransform(hero, card);
					if (index == 1) convert(hero, card);
				}
			});
		} else {
			convert(hero, card);
		}
	}

	public static boolean convert(Hero hero, Card card) {
		if (!canConvert(hero, card) || !hero.ready) return false;
		if (hero.cardDeck.spinCooldown() > 0) {
			GLog.w(Messages.get(SpinCards.class, "cooling", hero.cardDeck.spinCooldown()));
			return false;
		}
		card.type = CardType.SPIN;
		card.power = 1;
		hero.cardDeck.startSpinCooldown();
		Buff.affect(hero, CardAutoDraw.class);
		HeldCardTracker.sync(hero);
		ActionIndicator.cancelTargeting();
		ActionIndicator.refresh();
		Item.updateQuickslot();
		GLog.i(Messages.get(SpinCards.class, "converted"));
		return true;
	}

	private static boolean enemy(Char ch) {
		return ch.alignment == Char.Alignment.ENEMY && ch.isActive() && ch.isAlive()
				&& Dungeon.level.heroFOV[ch.pos];
	}

	private static ArrayList<Char> enemies() {
		ArrayList<Char> list = new ArrayList<>();
		for (Char ch : Actor.chars()) if (enemy(ch)) list.add(ch);
		return list;
	}

	static void spin(Hero hero) {
		CardDeck deck = hero.cardDeck;
		int rank = hero.pointsInTalent(Talent.PREPARED);
		int spin = amount(hero);
		ArrayList<Card> spun = deck.spin(spin);
		GLog.i(Messages.get(CardEffects.class, "spin_done", spun.size()));
		if (rank >= 1) {
			// 空转数由天赋决定。牌堆不足时只影响实际弃牌，不降低补盾上限。
			Buff.affect(hero, Barrier.class).setShieldAndShow(5 * spin);
		}
		if (rank >= 2 && deck.lastPlayedSpin) CardDrawer.reduceCooldown(hero, 5);

		ArrayList<Char> targets = enemies();
		int blanks = 0;
		for (Card card : spun) if (card.type == CardType.BLANK) blanks++;
		// 空白卡按整批计一次，华丽收场则逐张触发。先定下名单，避免误伤新分裂出的怪物。
		if (blanks > 0 && !targets.isEmpty()) {
			int damage = deck.totalSize();
			if (rank >= 3) damage /= 2;
			for (Char ch : targets) {
				if (!hero.isAlive()) return;
				if (enemy(ch)) ch.damage(new DamageInfo(damage, DamageType.PHYSICAL_NO_ARMOR, hero, null, deck));
			}
			GLog.i(Messages.get(CardEffects.class, "cycle_damage", damage));
			Invisibility.dispel();
			if (hero.isAlive()) CardEffects.fancySpin(hero, blanks);
		}
		for (Card card : spun) {
			if (!hero.isAlive()) break;
			if (card.type == CardType.GRAND_FINALE) {
				finale(hero, targets);
				reposition(hero, card);
			}
		}
	}

	static void finale(Hero hero) {
		finale(hero, enemies());
	}

	private static void finale(Hero hero, ArrayList<Char> targets) {
		boolean attacked = false;
		for (Char ch : targets) {
			if (!hero.isAlive()) break;
			if (!enemy(ch)) continue;
			hero.attack(ch, 1f, 0f, 1f, Char.AttackRange.FIXED);
			attacked = true;
			if (hero.pointsInTalent(Talent.GRAND_FINALE) >= 2 && enemy(ch)) {
				Buff.prolong(ch, Blindness.class, 2f);
				Buff.prolong(ch, Paralysis.class, 2f);
			}
		}
		if (attacked) Invisibility.dispel();
	}

	static void reposition(Hero hero, Card card) {
		if (card.type != CardType.GRAND_FINALE || hero.pointsInTalent(Talent.FANCY_SHUFFLE) < 2) return;
		ArrayList<Card> pile = hero.cardDeck.drawPile;
		int index = pile.indexOf(card);
		if (index < 0) return;
		ArrayList<Integer> blanks = new ArrayList<>();
		for (int i = 0; i < pile.size(); i++) if (pile.get(i).type == CardType.BLANK) blanks.add(i);
		if (!blanks.isEmpty()) Collections.swap(pile, index, Random.element(blanks));
	}

	static void swap(Hero hero, Card card, Runnable onSuccess) {
		CardDeck deck = hero.cardDeck;
		ArrayList<Card> top = deck.peekTop(deck.drawPile.size());
		if (top.size() < 2) {
			// 只剩一张或没有可换的卡，仍允许过牌，免得堵住唯一的手牌槽。
			onSuccess.run();
			return;
		}
		GameScene.show(new WndCardSelect(card.name(), Messages.get(SpinCards.class, "swap"),
				top, 2, 2, selected -> {
			if (!hero.isAlive() || hero != Dungeon.hero || !hero.ready || hero.cardDeck != deck
					|| !CardDeck.canPlay(hero, card) || selected.size() != 2) return;
			int a = deck.drawPile.indexOf(selected.get(0));
			int b = deck.drawPile.indexOf(selected.get(1));
			if (a < 0 || b < 0 || a == b) return;
			Collections.swap(deck.drawPile, a, b);
			onSuccess.run();
		}));
	}
}
