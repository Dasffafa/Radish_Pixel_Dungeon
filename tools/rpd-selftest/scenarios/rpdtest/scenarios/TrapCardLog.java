package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeldCardTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Signal;
import java.util.ArrayList;
import java.util.Collections;
import rpdtest.H;
import rpdtest.Scenario;

public class TrapCardLog implements Scenario {
	public String describe() { return "陷阱师抽卡显示陷阱类型，手动和自动都只报一次"; }

	private final ArrayList<String> logs = new ArrayList<>();

	private void prepare(H h, CardType type, Class<?> trap) {
		h.world("将测试卡置顶", () -> {
			Hero hero = Dungeon.hero;
			CardDeck deck = CardDeck.getOrCreate(hero);
			deck.held = null;
			CardDrawer.cancelCooldown(hero);
			Card card = new Card(type);
			card.trapClass = trap;
			deck.addToTop(card);
			HeldCardTracker.sync(hero);
			logs.clear();
		});
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		Signal.Listener<String> monitor = line -> { logs.add(line); return false; };
		Languages previous = h.get(Messages::lang);
		h.world("陷阱师", () -> {
			Dungeon.hero.subClass = HeroSubClasses.JOKER;
			GLog.update.add(monitor);
		});
		try {
			for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
				h.world("切换语言", () -> Messages.setup(lang));
				boolean zh = lang == Languages.CHINESE;
				prepare(h, CardType.TRAP, AlarmTrap.class);
				h.use(h.get(() -> Dungeon.hero.belongings.getItem(CardDrawer.class)), CardDrawer.AC_DRAW);
				h.waitReady();
				h.frames(6);
				String manual = zh ? "你抽到了警报陷阱卡。" : "You drew the alarm trap card.";
				h.check(h.get(() -> Dungeon.hero.cardDeck.held.trapClass == AlarmTrap.class
						&& Collections.frequency(logs, manual) == 1), lang + " 手动抽卡显示具体类型 " + logs);
				h.world("已有手牌，不能再抽", () -> {
					h.check(!CardDrawer.drawCard(Dungeon.hero) && !CardDrawer.autoDraw(Dungeon.hero)
							&& Collections.frequency(logs, manual) == 1, "失败不会重复播报");
				});
				prepare(h, CardType.TRAP, PoisonDartTrap.class);
				h.rest(1);
				h.frames(8);
				String automatic = zh ? "你抽到了毒镖陷阱卡。" : "You drew the poison dart trap card.";
				h.check(h.get(() -> Dungeon.hero.cardDeck.held.trapClass == PoisonDartTrap.class
						&& Collections.frequency(logs, automatic) == 1
						&& !logs.contains(Messages.get(CardDrawer.class, "drew", CardType.TRAP.title()))),
						lang + " 自动抽卡只显示一条具体提示 " + logs);
				h.screenshot("trap-" + lang);
				for (CardType type : new CardType[]{CardType.TRAP, CardType.BLANK}) {
					prepare(h, type, null);
					h.world("旧档缺陷阱或普通牌", () -> h.check(CardDrawer.drawCard(Dungeon.hero)
							&& logs.contains(Messages.get(CardDrawer.class, "drew", type.title())), "保留常规提示 " + type));
				}
			}
		} finally {
			h.get(() -> {
				GLog.update.remove(monitor);
				Messages.setup(previous);
				return null;
			});
		}
	}
}
