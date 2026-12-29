package com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.utils.Bundle;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

public class Stubbornness extends Weapon.Enchantment {

    private static final ItemSprite.Glowing BLACK = new ItemSprite.Glowing(0x000000);
    private int cleansings;

    public boolean isRemoveOnce() {
        return cleansings > 0;
    }

    private static int required(Hero owner, boolean preview) {
        return owner != null && owner.buff(MagicImmune.class) == null
                && RingOfArcana.enchantPowerMultiplier(owner, preview) >= 2f ? 3 : 2;
    }

    // 只记录已用的祛邪次数。换戒指不重置进度，也不直接清除诅咒。
    public boolean resistsCleanse(Hero owner) {
        return ++cleansings < required(owner, false);
    }

    @Override
    protected String describeWeapon(Weapon weapon) {
        if (weapon == null) return desc();
        if (cleansings >= 2) return Messages.get(this, "last");
        int required = required(hero, true);
        if (required > 2) return Messages.get(this, "active_desc", required - cleansings);
        return cleansings == 0 ? desc() : desc() + "\n\n" + Messages.get(this, "progress");
    }

    @Override
    public boolean canStackWith(Weapon.Enchantment other) {
        return other instanceof Stubbornness && cleansings == ((Stubbornness) other).cleansings;
    }

    @Override
    public int proc(Weapon weapon, Char attacker, Char defender, int damage) {
        return damage;
    }

    @Override
    public boolean curse() {
        return true;
    }

    @Override
    public ItemSprite.Glowing glowing() {
        return BLACK;
    }

    private static final String REMOVED_ONCE = "removed_once";
    private static final String CLEANSINGS = "cleansings";

    @Override
    public void storeInBundle(Bundle bundle) {
        bundle.put(CLEANSINGS, cleansings);
        bundle.put(REMOVED_ONCE, isRemoveOnce());
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        cleansings = bundle.contains(CLEANSINGS) ? bundle.getInt(CLEANSINGS)
                : bundle.getBoolean(REMOVED_ONCE) ? 1 : 0;
    }
}
