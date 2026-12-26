package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CardAutoDraw;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.InvisibilityState;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.JumbleChangeBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicPoint;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Preparation;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.LittleKnight;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerPassive;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.MetalPart;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardTargeter;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.items.recipes.ArtificerRecipes;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TrapHack;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap;
import java.util.ArrayList;
import rpdtest.H;
import rpdtest.Scenario;

public class JumblePassives implements Scenario {
	@Override
	public String describe() {
		return "杂散双转职的骇客、工匠、收藏家、空转大师、刺客、小骑士、奇械师与骰子法师被动";
	}

	private static void pair(HeroSubClass first, HeroSubClass second) {
		Hero hero = Dungeon.hero;
		hero.subClass = HeroSubClasses.JUMBLE;
		hero.jumbleFirst = first;
		hero.jumbleSecond = second;
		hero.talents.get(2).clear();
		Talent.initSubclassTalents(hero);
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.JUMBLE, "RPDTEST");
		int pos = h.heroPos(), cell = pos + 1;
		h.world("骇客与工匠", () -> {
			pair(HeroSubClasses.HACKER, HeroSubClasses.CRAFTSMAN);
			Level.set(cell, Terrain.TRAP);
			Dungeon.level.setTrap(new WornDartTrap().reveal(), cell);
			TrapHack.hack(Dungeon.level.traps.get(cell));
		});
		Rat rat = h.spawn(new Rat(), cell + 1);
		h.world("固定敌人", () -> rat.HT = rat.HP = 100);
		h.affect(rat, Paralysis.class, 150);
		h.saveAndReload();
		h.rest(2);
		h.check(h.get(() -> !Dungeon.level.traps.get(cell).active && Dungeon.level.findMob(cell + 1).HP < 100),
				"骇客已控制的陷阱在读档后自动索敌");
		DM100 machine = h.spawn(new DM100(), pos - 2);
		h.world("击杀机械", () -> machine.die(Dungeon.hero));
		h.check(h.get(() -> Dungeon.level.heaps.get(pos - 2) != null && Dungeon.level.heaps.get(pos - 2).items.stream()
				.anyMatch(item -> item instanceof MetalPart && item.quantity() == 2)), "工匠击杀机械获得两个零件");
		h.check(h.get(() -> Dungeon.hero.buff(EngineerPassive.class) == null), "不额外获得工程师主职业被动");
		h.world("收藏家与空转大师", () -> {
			Hero hero = Dungeon.hero;
			hero.cardDeck = null;
			Buff.detach(hero, CardAutoDraw.class);
			pair(HeroSubClasses.ILLUSIONIST, HeroSubClasses.SPIN_MASTER);
			h.check(hero.cardDeck != null && hero.buff(CardAutoDraw.class) != null, "空转大师已取得牌组和转化计时");
			CardDeck deck = CardDeck.getOrCreate(hero);
			CardDrawer drawer = hero.belongings.getItem(CardDrawer.class);
			if (drawer == null) {
				drawer = new CardDrawer();
				h.require(drawer.collect(), "杂散取得抽卡器");
			}
			boolean previous = Talent.suppressGain;
			try {
				Talent.suppressGain = true;
				hero.talents.get(2).put(Talent.GRAND_FINALE, 3);
				hero.talents.get(3).put(Talent.FANCY_SHUFFLE, 4);
				Talent.onTalentUpgraded(hero, Talent.GRAND_FINALE);
				Talent.onTalentUpgraded(hero, Talent.FANCY_SHUFFLE);
				h.check(deck.count(CardType.GRAND_FINALE) == 2 && deck.count(CardType.SWAP) == 1,
						"杂散重抽直达三级收场、四级切牌各得应有的牌");
				deck.delete(deck.peekTop(1).get(0));
				Talent.onTalentUpgraded(hero, Talent.GRAND_FINALE);
				Talent.onTalentUpgraded(hero, Talent.FANCY_SHUFFLE);
				h.check(deck.count(CardType.GRAND_FINALE) == 2 && deck.count(CardType.SWAP) == 0,
						"重复重抽不刷牌，删掉的交换卡不再补发");
			} finally {
				Talent.suppressGain = previous;
				hero.talents.get(3).remove(Talent.FANCY_SHUFFLE);
			}
			deck.held = new Card(CardType.BLANK);
			h.check(CardTargeter.isValidTarget(hero, deck.held, hero.pos), "收藏家可用手中的空白卡指定自己");
			drawer.detachAll(hero.belongings.backpack);
			h.check(!CardTargeter.isValidTarget(hero, deck.held, hero.pos) && !CardDrawer.limitsMelee(hero),
					"放下抽卡器暂停收录和空转转化");
			deck.held = null;
			deck.drawPile.set(0, new Card(CardType.BLANK));
			rpdtest.Reflect.set(deck, "spinReady", Statistics.duration + Actor.now() + 49f);
			rpdtest.Reflect.set(hero.buff(JumbleChangeBuff.class), "turnsRemaining", 300f);
		});
		int draws = h.get(() -> Dungeon.hero.cardDeck.drawCountThisCycle);
		h.rest(2);
		h.check(h.get(() -> Dungeon.hero.cardDeck.drawCountThisCycle == draws
				&& Dungeon.hero.cardDeck.spinCooldown() == 47), "放下抽卡器后继续转化倒计时，不再擅自移牌");
		h.world("刺客与小骑士", () -> {
			Hero hero = Dungeon.hero;
			pair(HeroSubClasses.ASSASSIN, HeroSubClasses.LITTLE_KNIGHT);
			InvisibilityState.attach(hero);
			h.check(hero.buff(Preparation.class) != null, "共享隐身状态触发刺客准备");
			InvisibilityState.detach(hero);
			hero.talents.get(2).put(Talent.SHIELD_POKE, 2);
			h.check(LittleKnight.ambushBonus(hero) == 6, "小骑士二级天赋的伏击增益");
		});
		h.world("奇械师与骰子法师", () -> {
			Hero hero = Dungeon.hero;
			Buff.detach(hero, MagicPoint.class);
			pair(HeroSubClasses.ARTIFICER, HeroSubClasses.DICE_MAGE);
			ArrayList<Item> input = new ArrayList<>();
			input.add(new ThrowingKnife().quantity(2).identify());
			h.check(new ArtificerRecipes.MissileCombine().testIngredients(input), "奇械师能使用投掷物炼金配方");
			h.check(hero.buff(MagicPoint.class) != null, "骰子法师被动有魔力资源且保留杂散天赋");
		});
	}
}
