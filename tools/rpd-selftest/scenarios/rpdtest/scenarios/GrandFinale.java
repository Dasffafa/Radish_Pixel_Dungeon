package rpdtest.scenarios;

import java.util.List;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardTargeter;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardFactory;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoSubclass;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;
import rpdtest.H;
import rpdtest.Scenario;

public class GrandFinale implements Scenario {
	public String describe() { return "空转转化、整批伤害、华丽收场的攻击、天赋发牌与中英文面板"; }

	public static class Target extends Rat {
		int hits;
		@Override public int defenseSkill(Char attacker) { return 0; }
		@Override public int drRoll() { return 0; }
		@Override public int defenseProc(Char attacker, int damage) {
			hits++;
			return damage;
		}
	}

	private void show(H h, Languages lang) {
		h.world("核对三级卡面", () -> {
			Messages.setup(lang);
			String text = new Card(CardType.GRAND_FINALE).desc();
			h.check(HeroSubClasses.SPIN_MASTER.desc().contains("100") && !HeroSubClasses.SPIN_MASTER.desc().contains("50"),
					"仅保留主动转化 " + lang);
			h.check(text.contains(lang == Languages.CHINESE ? "1～5" : "1-5") && !text.contains("1/3") && !text.contains(Messages.NO_TEXT_FOUND),
					"手动打出时的说明 " + lang);
			for (Talent talent : new Talent[]{Talent.SPIN_CARD, Talent.GRAND_FINALE, Talent.PREPARED, Talent.FANCY_SHUFFLE}) {
				h.check(!talent.desc().contains(Messages.NO_TEXT_FOUND) && !talent.title().contains(Messages.NO_TEXT_FOUND),
						"天赋说明 " + talent.name() + " " + lang);
			}
			WndTitledMessage wnd = new WndTitledMessage(new ItemSprite(CardType.GRAND_FINALE.image),
					CardType.GRAND_FINALE.title(), text);
			GameScene.show(wnd);
			h.check(wnd.camera.height <= PixelScene.uiCamera.height && wnd.camera.width <= PixelScene.uiCamera.width,
					"卡面适合窗口 " + lang);
		});
		h.frames(8);
		h.screenshot("finale-" + lang);
		h.closeWindows();
		h.world("核对空转大师说明", () -> {
			WndInfoSubclass wnd = new WndInfoSubclass(HeroClasses.CARDTRICKSTER, HeroSubClasses.SPIN_MASTER);
			GameScene.show(wnd);
			h.check(wnd.camera.height <= PixelScene.uiCamera.height && wnd.camera.width <= PixelScene.uiCamera.width,
					"转职说明和天赋均在屏幕内 " + lang);
		});
		h.frames(8);
		h.screenshot("spin-" + lang);
		h.closeWindows();
	}

