package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap;
import java.util.Map;
import java.util.HashMap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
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
	public String describe() { return "点骨成金基础掉落和第二份奖励，实投、空转、陷阱、落空、过期与锦上添花"; }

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

	private static void count(Map<Class<?>, Integer> counts, Item item) {
		counts.merge(item.getClass(), item.quantity(), Integer::sum);
	}

	private void compare(H h, Hero hero, CardEffects.BoneToGold effect, int rank) {
		int pos = Arena.c(10, 7);
		hero.talents.get(3).put(Talent.HEAVY_REWARD, rank);
		int matches = 0, bonus = 0, nonGold = 0;
		for (int i = 0; i < 32; i++) {
			long seed = 611391L * i + 9571L;
			Map<Class<?>, Integer> expected = new HashMap<>();
			Random.pushGenerator(seed);
			try {
				boolean second = rank == 4 || (rank > 0 && Random.Int(4) < rank);
				if (second) bonus++;
				count(expected, RingOfWealth.genConsumableDrop(1));
				if (second) count(expected, RingOfWealth.genConsumableDrop(1));
			} finally {
				Random.popGenerator();
			}
			Random.pushGenerator(seed);
			try {
				effect.onCardKill(hero, pos);
			} finally {
				Random.popGenerator();
			}
			// 同类物品可能叠成一堆，应按种类和总数量比较。
			Map<Class<?>, Integer> actual = new HashMap<>();
			Heap heap = Dungeon.level.heaps.get(pos);
			while (heap != null && !heap.items.isEmpty()) {
				Item drop = heap.pickUp();
				if (!(drop instanceof Gold)) nonGold++;
				count(actual, drop);
			}
			if (expected.equals(actual) && Dungeon.level.heaps.get(pos) == null) matches++;
		}
		h.check(matches == 32 && nonGold > 0, "重金厚赏+" + rank + " 同种子同物品数量 " + matches + "/32");
		h.check(rank == 0 ? bonus == 0 : rank == 4 ? bonus == 32 : bonus > 0 && bonus < 32,
				"等级 " + rank + " 的固定样本中第二份掉落 " + bonus + "/32");
	}

	private Target spawnAt(H h, int x, int y) {
		Target target = new Target();
		target.state = target.PASSIVE;
		target.HP = target.HT = 1;
		return h.spawn(target, Arena.c(x, y));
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
				&& Dungeon.level.heaps.get(pos).items.stream().mapToInt(Item::quantity).sum() >= 2
				&& hero.HP >= before+18 && hero.HP < before+20, "满级实投出两份，锦上添花只恢复一次6%");
		h.frames(6);
		h.screenshot("wildcard");
		Target cycle = spawnAt(h, 7, 10);
		h.world("空转命中空白卡", () -> {
			Buff.prolong(hero, CardEffects.BoneToGold.class, 10f);
			hero.subClass = HeroSubClasses.SPIN_MASTER;
			hero.cardDeck.held = new Card(CardType.SPIN);
			hero.cardDeck.addToTop(new Card(CardType.BLANK));
		});
		h.input("空转", () -> CardEffects.play(hero, hero.cardDeck.held, null));
		h.waitReady();
		h.check(!cycle.isAlive() && Dungeon.level.heaps.get(cycle.pos) != null, "空转伤害击杀触发掉落");
		Target dart = spawnAt(h, 10, 7);
		h.world("陷阱卡", () -> {
			hero.subClass = HeroSubClasses.JOKER;
			hero.cardDeck.held = new Card(CardType.TRAP);
			hero.cardDeck.held.trapClass = WornDartTrap.class;
		});
		h.input("投出陷阱卡", () -> CardEffects.play(hero, hero.cardDeck.held, dart.pos));
		h.waitReady();
		h.frames(10);
		h.check(!dart.isAlive() && Dungeon.level.heaps.get(dart.pos) != null, "陷阱卡击杀触发掉落");
		Target normal = spawnAt(h, 8, 8);
		h.world("普通陷阱", () -> normal.die(new WornDartTrap()));
		h.check(!normal.isAlive() && Dungeon.level.heaps.get(normal.pos) == null, "普通陷阱不触发掉落");
		Target blast = spawnAt(h, 10, 14);
		Target chain = spawnAt(h, 12, 12);
		h.world("爆炸陷阱卡和旁边的普通炸弹", () -> {
			Buff.detach(hero, CardEffects.TrapCooldown.class);
			hero.cardDeck.held = new Card(CardType.TRAP);
			hero.cardDeck.held.trapClass = ExplosiveTrap.class;
			hero.HP = 110;
			Dungeon.level.drop(new Bomb(), Arena.c(11, 12));
		});
		h.input("向空地投出爆炸陷阱卡", () -> CardEffects.play(hero, hero.cardDeck.held, Arena.c(10, 13)));
		h.waitReady();
		h.frames(8);
		h.check(!chain.isAlive() && Dungeon.level.heaps.get(chain.pos) == null, "殉爆的普通炸弹击杀不触发掉落");
		h.check(!blast.isAlive() && Dungeon.level.heaps.get(blast.pos) != null
				&& hero.HP >= 128 && hero.HP < 130, "仅爆炸陷阱卡直接击杀触发掉落和治疗");
		Target ground = spawnAt(h, 6, 14);
		int healed = hero.HP;
		h.world("地面的爆炸陷阱", () -> new ExplosiveTrap().set(ground.pos).activate());
		h.check(!ground.isAlive() && Dungeon.level.heaps.get(ground.pos) == null && hero.HP == healed,
				"普通爆炸陷阱不触发掉落和治疗");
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
