package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Grudge;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Phoenix;
import com.shatteredpixel.shatteredpixeldungeon.custom.buffs.SpellVulnerable;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Distortion;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// 只记录可传播的战斗状态。直接复制 Buff 或它的存档会连同 Actor 编号、行动时间和技能内部计数一起复制。
final class ContagiousEffects {
	private static final List<Class<? extends FlavourBuff>> TIMED = Arrays.asList(
			Amok.class, Blindness.class, BrokenArmor.class, Cripple.class, Daze.class, Degrade.class,
			HealingBlocked.class, Hex.class, Paralysis.class, Roots.class, Slow.class, SoulMark.class,
			Vertigo.class, Vulnerable.class, Weakness.class, WheelchairCrashBuff.class, MarkDebuff.class,
			BoundSoul.class, Grudge.Haunted.class, Phoenix.Scorch.class, Distortion.Distorted.class,
			StoneOfAggression.Aggression.class, Frost.class, Chill.class);

	private interface Apply<T extends Buff> {
		void set(T buff, float duration);
	}

	private static class Effect<T extends Buff> {
		final Class<T> type;
		final float amount;
		final Apply<T> apply;

		Effect(Class<T> type, float amount, Apply<T> apply) {
			this.type = type;
			this.amount = amount;
			this.apply = apply;
		}

		void giveTo(Char ch) {
			if (ch.isImmune(type)) return;
			float adjusted = amount * ch.resist(type);
			T old = ch.buff(type);
			if (adjusted <= 0 || (old != null && remaining(old) >= adjusted)) return;
			T copy = Buff.affect(ch, type);
			if (ch.buff(type) != copy) return;
			if (copy instanceof FlavourBuff) Buff.prolong(ch, type.asSubclass(FlavourBuff.class), amount);
			if (apply != null) apply.set(copy, adjusted);
		}
	}

	private final Map<Class<? extends Buff>, Effect<?>> effects = new HashMap<>();

	ContagiousEffects() {}

	ContagiousEffects(Char ch) {
		for (Buff b : ch.buffs()) {
			if (b.type != Buff.buffType.NEGATIVE) continue;
			Class<? extends Buff> type = b.getClass();
			if (TIMED.contains(type)) {
				add(type, b.cooldown(), null);
			} else if (type == Terror.class) {
				int id = ((Terror) b).object;
				add(Terror.class, b.cooldown(), (t, d) -> t.object = id);
			} else if (type == Charm.class) {
				int id = ((Charm) b).object;
				boolean allies = ((Charm) b).ignoreHeroAllies;
				add(Charm.class, b.cooldown(), (t, d) -> {
					t.object = id;
					t.ignoreHeroAllies = allies;
				});
			} else if (type == Dread.class) {
				int id = ((Dread) b).object;
				add(Dread.class, remaining(b), (t, d) -> {
					t.left = (int) Math.ceil(d);
					t.object = id;
				});
			} else if (type == Poison.class) {
				List<Object> chain = ((Poison) b).getCauseChain();
				add(Poison.class, remaining(b), (t, d) -> {
					t.left = d;
					t.setCauseChain(chain);
				});
			} else if (type == Bleeding.class) {
				List<Object> chain = ((Bleeding) b).getCauseChain();
				Class<?> cause = ((Bleeding) b).sourceClass();
				add(Bleeding.class, remaining(b), (t, d) -> t.set(d, cause, chain));
			} else if (type == Burning.class) {
				List<Object> chain = ((Burning) b).getCauseChain();
				add(Burning.class, remaining(b), (t, d) -> t.reignite(t.target, d, chain));
			} else if (type == HolyLowBurinng.class) {
				add(HolyLowBurinng.class, remaining(b), (t, d) -> t.reignite(t.target, d));
			} else if (type == HalomethaneBurning.class) {
				add(HalomethaneBurning.class, remaining(b), (t, d) -> t.reignite(t.target, d));
			} else if (type == Ooze.class) {
				add(Ooze.class, remaining(b), Ooze::set);
			} else if (type == Corrosion.class) {
				Corrosion acid = (Corrosion) b;
				float damage = acid.tickDamage();
				Class<?> cause = acid.sourceClass();
				add(Corrosion.class, acid.left, (t, d) -> t.inherit(d, damage, cause));
			} else if (type == SpellVulnerable.class) {
				float factor = ((SpellVulnerable) b).factor();
				add(SpellVulnerable.class, b.cooldown(), (t, d) -> t.setFactor(factor));
			} else if (type == Crystal.Crystallized.class) {
				Crystal.Crystallized crystal = (Crystal.Crystallized) b;
				float bonus = crystal.bonus();
				boolean hidden = crystal.hiddenBonus();
				add(Crystal.Crystallized.class, b.cooldown(), (t, d) -> t.setBonus(bonus, hidden));
			}
		}
	}

	// 周期伤害的 cooldown 只表示下次跳伤，流血没有固定时长，按强度比较。
	private static float remaining(Buff b) {
		if (b instanceof Poison) return ((Poison) b).left;
		if (b instanceof Bleeding) return ((Bleeding) b).level();
		if (b instanceof Burning) return ((Burning) b).turnsLeft();
		if (b instanceof HolyLowBurinng) return ((HolyLowBurinng) b).turnsLeft();
		if (b instanceof HalomethaneBurning) return ((HalomethaneBurning) b).turnsLeft();
		if (b instanceof Ooze) return ((Ooze) b).turnsLeft();
		if (b instanceof Corrosion) return ((Corrosion) b).left;
		if (b instanceof Dread) return ((Dread) b).left;
		return b.cooldown();
	}

	private <T extends Buff> void add(Class<T> type, float amount, Apply<T> apply) {
		if (amount > 0) keepLongest(new Effect<>(type, amount, apply));
	}

	private void keepLongest(Effect<?> next) {
		Effect<?> previous = effects.get(next.type);
		if (previous == null || next.amount > previous.amount) effects.put(next.type, next);
	}

	void merge(ContagiousEffects other) {
		for (Effect<?> effect : other.effects.values()) keepLongest(effect);
	}

	void apply(Char ch) {
		// 不用传来的异常洗掉目标已有的冰火；空白目标同时收到互斥状态时按固定顺序处理。
		for (Class<? extends FlavourBuff> type : TIMED) {
			if (type == Frost.class && (burning(ch) || ch.buff(Chill.class) != null)) continue;
			if (type == Chill.class && (burning(ch) || ch.buff(Frost.class) != null)) continue;
			give(ch, type);
		}
		give(ch, Dread.class);
		give(ch, Terror.class);
		give(ch, Charm.class);
		give(ch, Poison.class);
		give(ch, Bleeding.class);
		give(ch, Corrosion.class);
		give(ch, Ooze.class);
		give(ch, SpellVulnerable.class);
		give(ch, Crystal.Crystallized.class);
		if (ch.buff(Frost.class) == null && ch.buff(Chill.class) == null) {
			give(ch, Burning.class);
			give(ch, HolyLowBurinng.class);
			give(ch, HalomethaneBurning.class);
		}
	}

	private static boolean burning(Char ch) {
		return ch.buff(Burning.class) != null || ch.buff(HolyLowBurinng.class) != null
				|| ch.buff(HalomethaneBurning.class) != null;
	}

	private void give(Char ch, Class<? extends Buff> type) {
		Effect<?> effect = effects.get(type);
		if (effect != null && PulseInfection.enemy(ch)) effect.giveTo(ch);
	}
}