	private void spin(H h, CardDeck deck) {
		h.input("打出空转卡", () -> CardEffects.play(Dungeon.hero, deck.held, null));
		h.waitReady();
		h.frames(5);
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		Hero hero = Dungeon.hero;
		CardDeck deck = new CardDeck();
		Target a = new Target(), b = new Target();
		a.HP = a.HT = b.HP = b.HT = 5000;
		a.state = a.PASSIVE;
		b.state = b.PASSIVE;
		h.spawn(a, Arena.c(13, 10));
		h.spawn(b, Arena.c(7, 10));
		h.world("空白卡对自己转化", () -> {
			hero.lvl = 18;
			hero.STR = 20;
			hero.subClass = HeroSubClasses.SPIN_MASTER;
			hero.belongings.weapon = new Greatsword();
			hero.belongings.weapon.identify();
			hero.cardDeck = deck;
			for (Talent t : new Talent[]{Talent.SPIN_CARD,Talent.GRAND_FINALE,Talent.PREPARED}) hero.talents.get(2).put(t,0);
			hero.talents.get(3).put(Talent.FANCY_SHUFFLE,0);
			for (int i=0; i<5; i++) deck.addToTop(CardFactory.blank());
			deck.stored.add(CardFactory.identify());
			deck.held = CardFactory.blank();
			h.require(CardTargeter.isValidTarget(hero, deck.held, hero.pos), "手持空白卡可选自己");
			Card card = deck.held;
			float time = Statistics.duration + Actor.now();
			CardEffects.play(hero, card, hero.pos);
			h.check(card == deck.held && card.type == CardType.SPIN && deck.totalSize()==7 && deck.spinCooldown() == 100
					&& hero.ready && time == Statistics.duration + Actor.now(), "原位转化不耗时间，不增加牌");
			h.check(card.desc().contains("_2"), "无天赋空转二张 " + card.desc());
			deck.noteCycle(5);
			h.check(a.HP == a.HT && b.HP == b.HT, "普通轮换不触发伤害");
			Buff.affect(hero, CardDrawer.DrawCooldown.class, 10f);
			GameScene.show(new WndCardDrawer(hero));
		});
		h.frames(7);
		h.screenshot("convert");
		h.closeWindows();
		show(h, Languages.ENGLISH);
		show(h, Languages.CHINESE);
		Card self = deck.held;
		List<Card> original = deck.peekTop(5);
		spin(h,deck);
		h.world("一次翻出两张空白卡", () -> {
			h.check(a.HT - a.HP == 7 && b.HT - b.HP == 7, "每名敌人只受一轮等同总牌数的伤害 "
					+ (a.HT - a.HP) + " " + (b.HT - b.HP));
			h.check(deck.drawPile.get(0)==self && deck.drawPile.get(1)==original.get(1)
					&& deck.drawPile.get(2)==original.get(0), "保留牌序，空转卡可再次抽到");
			Card blank = deck.held = deck.drawPile.remove(3);
			CardEffects.play(hero, blank, hero.pos);
			h.check(blank.type == CardType.BLANK && deck.spinCooldown() == 99, "冷却期间不能再次转化 " + deck.spinCooldown());
			deck.playDone(blank);
			for (int rank=1; rank<=3; rank++) {
				hero.upgradeTalent(Talent.SPIN_CARD);
				h.check(deck.count(CardType.SPIN)==1 && self.desc().contains("_"+(2+rank)), "仅提升空转数量 " + rank);
				hero.upgradeTalent(Talent.GRAND_FINALE);
				h.check(deck.count(CardType.GRAND_FINALE)==(rank==3 ? 2 : 1), "一三级发牌 " + rank);
			}
			deck.drawPile.clear();
			deck.stored.clear();
			deck.held = self;
			deck.addToTop(CardFactory.grandFinale());
			deck.addToTop(CardFactory.identify());
			deck.addToTop(CardFactory.grandFinale());
			a.hits = b.hits = 0;
		});
		int hp = a.HP;
		spin(h,deck);
		h.world("短牌堆、两张华丽收场", () -> {
			h.check(a.hits == 2 && b.hits == 2 && a.HP < hp, "对视野内每个敌人各攻击两次 " + a.hits + " " + b.hits);
			h.check(a.buff(Blindness.class) != null && b.buff(Paralysis.class) != null, "收场附加失明与麻痹");
			h.check(deck.totalSize()==4 && deck.count(CardType.GRAND_FINALE)==2 && deck.count(CardType.IDENTIFY)==1,
					"空转不打出鉴定卡，每张卡只经过一次");
			for (int i=1; i<=3; i++) hero.upgradeTalent(Talent.PREPARED);
			h.check(deck.totalSize()==4 && deck.count(CardType.SWAP)==0, "空转奥秘不发牌");
			for (int i=1; i<=4; i++) hero.upgradeTalent(Talent.FANCY_SHUFFLE);
			h.check(deck.count(CardType.SWAP)==1, "花式切牌满级发一张交换卡");
			CardDeck mirror = deck.mirrorDeck(hero);
			h.check(mirror.count(CardType.SWAP)==1 && mirror.count(CardType.GRAND_FINALE)==2
					&& mirror.count(CardType.SPIN)==0 && mirror.spinCooldown()==0, "镜像重建天赋，不复制转化");
		});
	}
}
