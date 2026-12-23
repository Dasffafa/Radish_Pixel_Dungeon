package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeldCardTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.TalentRequirement;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUseItem;

import rpdtest.H;
import rpdtest.Scenario;

public class CollectorDrawer implements Scenario {
	public String describe() { return "收藏家丢下、读档、拾回抽卡器时的近战数值、手牌和自动抽牌"; }

	private void panel(H h, Item item, String name) {
		h.world("查看装备", () -> GameScene.show(new WndUseItem(null, item)));
		h.frames(6);
		h.screenshot(name);
		h.closeWindows();
	}

	private void damage(H h, boolean limited) {
		Hero hero = Dungeon.hero;
		Greatsword sword = (Greatsword) hero.belongings.weapon;
		RingOfForce ring = (RingOfForce) hero.belongings.ring;
		h.check(CardDrawer.limitsMelee(hero) == limited && sword.info().contains("0~0") == limited,
				"武器面板服从抽卡器持有状态 " + limited);
		h.check(ring.statsInfo().contains(Messages.get(RingOfForce.class, "collector")) == limited
				&& RingOfForce.armedDamageBonus(hero) == (limited ? 0 : 13), "武力之戒面板和实际持械加成一致");
		int armed = 0, unarmed = 0;
		for (int i = 0; i < 32; i++) {
			if (hero.damageRoll() > 8) armed++;
		}
		hero.belongings.setWeapon(null);
		for (int i = 0; i < 32; i++) {
			if (hero.damageRoll() > 8) unarmed++;
		}
		hero.belongings.setWeapon(sword);
		h.check(armed == (limited ? 0 : 32) && unarmed == armed, "持械、空手实伤超出基础范围次数 " + armed + "/" + unarmed);
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		h.world("准备装备与空白卡", () -> {
			Hero hero = Dungeon.hero;
			hero.STR = 16;
			hero.subClass = HeroSubClasses.ILLUSIONIST;
			Talent.initSubclassTalents(hero);
			Greatsword sword = new Greatsword();
			sword.level(12);
			sword.identify();
			hero.belongings.setWeapon(sword);
			RingOfForce ring = new RingOfForce();
			ring.level(12);
			ring.identify();
			hero.belongings.ring = ring;
			ring.activate(hero);
			CardDeck deck = CardDeck.getOrCreate(hero);
			deck.freeDraws = 2;
			h.require(CardDrawer.drawCard(hero), "主线持有抽卡器时可抽牌");
			damage(h, true);
		});
		panel(h, Dungeon.hero.belongings.weapon, "limited-sword");
		panel(h, Dungeon.hero.belongings.ring, "limited-ring");
		CardDrawer drawer = h.get(() -> Dungeon.hero.belongings.getItem(CardDrawer.class));
		h.useAndWait(drawer, Item.AC_DROP);
		h.world("丢下时禁止使用旧手牌", () -> {
			Hero hero = Dungeon.hero;
			Card held = hero.cardDeck.held;
			h.check(held != null && !CardDeck.canPlay(hero, held) && !(ActionIndicator.action instanceof HeldCardTracker),
					"隐藏手牌按钮，保留手牌");
			CardEffects.play(hero, held, hero.pos);
			h.check(hero.cardDeck.held == held && !CardDrawer.compress(hero), "旧手牌回调及压缩不可用");
			damage(h, false);
		});
		h.saveAndReload();
		h.world("首次点相关天赋不会重复发放", () -> {
			Hero hero = Dungeon.hero;
			hero.talents.get(2).put(Talent.CARD_ENCHANT, 1);
			TalentRequirement.sync(hero);
			h.check(hero.belongings.getItem(CardDrawer.class) == null && Dungeon.level.heaps.get(hero.pos).peek() instanceof CardDrawer,
					"原件在地上，读档和天赋都不补发");
			h.check(hero.cardDeck.held != null && !(ActionIndicator.action instanceof HeldCardTracker), "读档后仍保留并隐藏手牌");
			damage(h, false);
		});
		panel(h, Dungeon.hero.belongings.weapon, "normal-sword");
		panel(h, Dungeon.hero.belongings.ring, "normal-ring");
		h.tap(h.heroPos());
		h.waitReady();
		h.world("重拾后不重复抽牌", () -> {
			Hero hero = Dungeon.hero;
			h.require(CardDeck.canPlay(hero, hero.cardDeck.held) && ActionIndicator.action instanceof HeldCardTracker
					&& hero.cardDeck.freeDraws == 1 && hero.cardDeck.totalSize() == 20, "旧手牌恢复、免费次数不变");
			damage(h, true);
			hero.cardDeck.playDone(hero.cardDeck.held);
			HeldCardTracker.sync(hero);
		});
		h.useAndWait(h.get(() -> Dungeon.hero.belongings.getItem(CardDrawer.class)), Item.AC_DROP);
		h.rest(12);
		h.world("没有抽卡器就不抽牌", () -> {
			Hero hero = Dungeon.hero;
			CardDeck deck = hero.cardDeck;
			h.check(deck.held == null && !CardDrawer.drawCard(hero) && !CardDrawer.autoDraw(hero)
					&& deck.freeDraws == 1 && deck.drawCountThisCycle == 1, "手动、自动均不抽牌，不消耗次数");
			Card stored = new Card(CardType.BLANK);
			deck.stored.add(stored);
			CardEffects.playStored(hero, stored);
			h.check(deck.held == null && deck.stored.remove(stored), "存储槽不能绕过抽卡器");
		});
		h.tap(h.heroPos());
		h.waitReady();
		h.check(h.get(() -> Dungeon.hero.cardDeck.freeDraws == 0 && Dungeon.hero.cardDeck.held != null
				&& Dungeon.hero.cardDeck.drawCountThisCycle == 2), "拾回后自动抽一张");
	}
}
