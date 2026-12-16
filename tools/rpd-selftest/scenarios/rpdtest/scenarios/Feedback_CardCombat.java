package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeldCardTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Flail;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.effects.Surprise;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class Feedback_CardCombat implements Scenario {

	public static class Target extends Rat {
		boolean dodge, verb, surprise;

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
				hero.invisible = 1;
				target.dodge = dodge;
				target.surprise = false;
				hero.cardDeck.held = new Card(CardType.ATTACK);
			});
			h.input("打出攻击卡", () -> CardEffects.play(hero, hero.cardDeck.held, target.pos));
			h.waitReady();
			if (dodge) h.check(target.verb && target.HP == target.HT, "必闪时使用目标的防御提示");
			else h.check(target.surprise && target.HP < before, "持链枷或力量不足时卡片仍能伏击");
			h.check(h.get(() -> hero.belongings.attackingWeapon() == weapon && !hero.canSurpriseAttack()), "出牌后恢复武器伏击限制");
		}
		h.frames(75);
		h.world("超力武器下用攻击卡伏击击杀", () -> {
			target.HP = 1;
			hero.invisible = 1;
			hero.cardDeck.held = new Card(CardType.ATTACK);
		});
		h.input("打出致命攻击卡", () -> CardEffects.play(hero, hero.cardDeck.held, target.pos));
		h.waitReady();
		h.check(h.get(() -> {
			List<Gizmo> effects = Reflect.get(hero.sprite.parent, "members");
			return !target.isAlive() && effects.stream().anyMatch(g -> g instanceof Surprise && g.alive);
		}), "致命一击仍显示伏击标识");
	}
}
