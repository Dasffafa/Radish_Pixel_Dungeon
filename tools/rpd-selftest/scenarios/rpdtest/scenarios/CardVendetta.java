package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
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
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects.Vendetta;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Scenario;

public class CardVendetta implements Scenario {
	public String describe() { return "以牙还牙只在防御卡当回合记录掉血，存量跨回合、读档与落空保留"; }

	public static class Target extends Rat {
		boolean evade;
		int amount;
		@Override public int defenseSkill(Char attacker) { return evade ? INFINITE_EVASION : 0; }
		@Override public int drRoll() { return 0; }
		@Override public void damage(DamageInfo info) {
			if (info.getSource() instanceof Card) amount = info.getDamage();
			super.damage(info);
		}
	}

	private int stored() {
		Vendetta v = Dungeon.hero.buff(Vendetta.class);
		return v == null ? 0 : v.stored;
	}

	private void defend(H h, int rank, boolean hurt) {
		Hero hero = Dungeon.hero;
		Card card = new Card(CardType.DEFENSE);
		h.world("准备防御卡", () -> {
			hero.talents.get(3).put(Talent.CT_VENDETTA, rank);
			hero.cardDeck.held = card;
		});
		h.input("同一回合受到多次伤害", () -> {
			Actor.addDelayed(new Actor() {
				@Override protected boolean act() {
					hero.damage(new DamageInfo(1, DamageType.PHYSICAL_NO_ARMOR, null, null, this));
					if (hurt) {
						hero.damage(DamageInfo.trueDamage(20, this));
						hero.damage(DamageInfo.trueDamage(20, this));
					}
					remove(this);
					return true;
				}
			}, 0.5f);
			CardEffects.play(hero, card, null);
		});
		h.waitReady();
	}

	private void attack(H h, Target target, boolean evade) {
		Card card = new Card(CardType.ATTACK);
		h.world("准备攻击卡", () -> {
			Dungeon.hero.cardDeck.held = card;
			target.evade = evade;
			target.amount = 0;
		});
		h.input("打出攻击卡", () -> CardEffects.play(Dungeon.hero, card, target.pos));
		h.waitReady();
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		h.world("收藏家", () -> {
			Dungeon.hero.subClass = HeroSubClasses.ILLUSIONIST;
			Talent.initSubclassTalents(Dungeon.hero);
			Dungeon.hero.HT = Dungeon.hero.HP = 500;
		});
		defend(h, 0, true);
		h.check(h.get(() -> Dungeon.hero.buff(Vendetta.class) == null), "未学天赋时不挂状态");
		defend(h, 4, false);
		h.check(h.get(() -> Dungeon.hero.buff(Vendetta.class) == null), "仅护盾受损时不留下空状态");
		int total = 0;
		for (int rank = 1; rank <= 4; rank++) {
			defend(h, rank, true);
			total += 6 * rank;
			h.check(h.get(this::stored) == total, "防御卡 +" + rank + " 当回合逐次记录，累计 " + total);
			h.world("轮到英雄后再受伤", () -> Dungeon.hero.damage(DamageInfo.trueDamage(20, this)));
			h.check(h.get(this::stored) == total, "下回合不再记录");
		}
		h.saveAndReload();
		h.world("跨存档受击", () -> Dungeon.hero.damage(DamageInfo.trueDamage(20, this)));
		h.check(h.get(this::stored) == 60, "重载保留存量且不重新开启记录");
		Target target = new Target();
		target.state = target.PASSIVE;
		target.HT = target.HP = 500;
		h.spawn(target, Arena.c(13, 10));
		attack(h, target, true);
		h.check(target.amount == 0 && h.get(this::stored) == 60, "攻击卡落空不清空存量");
		attack(h, target, false);
		h.check(target.amount >= 62 && target.amount <= 70, "首次命中附加 60，实际 " + target.amount);
		h.check(h.get(() -> Dungeon.hero.buff(Vendetta.class) == null), "消耗后移除状态");
		attack(h, target, false);
		h.check(target.amount >= 2 && target.amount <= 10, "第二次命中没有重复附伤");
		h.world("旧存档只有存量和旧比例", () -> {
			Bundle old = new Bundle();
			old.put("ratio", 0.6f);
			old.put("stored", 13);
			Vendetta restored = new Vendetta();
			restored.restoreFromBundle(old);
			restored.onDamageTaken(20, DamageInfo.trueDamage(20));
			h.check(restored.stored == 13, "兼容旧存档，不沿用永久记录");
		});
	}
}
