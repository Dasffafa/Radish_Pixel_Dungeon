package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.EclipseRing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;

/**
 * 日蚀附魔：装备者不处于房间边缘时，攻击会波及视野内的其他敌人。
 * 范围伤害为本次伤害的 20%，武器等级每级提高 2%。
 */
public class Eclipse extends Weapon.Enchantment {

    private static final ItemSprite.Glowing TWILIGHT = new ItemSprite.Glowing( 0x7246A1 );

    @Override
    public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
        if (!(attacker instanceof Hero) || damage <= 0) {
            return damage;
        }
        if (Dungeon.level == null || Dungeon.level.heroFOV == null) {
            return damage;
        }
        Hero hero = (Hero) attacker;
        // 只有站在房间内部才触发，贴墙时无效
        if (atRoomEdge( hero.pos )) {
            return damage;
        }

        EclipseRing.show(hero.pos);

        int level = Math.max( 0, weapon.buffedLvl() );
        int aoe = Math.max( 1, Math.round(damage * (0.20f + 0.02f * level) * damagePower(weapon, attacker, false)) );

        for (Char ch : Actor.chars()) {
            if (ch == attacker || ch == defender || !ch.isAlive()) {
                continue;
            }
            if (ch.alignment != Char.Alignment.ENEMY) {
                continue;
            }
            if (Dungeon.level.heroFOV[ch.pos]) {
                ch.damage( new DamageInfo( aoe, DamageType.MAGICAL, attacker, weapon, this ) );
            }
        }
        return damage;
    }

    private static boolean atRoomEdge( int pos ) {
        int w = Dungeon.level.width();
        int x = pos % w, y = pos / w;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx == 0 && dy == 0) {
                    continue;
                }
                int nx = x + dx, ny = y + dy;
                if (nx < 0 || ny < 0 || nx >= w || ny >= Dungeon.level.height()) {
                    continue;
                }
                if (Dungeon.level.solid[ny * w + nx]) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public String weaponDesc() {
        Weapon weapon = describedWeapon();
        if (weapon == null) return desc();
        float ratio = 0.20f + 0.02f * Math.max(0, weapon.buffedLvl());
        return Messages.get(this, "active_desc", percent(ratio * descriptionPower()));
    }

    @Override
    public ItemSprite.Glowing glowing() {
        return TWILIGHT;
    }
}
