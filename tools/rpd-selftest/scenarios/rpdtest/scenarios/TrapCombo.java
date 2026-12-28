package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.DistortionTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrimTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisintegrationTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ToxicGasRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeldCardTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCardDrawer;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashSet;

public class TrapCombo implements Scenario {
	public String describe() { return "联携空白卡只在落点结算一次，空楼层、单陷阱层和卡面"; }

	private Card trap(Class<?> type) {
		Card card = new Card(CardType.TRAP);
		card.trapClass = type;
		return card;
	}

	private LinkedHashSet<Class<?>> pool() {
		LinkedHashSet<Class<?>> types = new LinkedHashSet<>();
		Method roll = Reflect.method(CardEffects.class, "randomTrapClass");
		Random.pushGenerator(87201);
		try {
			for (int i = 0; i < 400; i++) types.add((Class<?>)roll.invoke(null));
		} catch (ReflectiveOperationException ex) {
			throw new AssertionError(ex);
		} finally {
			Random.popGenerator();
		}
		return types;
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		Hero hero = Dungeon.hero;
		CardDeck deck = hero.cardDeck;
		CardCritical.Target rat = new CardCritical.Target();
		rat.HP = rat.HT = 1000;
		rat.state = rat.PASSIVE;
		h.spawn(rat, Arena.c(14, 10));
		for (int rank : new int[]{1, 2, 3}) {
			final int points = rank;
			Card play = trap(AlarmTrap.class);
			Card blank = new Card(CardType.BLANK);
			Card reserve = new Card(CardType.BLANK);
			h.world("准备连携 " + rank, () -> {
				hero.subClass = HeroSubClasses.JOKER;
				hero.talents.get(2).put(Talent.DECK_COMBO, points);
				Buff.detach(hero, CardEffects.TrapCooldown.class);
				deck.drawPile.clear();
				deck.discardPile.clear();
				deck.addToTop(reserve);
				deck.addToTop(blank);
				deck.addToTop(trap(AlarmTrap.class));
				deck.held = play;
				HeldCardTracker.sync(hero);
				rat.strikes = 0;
				rat.state = rat.PASSIVE;
			});
			float start = Actor.now();
			h.input("打出警报陷阱", () -> CardEffects.play(hero, play, rat.pos));
			h.waitReady();
			h.world("结算 " + rank, () -> {
				h.check(rat.strikes == (points == 1 ? 0 : 1)
						&& (points == 1 || rat.received.getSource() == blank), "只由最上方空白卡追击一次");
				h.check(blank.type == (points == 3 ? CardType.TRAP : CardType.BLANK)
						&& (blank.trapClass != null) == (points == 3), "只有三级会收录随机陷阱");
				h.check(deck.allCards().size() == 4 && deck.drawPile.contains(blank) && deck.drawPile.contains(reserve)
						&& reserve.type == CardType.BLANK && deck.drawPile.contains(play)
						&& play.type == CardType.BLANK && play.trapClass == null, "不丢牌、不重复打出");
				h.check(hero.buff(CardEffects.TrapCooldown.class) != null && Actor.now() - start == 1,
						"只耗一个回合，陷阱进入冷却");
			});
		}

		h.world("重构陷阱也召来怪物", () -> {
			hero.talents.get(2).put(Talent.TRAP_MASTERY, 3);
			try {
				Reflect.method(CardEffects.class, "trapMasteryAfterPlay", Hero.class, Class.class).invoke(null, hero, DistortionTrap.class);
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
			h.check(rat.buff(Blindness.class) != null, "重构陷阱触发三级陷阱精通的致盲");
		});
		h.world("只从已经到达的普通楼层抽取，任务和特殊房间除外", () -> {
			int depth = Dungeon.depth;
			Dungeon.depth = 1;
			h.check(pool().size() == 1 && pool().contains(WornDartTrap.class), "首层只会生成老化飞镖");
			Dungeon.depth = 2;
			LinkedHashSet<Class<?>> base = pool();
			h.check(base.size() == 11 && base.contains(AlarmTrap.class), "下水道可抽到十一种陷阱");
			Dungeon.level.setTrap(new RockfallTrap().reveal(), Arena.c(12, 10));
			h.check(pool().equals(base), "单一陷阱不改变随机池");
			Dungeon.level.setTrap(new VaultLevel.VaultFlameTrap(), Arena.c(4, 4));
			Dungeon.level.setTrap(new ToxicGasRoom.ToxicVent(), Arena.c(4, 5));
			h.check(pool().equals(base), "不收录地形陷阱");
			for (Class<?> type : new Class<?>[]{VaultLevel.VaultFlameTrap.class, ToxicGasRoom.ToxicVent.class, RockfallTrap.class}) {
				Bundle bundle = new Bundle();
				trap(type).storeInBundle(bundle);
				Card old = new Card();
				old.restoreFromBundle(bundle);
				h.check(type == RockfallTrap.class ? old.type == CardType.TRAP && old.trapClass == type
						: old.type == CardType.BLANK && old.trapClass == null, "只修正无效旧卡 " + type);
			}

			String branch = Dungeon.branchId;
			FloorLayout layout = Dungeon.layout;
			deck.drawPile.clear();
			try {
				LinkedHashSet<Class<?>> all = new LinkedHashSet<>();
				String[] sides = {Branches.MOSS, Branches.CONVICT, Branches.MINING, Branches.VAULT};
				int[] sizes = {11, 15, 22, 29, 30};
				for (int region = 0; region < 5; region++) {
					Dungeon.branchId = Branches.MAIN;
					Dungeon.layout = FloorLayout.CLASSIC;
					Dungeon.depth = (region + 1) * 5;
					LinkedHashSet<Class<?>> regular = pool();
					h.check(regular.contains(new Class<?>[]{WornDartTrap.class, PoisonDartTrap.class, PoisonDartTrap.class,
							DisintegrationTrap.class, GrimTrap.class}[region]), "本区有指向性陷阱 " + region);
					Dungeon.layout = FloorLayout.EXPANDED;
					Dungeon.depth = (region + 1) * 6;
					h.check(regular.containsAll(all) && regular.size() == sizes[region] && pool().equals(regular), "两种主线布局匹配区域 " + region);
					if (region < sides.length) {
						Dungeon.branchId = sides[region];
						Dungeon.depth = 1;
						h.check(pool().equals(regular), "支线沿用主线进度池 " + sides[region]);
					}
					all.addAll(regular);
				}
				for (Class<?> type : all) deck.addToTop(trap(type));
			} finally {
				Dungeon.depth = depth;
				Dungeon.branchId = branch;
				Dungeon.layout = layout;
			}
			deck.held = new Card(CardType.BLANK);
			HeldCardTracker.sync(hero);
		});
		Card held = deck.held;
		h.input("主动收录本区以外的落石", () -> CardEffects.play(hero, held, Arena.c(12, 10)));
		h.world("手动吸取不受随机池限制", () -> {
			h.check(deck.held == null && held.type == CardType.TRAP && held.trapClass == RockfallTrap.class
					&& deck.drawPile.contains(held), "保留主动收录的实际陷阱");
			int pos = Arena.c(12, 10);
			h.check(!Dungeon.level.traps.get(pos).active && Dungeon.level.map[pos] == Terrain.INACTIVE_TRAP,
					"成功收录即解除原机关，不能用同一格反复收录");
			deck.held = trap(AlarmTrap.class);
			HeldCardTracker.sync(hero);
			GameScene.show(new WndCardDrawer(hero));
		});
		h.frames(12);
		h.screenshot("held");
		WndCardDrawer window = h.findWindow(WndCardDrawer.class);
		h.input("展开牌堆", () -> Reflect.call(window, "openPile", new Class[]{ArrayList.class, String.class},
				deck.drawPile, Messages.get(WndCardDrawer.class, "draw_pile")));
		h.frames(12);
		h.screenshot("trap-faces");
		h.closeWindows();
	}
}
