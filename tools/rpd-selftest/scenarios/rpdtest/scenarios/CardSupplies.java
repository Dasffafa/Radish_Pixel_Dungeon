package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeldCardTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEvasion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import com.watabou.utils.Signal;

import java.util.ArrayList;

public class CardSupplies implements Scenario {
	public String describe() { return "封层只禁止卡牌补饱食和鉴定，保留正常进食、天赋和强化牌去留，校验中英文提示"; }

	private final ArrayList<String> logs = new ArrayList<>();

	private void play(H h, Card card, int option, float time) {
		Hero hero = Dungeon.hero;
		h.world("准备" + card.type, () -> {
			hero.cardDeck.held = card;
			HeldCardTracker.sync(hero);
			logs.clear();
		});
		float start = h.get(() -> Statistics.duration + Actor.now());
		h.input("打出手牌", () -> CardEffects.play(hero, card, null));
		if (card.power >= 2) {
			h.frames(4);
			WndOptions options = h.findWindow(WndOptions.class);
			h.require(options != null, "可选是否销毁鉴定卡");
			h.input("确认去留", () -> {
				if (option < 0) {
					options.onBackPressed();
				} else {
					options.hide();
					Reflect.call(options, "onSelect", new Class[]{int.class}, option);
				}
			});
		}
		h.waitReady();
		h.frames(6);
		h.world("检查出牌", () -> {
			if (card.power >= 2 && option < 0) {
				h.check(hero.ready && hero.cardDeck.held == card && !hero.cardDeck.drawPile.contains(card),
						"取消时仍然持有原牌");
			} else {
				h.check(hero.ready && hero.cardDeck.held != card && hero.cardDeck.drawPile.contains(card) == (option != 0),
						card.type + " 不堵手，保留或销毁只结算一次");
			}
			h.check(Math.abs(Statistics.duration + Actor.now() - start - time) < 0.001f, card.type + " 耗时 " + time);
		});
	}

	private void message(H h, String key) {
		String text = Messages.get(CardEffects.class, key);
		h.check(!text.contains("!!!") && !text.startsWith("Ms:") && logs.stream().anyMatch(line -> line.endsWith(text)), key + " 实际提示 " + logs);
	}

	@Override public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		Hero hero = Dungeon.hero;
		Hunger hunger = hero.buff(Hunger.class);
		Signal.Listener<String> monitor = line -> { logs.add(line); return false; };
		h.world("清空可鉴定目标", () -> {
			for (Item item : hero.belongings) {
				if (item instanceof Ring || item instanceof Potion || item instanceof Scroll) item.identify();
			}
			GLog.update.add(monitor);
		});
		try {
			for (Languages lang : new Languages[]{Languages.ENGLISH, Languages.CHINESE}) {
				h.world("切换语言", () -> Messages.setup(lang));
				play(h, new Card(CardType.IDENTIFY), -1, 1);
				message(h, "no_item");
				h.screenshot("empty-" + lang);
			}
			Ring ring = new RingOfFuror();
			int meals = Statistics.foodEaten;
			h.world("首领封锁", () -> {
				h.require(ring.collect() && !ring.isIdentified(), "背包有未鉴定的戒指");
				Dungeon.level.seal();
				Reflect.set(hunger, "level", 240f);
				h.require(hero.buff(LockedFloor.class).regenOn(), "尚有被动回复时间");
			});
			play(h, new Card(CardType.SMALL_RATION), -1, 3);
			message(h, "ration_locked");
			h.check(h.get(() -> hunger.hunger() == 240 && hero.buff(CardEffects.RationCooldown.class) == null),
					"封层时小口粮不回复也不开百回合冷却");
			play(h, new Card(CardType.IDENTIFY), -1, 1);
			message(h, "identify_locked");
			h.check(!ring.isIdentified(), "封层时无法鉴定");
			h.world("耗尽被动计时", () -> hero.buff(LockedFloor.class).removeTime(100));
			play(h, new Card(CardType.RATION), -1, 3);
			h.check(hunger.hunger() == 240 && Statistics.foodEaten == meals, "大口粮同样受限且没有进食事件");
			Card enhanced = new Card(CardType.IDENTIFY, 2);
			play(h, enhanced, -1, 0);
			h.check(logs.stream().noneMatch(line -> line.endsWith(Messages.get(CardEffects.class, "identify_locked"))),
					"取消不会尝试执行鉴定");
			play(h, enhanced, 1, 1);
			message(h, "identify_locked");
			play(h, new Card(CardType.IDENTIFY, 2), 0, 1);
			h.check(!ring.isIdentified(), "强化鉴定卡取消、保留和销毁均不绕过限制");
			h.screenshot("locked");
			h.world("高级口粮", () -> {
				hero.talents.get(1).put(Talent.ADVANCED_FOOD, 2);
				Buff.affect(hero, CardDrawer.DrawCooldown.class, 10);
			});
			play(h, new Card(CardType.SMALL_RATION), -1, 0);
			h.check(h.get(() -> hero.buff(CardDrawer.DrawCooldown.class) == null && hunger.hunger() == 240),
					"无耗时和取消抽卡冷却不受影响");
			h.useAndWait(h.give(new Food()), Food.AC_EAT);
			h.check(hunger.hunger() < 240 && Statistics.foodEaten == meals + 1, "封层不影响正常食物");
			h.world("解除封锁", () -> {
				Dungeon.level.unseal();
				Dungeon.challenges |= Challenges.NO_FOOD;
				Reflect.set(hunger, "level", 240f);
			});
			play(h, new Card(CardType.SMALL_RATION), -1, 0);
			h.check(h.get(() -> hunger.satiety() == 227 && hero.buff(CardEffects.RationCooldown.class) != null),
					"解除后节食挑战恢复三分之一，进入冷却");
			play(h, new Card(CardType.SMALL_RATION), -1, 0);
			message(h, "ration_cooling");
			h.check(hunger.satiety() == 227 && Statistics.foodEaten == meals + 1, "冷却中无法重复恢复，不算正常进食");
			play(h, new Card(CardType.IDENTIFY, 2), 1, 1);
			h.check(ring.isIdentified() && logs.contains(GLog.POSITIVE + Messages.get(CardEffects.class, "identified_one", ring.name())),
					"解除后鉴定成功且显示物品名 " + logs);
			Ring other = new RingOfEvasion();
			h.world("背包遗失", () -> {
				h.require(other.collect() && !other.isIdentified(), "另有未鉴定物品");
				Buff.affect(hero, LostInventory.class);
			});
			play(h, new Card(CardType.IDENTIFY), -1, 1);
			message(h, "no_item");
			h.check(!other.isIdentified(), "保留的手牌不能鉴定遗失背包中的物品");
			h.world("其他职业获得鉴定天赋", () -> {
				Buff.detach(hero, LostInventory.class);
				Dungeon.level.seal();
				CardEffects.identifyRandom(hero, 1);
				h.check(other.isIdentified(), "非卡牌的一次性鉴定不受限制");
				Dungeon.level.unseal();
			});
		} finally {
			h.get(() -> { GLog.update.remove(monitor); return null; });
		}
	}
}
