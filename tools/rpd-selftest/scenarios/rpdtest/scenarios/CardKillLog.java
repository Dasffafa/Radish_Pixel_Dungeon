package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Signal;
import rpdtest.H;
import rpdtest.Scenario;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CardKillLog implements Scenario {
	public String describe() { return "卡牌直击、追击、陷阱及空转击败可见目标时各记录一次"; }

	public static class Target extends Rat {
		@Override public int defenseSkill(Char attacker) { return 0; }
		@Override public int drRoll() { return 0; }
		@Override public void rollToDropLoot() {}
	}

	private Target target(H h, int x, int y) {
		Target mob = new Target();
		mob.state = mob.PASSIVE;
		mob.HT = mob.HP = 1;
		return h.spawn(mob, Arena.c(x, y));
	}

	private final List<String> logs = Collections.synchronizedList(new ArrayList<>());

	private void play(H h, Target mob, CardType type) {
		Hero hero = Dungeon.hero;
		Card card = new Card(type);
		if (type == CardType.TRAP) card.trapClass = WornDartTrap.class;
		h.world("准备投掷", () -> {
			hero.cardDeck.held = card;
			hero.cardDeck.addToTop(new Card(CardType.ATTACK));
			logs.clear();
		});
		h.input("出牌", () -> CardEffects.play(hero, card, mob.pos));
		h.waitReady();
		h.frames(10);
	}

	private int count(Target mob) {
		return Collections.frequency(logs, Messages.capitalize(Messages.get(Char.class, "defeat", mob.name())));
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		Hero hero = Dungeon.hero;
		Signal.Listener<String> monitor = line -> {
			logs.add(line);
			return false;
		};
		GLog.update.add(monitor);
		try {
			h.world("中文", () -> Messages.setup(Languages.CHINESE));
			Target first = target(h, 13, 10);
			first.HP = first.HT = 100;
			play(h, first, CardType.ATTACK);
			h.check(first.isAlive() && count(first) == 0, "未击杀不提示");
			h.world("残血", () -> first.HP = 1);
			play(h, first, CardType.BLANK);
			h.check(!first.isAlive() && count(first) == 1, "空白卡击杀只提示一次 " + logs);
			h.screenshot("blank");
			Target main = target(h, 13, 10);
			Target extra = target(h, 10, 7);
			h.world("背水一战", () -> hero.talents.get(3).put(Talent.CT_LAST_STAND, 4));
			play(h, main, CardType.ATTACK);
			h.check(!main.isAlive() && !extra.isAlive() && count(main) == 2, "主目标和追击各一次 " + logs);
			Target dart = target(h, 7, 10);
			h.world("陷阱师", () -> hero.subClass = HeroSubClasses.JOKER);
			play(h, dart, CardType.TRAP);
			h.check(!dart.isAlive() && count(dart) == 1, "陷阱卡的飞镖 " + logs);
			Target plain = target(h, 10, 13);
			h.world("普通陷阱", () -> {
				logs.clear();
				plain.damage(new DamageInfo(8, DamageType.PHYSICAL, null, null, new WornDartTrap()));
				h.check(!plain.isAlive() && count(plain) == 0, "非卡牌陷阱不算");
			});
			Target finale = target(h, 13, 10);
			h.world("英文", () -> Messages.setup(Languages.ENGLISH));
			play(h, finale, CardType.GRAND_FINALE);
			h.check(!finale.isAlive() && count(finale) == 1, "收场提示 " + logs);
			h.screenshot("finale");
			Target cycle = target(h, 10, 7);
			h.world("空转伤害", () -> {
				logs.clear();
				hero.subClass = HeroSubClasses.SPIN_MASTER;
				hero.cardDeck.held = new Card(CardType.SPIN);
				hero.cardDeck.addToTop(new Card(CardType.BLANK));
			});
			h.input("空转", () -> CardEffects.play(hero, hero.cardDeck.held, null));
			h.waitReady();
			h.check(!cycle.isAlive() && count(cycle) == 1, "空转击杀提示 " + logs);
			Target fancy = target(h, 10, 7);
			h.world("花式切牌", () -> {
				logs.clear();
				hero.talents.get(3).put(Talent.FANCY_SHUFFLE, 1);
				h.check(CardEffects.fancySpin(hero, 1) && !fancy.isAlive() && count(fancy) == 1,
						"无实体牌的追击只提示一次 " + logs);
			});
			Target hidden = target(h, 7, 10);
			h.world("视野外的陷阱卡", () -> {
				logs.clear();
				WornDartTrap trap = new WornDartTrap();
				trap.fromJokerCard = true;
				Dungeon.level.heroFOV[hidden.pos] = false;
				hidden.damage(new DamageInfo(8, DamageType.PHYSICAL, null, null, trap));
				h.check(!hidden.isAlive() && count(hidden) == 0 && logs.contains(Messages.get(hidden, "died")),
						"只听到原有提示，不暴露视野外的目标 " + logs);
			});
		} finally {
			GLog.update.remove(monitor);
		}
	}
}
