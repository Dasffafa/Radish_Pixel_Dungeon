package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Chibayari;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Refined;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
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
	public String describe() { return "华丽收场的分级加成与空转大师的轮换伤害"; }

	public static class Target extends Rat {
		int last;
		@Override public int defenseSkill(Char attacker) { return 0; }
		@Override public int defenseProc(Char attacker, int damage) {
			last = damage;
			return damage;
		}
	}

	private void show(H h, Languages lang) {
		h.world("核对三级卡面", () -> {
			Messages.setup(lang);
			for (Talent talent : new Talent[]{Talent.SPIN_CARD, Talent.GRAND_FINALE, Talent.PREPARED}) {
				String desc = talent.desc();
				String grant = lang == Languages.ENGLISH ? "Gain " : "获得";
				int count = desc.split(grant, -1).length - 1;
				h.check(count == (talent == Talent.SPIN_CARD ? 2 : 1), "区分获得新卡和强化已有牌 " + talent.name() + " " + lang);
			}
			String text = Dungeon.hero.cardDeck.held.desc();
			h.check(HeroSubClasses.SPIN_MASTER.desc().contains(lang == Languages.ENGLISH ? "half" : "一半"),
					"转职说明按牌数计算轮换伤害 " + lang);
			h.check(text.contains("+12") && text.contains("1/3") && text.contains("_3_")
					&& !text.contains(Messages.NO_TEXT_FOUND), "显示当前加成和空转数量 " + lang);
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

	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		Hero hero = Dungeon.hero;
		Target target = new Target();
		target.HP = target.HT = 500;
		target.state = target.PASSIVE;
		h.spawn(target, Arena.c(13, 10));
		Greatsword sword = new Greatsword();
		CardDeck deck = new CardDeck();
		h.world("精制巨剑与空白卡数量", () -> {
			Messages.setup(Languages.CHINESE);
			hero.lvl = 18;
			hero.subClass = HeroSubClasses.SPIN_MASTER;
			hero.talents.get(2).put(Talent.GRAND_FINALE, 0);
			hero.cardDeck = deck;
			sword.level(2);
			sword.identify();
			sword.enchant(new Refined());
			hero.belongings.weapon = sword;
			h.require(sword.info().contains("11~63"), "主手精制巨剑 +2 伤害 11-63");
		});
		for (int tier = 1; tier <= 3; tier++) {
			int rank = tier;
			h.world("正常升级华丽收场 " + rank, () -> {
				hero.upgradeTalent(Talent.GRAND_FINALE);
				h.require(deck.totalSize() == 1 && deck.blankCount() == 0, "升级不增加卡牌数量");
				if (deck.held == null) deck.held = deck.drawPile.remove(0);
				h.require(deck.held.type == CardType.GRAND_FINALE && deck.held.power == rank, "手中有对应等级的牌");
				if (rank < 3) h.check(deck.held.desc().contains(rank == 1 ? "_2_" : "_3_")
						&& !deck.held.desc().contains("1/3"), "一二级空转数量正确且无武器加成");
				target.last = 0;
			});
			if (rank == 3) {
				show(h, Languages.ENGLISH);
				show(h, Languages.CHINESE);
				h.world("区分主手、副手和临时武器", () -> {
					hero.belongings.secondWep = sword;
					hero.belongings.weapon = null;
					h.check(deck.held.desc().contains("+0"), "副手不提供伤害");
					hero.belongings.secondWep = null;
					Chibayari spear = new Chibayari();
					spear.level(2);
					spear.augment = Weapon.Augment.DAMAGE;
					hero.belongings.weapon = spear;
					spear.levelKnown = false;
					h.check(deck.held.desc().contains("+4"), "未鉴定传承武器只读 2-20");
					spear.identify();
					h.check(deck.held.desc().contains("+9"), "传承武器面板计入伤害增幅 12-42");
					hero.belongings.weapon = sword;
					sword.levelKnown = false;
					h.check(deck.held.desc().contains("+6"), "未鉴定主手不泄露等级或附魔");
					sword.identify();
					Buff.affect(hero, LostInventory.class);
					h.check(deck.held.desc().contains("+0"), "遗失的主手不提供加成");
					Buff.detach(hero, LostInventory.class);
					hero.belongings.thrownWeapon = new ThrowingKnife();
					h.check(deck.held.desc().contains("+12"), "投掷物不会覆盖主手加成");
				});
			}
			h.input("打出华丽收场", () -> CardEffects.play(hero, deck.held, target.pos));
			h.waitReady();
			int bonus = rank == 3 ? 12 : 0;
			h.check(target.last >= 5 + bonus && target.last <= 10 + bonus, "等级 " + rank + " 的武器加成应为 " + bonus + "，实际总伤害 " + target.last);
		}
		h.world("空手", () -> {
			hero.belongings.thrownWeapon = null;
			hero.belongings.weapon = null;
			if (deck.held == null) deck.held = deck.drawPile.remove(0);
			target.last = 0;
		});
		h.input("空手出牌", () -> CardEffects.play(hero, deck.held, target.pos));
		h.waitReady();
		h.check(target.last >= 5 && target.last <= 10, "空手无额外伤害");
		h.world("轮换伤害与当前等级无关", () -> {
			hero.cardDeck = new CardDeck();
			CardDeck cycle = hero.cardDeck;
			for (int i = 0; i < 5; i++) cycle.drawPile.add(new Card(CardType.BLANK));
			cycle.held = new Card(CardType.SPIN);
			cycle.stored.add(new Card(CardType.DEFENSE));
			int before = target.HP;
			h.require(Dungeon.level.heroFOV[target.pos], "轮换目标在视野内");
			cycle.noteCycle(4);
			h.check(target.HP == before, "未轮换完整牌堆时不触发");
			cycle.noteCycle(1);
			h.check(cycle.cycles == 1 && before - target.HP == 3,
					"18级、牌堆5张、手牌1张、存储1张，按总共7张牌折半造成3点伤害");
			hero.cardDeck = new CardDeck();
			hero.cardDeck.drawPile.add(new Card(CardType.BLANK));
			before = target.HP;
			hero.cardDeck.noteCycle(1);
			h.check(before - target.HP == 1, "单张牌组轮换时仍造成1点伤害");
		});
		h.world("空转卡与有备无患的强化和发牌", () -> {
			for (Talent talent : new Talent[]{Talent.SPIN_CARD, Talent.PREPARED}) {
				hero.cardDeck = new CardDeck();
				hero.talents.get(2).put(talent, 0);
				CardType type = talent == Talent.SPIN_CARD ? CardType.SPIN : CardType.PREPARED;
				for (int i = 1; i <= 3; i++) {
					hero.upgradeTalent(talent);
					int count = type == CardType.SPIN && i == 3 ? 2 : 1;
					h.check(hero.cardDeck.count(type) == count, "发牌张数 " + type + " +" + i);
					for (Card card : hero.cardDeck.allCards()) {
						h.check(card.power == i, "新旧卡均已强化 " + type + " +" + i);
					}
				}
			}
		});
	}
}
