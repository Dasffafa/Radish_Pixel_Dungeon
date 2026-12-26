package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeldCardTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Preparation;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardTargeter;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Flail;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.effects.Surprise;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.watabou.utils.SparseArray;
import java.util.ArrayList;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class Feedback_CardCombat implements Scenario {

	public static class Target extends Rat {
		boolean dodge, verb, surprise;
		int defense, hits;

		// 老鼠的随机护甲有时恰好抵掉空白卡的最低伤害。分开核对扣血与完全格挡。
		@Override public int drRoll() { return defense; }

		@Override public int defenseProc(Char attacker, int damage) {
			hits++;
			return super.defenseProc(attacker, damage);
		}

		@Override
		public int defenseSkill(Char attacker) {
			surprise = attacker.canSurpriseAttack();
			return dodge ? INFINITE_EVASION : 0;
		}

		@Override
		public String defenseVerb() {
			verb = true;
			return super.defenseVerb();
		}
	}

	public String describe() { return "鉴定卡收回按钮，卡片使用目标闪避提示和独立伏击判定"; }

	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		Hero hero = Dungeon.hero;
		h.world("手持鉴定卡", () -> {
			hero.cardDeck.held = new Card(CardType.IDENTIFY);
			HeldCardTracker.sync(hero);
		});
		h.frames(5);
		h.input("点击鉴定卡按钮", () -> Reflect.call(Reflect.get(Game.scene(), "action"), "onClick", new Class<?>[0]));
		h.waitReady();
		h.check(h.get(() -> hero.cardDeck.held == null && !(ActionIndicator.action instanceof HeldCardTracker)
				&& ActionIndicator.targetingIndicator == null), "鉴定后按钮正常收回且未进入瞄准");

		Target target = new Target();
		target.HP = target.HT = 500;
		target.state = target.PASSIVE;
		h.spawn(target, Arena.c(13, 10));
		KindOfWeapon[] weapons = {new Flail(), new Flail(), new Greatsword()};
		for (int n = 0; n < weapons.length; n++) {
			KindOfWeapon weapon = weapons[n];
			boolean dodge = n == 0;
			int before = target.HP;
			h.world("装备不能伏击的武器并准备攻击卡", () -> {
				hero.belongings.weapon = weapon;
				Buff.prolong(hero, Invisibility.class, 20f);
				target.dodge = dodge;
				target.surprise = false;
				h.require(hero.invisible > 0, "攻击前有隐身");
				hero.cardDeck.held = new Card(CardType.ATTACK);
			});
			h.input("打出攻击卡", () -> CardEffects.play(hero, hero.cardDeck.held, target.pos));
			h.waitReady();
			if (dodge) h.check(target.verb && target.HP == target.HT, "必闪时使用目标的防御提示");
			else h.check(target.surprise && target.HP < before, "持链枷或力量不足时卡片仍能伏击");
			h.check(h.get(() -> hero.invisible == 0 && hero.buff(Invisibility.class) == null),
					dodge ? "目标闪避后破隐" : "攻击卡命中后破隐");
			if (!dodge) {
				h.check(h.get(() -> {
					SparseArray<ArrayList<FloatingText>> stacks = Reflect.getStatic(FloatingText.class, "stacks");
					ArrayList<FloatingText> texts = stacks.get(target.pos);
					return texts != null && !texts.isEmpty() && texts.stream().noneMatch(text ->
							text.text().contains("伏击") || text.text().contains("Ambush"));
				}), "伤害跳字不再叠加伏击文字");
			}
			h.check(h.get(() -> hero.belongings.attackingWeapon() == weapon && !hero.canSurpriseAttack()), "出牌后恢复武器伏击限制");
		}
		h.world("防御卡与无目标投掷", () -> {
			Buff.prolong(hero, Invisibility.class, 20f);
			hero.cardDeck.held = new Card(CardType.DEFENSE);
		});
		h.input("打出防御卡", () -> CardEffects.play(hero, hero.cardDeck.held, null));
		h.waitReady();
		h.check(h.get(() -> hero.invisible > 0), "防御卡不破隐");
		for (CardType type : new CardType[]{CardType.BLANK, CardType.ATTACK, CardType.GRAND_FINALE}) {
			Card card = new Card(type);
			int empty = Arena.c(7, 10);
			h.world("核对弹道卡的投掷范围", () -> {
				hero.cardDeck.held = card;
				h.check(CardTargeter.isValidTarget(hero, card, empty)
						&& !CardTargeter.isValidTarget(hero, card, hero.pos), "无转职时能投向空地，不能投向自己 " + type);
			});
			h.input("向空地投掷", () -> CardEffects.play(hero, card, empty));
			h.waitReady();
			h.check(h.get(() -> hero.invisible > 0 && hero.cardDeck.held != card
					&& hero.cardDeck.drawPile.contains(card)), "投空也算出牌，未攻击时保留隐身 " + type);
		}
		for (CardType type : new CardType[]{CardType.BLANK, CardType.GRAND_FINALE, CardType.SPIN}) {
			h.world("隐身出牌", () -> {
				Buff.prolong(hero, Invisibility.class, 20f);
				Buff.affect(hero, Preparation.class);
				hero.cardDeck.held = new Card(type);
				if (type == CardType.SPIN) {
					hero.talents.get(2).put(Talent.FANCY_SHUFFLE, 1);
					hero.cardDeck.drawPile.add(new Card(CardType.BLANK));
				}
			});
			int hp = target.HP;
			h.input("出牌 " + type, () -> CardEffects.play(hero, hero.cardDeck.held, type == CardType.SPIN ? null : target.pos));
			h.waitReady();
			h.check(h.get(() -> target.HP < hp && hero.invisible == 0 && hero.buff(Preparation.class) == null),
					"攻击完成后解除隐身和准备 " + type);
		}
		h.world("准备完全格挡", () -> {
			target.defense = 100;
			Buff.prolong(hero, Invisibility.class, 20f);
			Buff.affect(hero, Preparation.class);
			hero.cardDeck.held = new Card(CardType.BLANK);
		});
		int hits = target.hits, hpBeforeBlock = target.HP;
		h.input("投出空白卡", () -> CardEffects.play(hero, hero.cardDeck.held, target.pos));
		h.waitReady();
		h.check(h.get(() -> target.hits == hits + 1 && target.HP == hpBeforeBlock), "空白卡命中但被护甲完全格挡");
		h.check(h.get(() -> hero.invisible == 0 && hero.buff(Preparation.class) == null), "完全格挡仍解除隐身和准备");
		h.world("单独的追击结算", () -> {
			target.defense = 0;
			Buff.prolong(hero, Invisibility.class, 20f);
			CardEffects.fancySpin(hero, 1);
			h.check(hero.invisible > 0, "追击由出牌者在整组结算后统一破隐");
		});
		h.frames(75);
		h.world("超力武器下用攻击卡伏击击杀", () -> {
			target.HP = 1;
			Buff.prolong(hero, Invisibility.class, 20f);
			hero.cardDeck.held = new Card(CardType.ATTACK);
		});
		h.input("打出致命攻击卡", () -> CardEffects.play(hero, hero.cardDeck.held, target.pos));
		h.waitReady();
		h.check(h.get(() -> {
			List<Gizmo> effects = Reflect.get(hero.sprite.parent, "members");
			return !target.isAlive() && hero.invisible == 0 && effects.stream().anyMatch(g -> g instanceof Surprise && g.alive);
		}), "致命一击仍显示伏击标识");
	}
}
