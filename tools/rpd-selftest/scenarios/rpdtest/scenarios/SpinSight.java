package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardFactory;
import rpdtest.H;
import rpdtest.Scenario;

public class SpinSight implements Scenario {
	public String describe() { return "移动后自动收场按落脚处视野攻击，存储槽取牌不打开瞄准"; }

	private GrandFinale.Target target(H h, int x) {
		GrandFinale.Target mob = new GrandFinale.Target();
		mob.HT = mob.HP = 500;
		mob.state = mob.PASSIVE;
		return h.spawn(mob, Arena.c(x, 10));
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		GrandFinale.Target west = target(h, 6);
		GrandFinale.Target east = target(h, 15);
		h.world("向右走一步恰好自动抽到收场", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.SPIN_MASTER;
			Talent.initSubclassTalents(hero);
			hero.talents.get(2).put(Talent.GRAND_FINALE, 1);
			hero.talents.get(3).put(Talent.FANCY_SHUFFLE, 3);
			Dungeon.level.viewDistance = hero.viewDistance = 4;
			Dungeon.observe();
			h.require(Dungeon.level.heroFOV[west.pos] && !Dungeon.level.heroFOV[east.pos], "出发时只看见西侧");
			hero.cardDeck = new CardDeck();
			CardDeck.getOrCreate(hero).addToTop(CardFactory.grandFinale());
			CardDrawer.cancelCooldown(hero);
			Buff.affect(hero, CardDrawer.DrawCooldown.class, 1f);
		});
		h.tap(Arena.c(11, 10));
		h.waitReady();
		h.world("落脚后只看见东侧", () -> {
			Hero hero = Dungeon.hero;
			h.require(hero.pos == Arena.c(11, 10) && !Dungeon.level.heroFOV[west.pos] && Dungeon.level.heroFOV[east.pos],
					"英雄移动到两侧视野发生变化的格子");
			h.check(west.hits == 0 && east.hits == 1, "只攻击新进入视野的敌人，西/东 " + west.hits + "/" + east.hits);
			CardDeck deck = hero.cardDeck;
			Card stored = CardFactory.grandFinale();
			deck.stored.add(stored);
			int before = east.hits;
			CardEffects.playStored(hero, stored);
			h.check(deck.held == null && deck.stored.isEmpty() && deck.drawPile.contains(stored)
					&& !stored.fromStorage && east.hits == before + 1, "从存储槽拿到手上立即结算一次");
			Buff.prolong(hero, Blindness.class, 2f);
			deck.held = CardFactory.grandFinale();
			before = east.hits;
			h.check(CardEffects.autoFinale(hero) && east.hits == before, "刚失明时不会攻击原先的远处敌人");
		});
	}
}
