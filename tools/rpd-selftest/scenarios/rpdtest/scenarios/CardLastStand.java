package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Scenario;

public class CardLastStand implements Scenario {
	public String describe() { return "戏卡者背水一战只追加攻击其他可见敌人，沿用各级数量与伤害"; }

	public static class Target extends Rat {
		int hits, amount;
		Target linked;

		@Override public int defenseSkill(Char attacker) { return 0; }
		@Override public int drRoll() { return 0; }
		@Override public void damage(DamageInfo info) {
			if (info.getSource() instanceof Card) {
				hits++;
				// 追击按主目标暴击前伤害折算，每个目标独立判定暴击。
				amount = info.getBaseDamage();
			}
			super.damage(info);
			if (linked != null && linked.isAlive() && info.getSource() instanceof Card) {
				linked.HP = 0;
				linked.die(this);
			}
		}
	}

	private Target place(H h, int x, int y) {
		Target target = new Target();
		target.state = target.PASSIVE;
		target.HP = target.HT = 500;
		return h.spawn(target, Arena.c(x, y));
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		Hero hero = Dungeon.hero;
		Target main = place(h, 13, 10);
		Target hidden = place(h, 7, 10);
		h.fillTerrain(8, 5, 8, 15, Terrain.WALL);
		Target first = place(h, 10, 7);
		Target second = place(h, 10, 13);
		Target friend = place(h, 12, 13);
		Target unseen = place(h, 12, 8);
		Target[] all = {main, hidden, first, second, friend, unseen};
		h.world("确定视野边界", () -> {
			Dungeon.observe();
			h.require(!Dungeon.level.heroFOV[hidden.pos] && Dungeon.level.heroFOV[first.pos]
					&& Dungeon.level.heroFOV[second.pos], "墙后不可见，两侧可见");
			friend.alignment = Char.Alignment.ALLY;
			unseen.invisible = 1;
		});
		for (int[] row : new int[][]{{4, 0}, {4, 1}, {1, 2}, {2, 2}, {3, 2}, {4, 2}, {0, 2}, {4, -1}}) {
			int rank = row[0], count = row[1];
			Card card = new Card(CardType.ATTACK);
			h.world("配置连打", () -> {
				for (Target t : all) {
					t.hits = t.amount = 0;
					t.state = t.PASSIVE;
				}
				first.alignment = count == 0 ? Char.Alignment.NEUTRAL : Char.Alignment.ENEMY;
				second.alignment = count == 0 || count == 1 ? Char.Alignment.ALLY : Char.Alignment.ENEMY;
				hero.talents.get(3).put(Talent.CT_LAST_STAND, rank);
				hero.cardDeck.held = card;
				hero.cardDeck.drawPile.clear();
				hero.cardDeck.addToTop(new Card(count < 0 ? CardType.BLANK : CardType.ATTACK));
			});
			h.input("投出攻击卡", () -> CardEffects.play(hero, card, main.pos));
			h.waitReady();
			h.world("检查本次出牌", () -> {
				String note = "+" + rank + " 可选 " + count;
				h.check(main.hits == 1 && hidden.hits == 0 && friend.hits == 0 && unseen.hits == 0,
						note + " 主目标、墙后、友军、隐身实际 " + main.hits + "/" + hidden.hits + "/" + friend.hits + "/" + unseen.hits);
				int expected = rank == 0 || count < 0 ? 0 : Math.min(count, rank == 1 ? 1 : 2);
				int damage = Math.max(1, Math.round(main.amount * (rank <= 2 ? 0.5f : rank == 3 ? 0.75f : 1f)));
				h.check(first.hits + second.hits == expected && first.hits <= 1 && second.hits <= 1,
						note + " 追加 " + expected + " 个不同目标，实际 " + first.hits + "/" + second.hits);
				h.check((first.hits == 0 || first.amount == damage) && (second.hits == 0 || second.amount == damage),
						note + " 伤害按主攻击折算为 " + damage);
				h.check(hero.cardDeck.held != card && hero.cardDeck.totalSize() == 2, "只打出一张牌");
			});
		}
		Card attack = new Card(CardType.ATTACK);
		h.world("第一名追击目标受击会令另一名死亡", () -> {
			first.hits = second.hits = 0;
			first.linked = second;
			second.linked = first;
			hero.cardDeck.held = attack;
			hero.cardDeck.addToTop(new Card(CardType.ATTACK));
		});
		h.input("投出攻击卡", () -> CardEffects.play(hero, attack, main.pos));
		h.waitReady();
		h.check(first.isAlive() != second.isAlive() && first.hits + second.hits == 1, "连锁死亡后不再攻击或重复结算击杀");
	}
}
