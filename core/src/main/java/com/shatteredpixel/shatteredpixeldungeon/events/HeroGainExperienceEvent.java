package com.shatteredpixel.shatteredpixeldungeon.events;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 计入升级进度后、升级判定前发布。事件传递原经验值，装备和天赋不受击杀经验折算影响。
 * AscensionChallenge 的经验不计入 hero.exp 但仍发布，用 source 区分。
 */
public class HeroGainExperienceEvent extends GameEvent {

	private final Hero hero;
	private final int exp;
	private final Class<?> source;

	public HeroGainExperienceEvent(@NotNull Hero hero, int exp, @Nullable Class<?> source) {
		this.hero = hero;
		this.exp = exp;
		this.source = source;
	}

	public @NotNull Hero getHero() { return hero; }

	public int getExp() { return exp; }

	public @Nullable Class<?> getSource() { return source; }
}
