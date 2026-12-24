package com.shatteredpixel.shatteredpixeldungeon.events;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

// An invulnerable defender blocks the attack before accuracy is rolled.
// This is a committed attack, but does not trigger on-miss effects.
public class AttackBlockedEvent extends GameEvent {
	private final Char attacker;
	private final Char defender;
	private final Item attackerWeapon;

	public AttackBlockedEvent(@NotNull Char attacker, @NotNull Char defender, @Nullable Item attackerWeapon) {
		this.attacker = attacker;
		this.defender = defender;
		this.attackerWeapon = attackerWeapon;
	}

	public @NotNull Char getAttacker() { return attacker; }
	public @NotNull Char getDefender() { return defender; }
	public @Nullable Item getAttackerWeapon() { return attackerWeapon; }
}
