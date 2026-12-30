package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardFactory;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.SpinCards;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class SpinChain implements Scenario {
	public String describe() { return "空转奥秘盾量与连打、手牌自动收场、改版前存档与宝库镜像"; }

	private void play(H h, CardType type) {
		h.world("指定手牌", () -> Dungeon.hero.cardDeck.held = new Card(type));
		h.input("出牌 " + type, () -> CardEffects.play(Dungeon.hero, Dungeon.hero.cardDeck.held, null));
		h.waitReady();
		h.frames(6);
	}

	private void legacy(H h, Hero hero, int rank) {
		hero.talents.get(3).put(Talent.FANCY_SHUFFLE, rank);
		CardDeck d = new CardDeck();
		d.drawPile.add(CardFactory.grandFinale());
		d.stored.add(CardFactory.spin());
		Bundle old = new Bundle();
		d.storeInBundle(old);
		old.remove("spin_cooldown");
		Bundle prepared = new Bundle();
		CardFactory.blank().storeInBundle(prepared);
		prepared.put("type","PREPARED");
		Card oldCard = new Card();
		oldCard.restoreFromBundle(prepared);
		old.put("held",oldCard);
		CardDeck imported = new CardDeck();
		imported.restoreFromBundle(old);
		imported.migrateSpin(hero);
		CardType expected = rank == 4 ? CardType.SWAP : CardType.BLANK;
		h.check(imported.held.type == expected && imported.totalSize() == 4
				&& imported.count(CardType.GRAND_FINALE) == 2 && imported.stored.get(0).type == CardType.SPIN,
				"旧有备无患在原位处理、不动存储、补发一次收场 " + rank);
		imported.delete(imported.drawPile.get(1));
		Bundle fresh = new Bundle();
		imported.storeInBundle(fresh);
		imported.restoreFromBundle(fresh);
		imported.migrateSpin(hero);
		h.check(imported.count(CardType.GRAND_FINALE)==1 && imported.totalSize()==3, "再次读档不补回主动删除的牌");
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		GrandFinale.Target rat = new GrandFinale.Target();
		rat.HT = rat.HP = 5000;
		rat.state = rat.PASSIVE;
		h.spawn(rat, Arena.c(14,10));
		h.world("只空转一张，保留抽牌冷却", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.SPIN_MASTER;
			Talent.initSubclassTalents(hero);
			hero.talents.get(2).put(Talent.SPIN_CARD,3);
			hero.talents.get(2).put(Talent.PREPARED,3);
			hero.talents.get(2).put(Talent.GRAND_FINALE,3);
			CardDeck deck = hero.cardDeck = new CardDeck();
			deck.addToTop(CardFactory.blank());
			deck.stored.add(CardFactory.rigid());
			deck.stored.add(CardFactory.hormone());
			deck.held = CardFactory.blank();
			h.require(SpinCards.convert(hero, deck.held), "第一次转化");
			CardDrawer.cancelCooldown(hero);
			CardDrawer.DrawCooldown cd = Buff.affect(hero, CardDrawer.DrawCooldown.class, 10f);
			h.check(cd.iconTextDisplay().equals("10"), "冷却为十时没有额外多报一回合");
		});
		float t = h.get(() -> Statistics.duration + Actor.now());
		h.input("空转奥秘三级", () -> CardEffects.play(Dungeon.hero, Dungeon.hero.cardDeck.held, null));
		h.waitReady();
		h.frames(6);
		h.world("短牌堆按空转数补盾，伤害按实际卡组", () -> {
			Hero hero = Dungeon.hero;
			h.check(Statistics.duration + Actor.now() == t && hero.cardDeck.spinCooldown()==100, "免费出牌不推进时间");
			h.check(hero.buff(Barrier.class).shielding()==25 && rat.HT-rat.HP==2,
					"空转五补到二十五盾，四张牌组伤害减半，现为 " + hero.buff(Barrier.class).shielding() + "/" + (rat.HT-rat.HP));
			h.check(hero.buff(CardDrawer.DrawCooldown.class).cooldown()==10, "第一张不减抽卡冷却");
		});
		h.saveAndReload();
		h.world("连打跨存档", () -> {
			Hero hero = Dungeon.hero;
			h.require(hero.cardDeck.spinCooldown()==100 && hero.pointsInTalent(Talent.PREPARED)==3, "读档保留冷却和天赋");
			h.check(Reflect.<Boolean>get(hero.cardDeck,"lastPlayedSpin"), "记住上次出牌");
			hero.cardDeck.stored.clear();
		});
		play(h,CardType.SPIN);
		h.check(h.get(() -> Dungeon.hero.buff(CardDrawer.DrawCooldown.class).cooldown()==5), "连打减五回合");
		h.check(h.get(() -> Dungeon.hero.buff(Barrier.class).shielding()==25), "读档连打不叠盾");
		play(h,CardType.DEFENSE);
		float left = h.get(() -> Dungeon.hero.buff(CardDrawer.DrawCooldown.class).cooldown());
		play(h,CardType.SPIN);
		h.check(h.get(() -> Dungeon.hero.buff(CardDrawer.DrawCooldown.class).cooldown()==left), "其他卡打断连击");
		h.world("花式切牌和自动收场", () -> {
			Hero hero = Dungeon.hero;
			GrandFinale.Target mob = (GrandFinale.Target) Actor.findChar(Arena.c(14,10));
			hero.talents.get(3).put(Talent.FANCY_SHUFFLE, 3);
			CardDeck deck = hero.cardDeck = new CardDeck();
			Card blank = CardFactory.blank();
			Card finale = CardFactory.grandFinale();
			deck.addToTop(blank);
			deck.addToTop(finale);
			int hits = mob.hits;
			CardDrawer.cancelCooldown(hero);
			h.check(CardDrawer.autoDraw(hero) && deck.held==null && mob.hits==hits+1
					&& mob.buff(Blindness.class)!=null && mob.buff(Paralysis.class)!=null,
					"抽到收场立即按弃置触发一次");
			h.check(deck.drawPile.get(0)==blank && deck.drawPile.get(1)==finale
					&& deck.totalSize()==2, "归底后和唯一的空白卡交换");
			h.check(!CardEffects.autoFinale(hero) && !CardDrawer.autoDraw(hero) && mob.hits==hits+1,
					"沿用抽牌冷却，不递归或重复触发");
			legacy(h,hero,0);
			legacy(h,hero,4);
		});
		h.world("临时管理中取一张空白卡", () -> {
			Hero hero = Dungeon.hero;
			hero.cardDeck = new CardDeck();
			hero.cardDeck.stored.add(CardFactory.blank());
			Buff.affect(hero, CardEffects.CardStorage.class, 2f);
		});
		h.input("取出", () -> CardEffects.playStored(Dungeon.hero, Dungeon.hero.cardDeck.stored.get(0)));
		h.tryTap(h.heroPos());
		h.require(h.get(() -> Dungeon.hero.cardDeck.held.type == CardType.SPIN
				&& Dungeon.hero.cardDeck.held.fromStorage), "临时取出的手牌重新转化");
		h.saveAndReload();
		h.world("读档仍有临时管理", () -> {
			CardDeck deck = Dungeon.hero.cardDeck;
			h.check(deck.held.fromStorage && Dungeon.hero.buff(CardEffects.CardStorage.class) != null,
					"保留原位转化手牌的来源");
			// 独立覆盖到期边界，即使前面的读档断言失败也能检出。
			deck.held.fromStorage = true;
		});
		h.rest(3);
		h.world("存储结束后不能再放回已经消失的存储槽", () -> {
			CardDeck deck = Dungeon.hero.cardDeck;
			h.check(Dungeon.hero.buff(CardEffects.CardStorage.class) == null && deck.held.type == CardType.SPIN
					&& !deck.held.fromStorage, "存储到期保留转化后的手牌，取消保留资格");
			deck.held.fromStorage = true;
			deck.putHeldBack(deck.held);
			h.check(!deck.drawPile.get(0).fromStorage, "归底后不再带有存储标记");
		});

		h.world("空转二与其他来源的护盾", () -> {
			Hero hero = Dungeon.hero;
			hero.talents.get(2).put(Talent.SPIN_CARD, 0);
			Buff.detach(hero, Barrier.class);
			hero.cardDeck = new CardDeck();
			hero.cardDeck.addToTop(CardFactory.rigid());
			hero.cardDeck.addToTop(CardFactory.hormone());
		});
		play(h, CardType.SPIN);
		h.check(h.get(() -> Dungeon.hero.buff(Barrier.class).shielding()==10), "空转二补到十盾");
		h.world("护盾被消耗", () -> Dungeon.hero.buff(Barrier.class).absorbDamage(4));
		play(h, CardType.SPIN);
		h.check(h.get(() -> Dungeon.hero.buff(Barrier.class).shielding()==10), "空转只补足差额");
		h.world("其他来源叠盾", () -> Dungeon.hero.buff(Barrier.class).incShield(20));
		play(h, CardType.SPIN);
		h.check(h.get(() -> Dungeon.hero.buff(Barrier.class).shielding()==30), "不扣除已有的更高护盾");
	}
}
