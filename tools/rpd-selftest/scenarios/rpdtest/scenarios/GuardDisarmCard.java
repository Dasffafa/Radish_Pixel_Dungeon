package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.RoyalGuard;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.KillBoatSword;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisarmingTrap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Signal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import rpdtest.H;
import rpdtest.Scenario;

/** 陷阱师在同一格投放缴械陷阱时，分清卡片已释放和卫兵已被缴械。 */
public class GuardDisarmCard implements Scenario {
	public String describe() { return "缴械陷阱卡成功、诅咒束缚和没有落点的实际结果与提示"; }

	private final List<String> logs = Collections.synchronizedList(new ArrayList<>());

	private void play(H h, int x, boolean cursed, boolean blocked, String result) {
		Hero hero = Dungeon.hero;
		RoyalGuard guard = new RoyalGuard();
		KillBoatSword sword = new KillBoatSword();
		sword.cursed = cursed;
		guard.mobEquipment.weapon = sword;
		guard.state = guard.PASSIVE;
		h.spawn(guard, Arena.c(x, 8));
		Card card = new Card(CardType.TRAP);
		card.trapClass = DisarmingTrap.class;
		h.world("准备卫兵与手牌", () -> {
			hero.cardDeck.held = card;
			hero.cardDeck.addToTop(new Card(CardType.ATTACK));
			Buff.detach(hero, CardEffects.TrapCooldown.class);
			// 测试场的随机传送只会选入口。
			Dungeon.level.pit[Dungeon.level.entrance()] = blocked;
			logs.clear();
		});
		h.input("出陷阱卡", () -> CardEffects.play(hero, card, guard.pos));
		h.waitReady();
		h.frames(4);
		h.world(result, () -> {
			Dungeon.level.pit[Dungeon.level.entrance()] = false;
			h.check(card.type == CardType.BLANK && hero.buff(CardEffects.TrapCooldown.class) != null, "卡已结算且进入冷却");
			boolean retained = cursed || blocked;
			h.check(guard.equipment() == (retained ? sword : null), "持刀状态正确");
			h.check(guard.description().contains(retained ? sword.name() : Messages.get(guard, "unarmed")), "描述跟随结果");
			for (String key : new String[]{"guard_disarm", "guard_cursed", "guard_no_space"}) {
				String line = Messages.get(DisarmingTrap.class, key);
				h.check(!line.contains("NO TEXT FOUND")
						&& Collections.frequency(logs, GLog.WARNING + line) == (result.equals(key) ? 1 : 0),
						Messages.lang() + " " + key + " " + logs);
			}
		});
	}

	@Override
	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		h.placeHero(Arena.c(10, 11));
		h.world("陷阱师", () -> Dungeon.hero.subClass = HeroSubClasses.JOKER);
		Languages previous = h.get(Messages::lang);
		Signal.Listener<String> monitor = line -> { logs.add(line); return false; };
		GLog.update.add(monitor);
		try {
			for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
				h.world("切换语言", () -> Messages.setup(lang));
				int start = lang == Languages.CHINESE ? 8 : 11;
				play(h, start, false, false, "guard_disarm");
				play(h, start + 1, true, false, "guard_cursed");
				play(h, start + 2, false, true, "guard_no_space");
				h.screenshot("guard-card-" + lang);
			}
		} finally {
			GLog.update.remove(monitor);
			h.world("恢复语言", () -> Messages.setup(previous));
		}
	}
}
