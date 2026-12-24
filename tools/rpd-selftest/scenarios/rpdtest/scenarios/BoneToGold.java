package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cardtrickster.WildCard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.CardTricksterArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfWealth;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class BoneToGold implements Scenario {
	public String describe() { return "点骨成金按财富加成掉消耗品，实投、升阶、落空、过期与锦上添花"; }

	public static class Target extends Rat {
		boolean evade;
		@Override public int defenseSkill(Char attacker) { return evade ? INFINITE_EVASION : 0; }
		@Override public int drRoll() { return 0; }
		@Override public void rollToDropLoot() {}
	}

	private void play(H h, Target target, CardType type) {
		Card card = new Card(type);
		h.world("手持卡牌", () -> Dungeon.hero.cardDeck.held = card);
		h.input("实投", () -> CardEffects.play(Dungeon.hero, card, target.pos));
		h.waitReady();
	}

	private void compare(H h, Hero hero, CardEffects.BoneToGold effect, int rank) {
		int pos = Arena.c(10, 7);
		hero.talents.get(3).put(Talent.HEAVY_REWARD, rank);
		h.check(effect.wealthLevel(hero) == rank + 2, "重金厚赏+" + rank);
		int matches = 0, nonGold = 0;
		for (int i = 0; i < 20; i++) {
			long seed = 611391L * i + 9571L;
			Item expected;
			Random.pushGenerator(seed);
			try {
				expected = RingOfWealth.genConsumableDrop(rank + 1);
			} finally {
				Random.popGenerator();
			}
			Random.pushGenerator(seed);
			try {
				effect.onCardKill(hero, pos);
			} finally {
				Random.popGenerator();
			}
			Heap heap = Dungeon.level.heaps.get(pos);
			if (heap != null) {
				Item drop = heap.pickUp();
				if (!(drop instanceof Gold)) nonGold++;
				if (drop.getClass() == expected.getClass() && drop.quantity() == expected.quantity()
						&& Dungeon.level.heaps.get(pos) == null) matches++;
			}
		}
		h.check(matches == 20 && nonGold > 0, "财富+" + (rank+2) + " 与消耗品池同种子同数量 " + matches + "/20，非金币 " + nonGold);
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		Hero hero = Dungeon.hero;
		Target target = new Target();
		target.state = target.PASSIVE;
		target.HP = target.HT = 1;
		target.evade = true;
		int pos = Arena.c(13, 10);
		h.spawn(target, pos);
		h.world("启用护甲技能", () -> {
			CardTricksterArmor armor = new CardTricksterArmor();
			armor.charge = 100;
			new WildCard().use(armor, hero);
			CardEffects.BoneToGold effect = hero.buff(CardEffects.BoneToGold.class);
			h.require(effect != null && armor.charge == 65f, "消耗35充能");
			for (int rank = 0; rank <= 4; rank++) compare(h, hero, effect, rank);
			hero.HP = 100;
			hero.talents.get(3).put(Talent.EXTRA_BLESSING, 4);
		});
		play(h, target, CardType.ATTACK);
		h.check(target.isAlive() && Dungeon.level.heaps.get(pos) == null && hero.HP < 105, "未命中没有奖励和治疗");
		h.world("必中", () -> target.evade = false);
		int before = hero.HP;
		play(h, target, CardType.BLANK);
		h.check(!target.isAlive() && Dungeon.level.heaps.get(pos) != null
				&& Dungeon.level.heaps.get(pos).items.size() == 1 && hero.HP >= before+18 && hero.HP < before+20, "空白卡击杀奖励一次并恢复6%");
		h.frames(6);
		h.screenshot("wildcard");
		Target later = new Target();
		later.HP = later.HT = 1;
		later.state = later.PASSIVE;
		int other = Arena.c(10, 13);
		h.spawn(later, other);
		h.world("技能结束", () -> hero.buff(CardEffects.BoneToGold.class).detach());
		play(h, later, CardType.ATTACK);
		h.check(!later.isAlive() && Dungeon.level.heaps.get(other) == null, "技能结束后正常击杀不再追加");
	}
}
