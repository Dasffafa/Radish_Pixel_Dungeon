package com.shatteredpixel.shatteredpixeldungeon.items.legacyItem;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;

// 村正
public class Muramasa extends MeleeWeapon {
    {
        image = ItemSpriteSheet.KATANA;
        hitSound = Assets.Sounds.HIT;
        hitSoundPitch = 1.1f;
        tier = 1;
    }

    @Override
    public int min(int lvl) {
        return 1;
    }

    @Override
    public int max(int lvl) {
        return 30+lvl*8;
    }

    @Override
    public int proc(Char attacker, Char defender, int damage) {
        int hit = super.proc(attacker, defender, damage);
        if (defender.isAlive()) Buff.prolong(defender, Amok.class, 5f);
        return hit;
    }

    public static boolean canStrike(Hero hero, Char enemy) {
        return enemy instanceof Mob && enemy.alignment == Char.Alignment.ENEMY && enemy.isAlive()
                && enemy.invisible == 0 && enemy.pos >= 0 && enemy.pos < Dungeon.level.length()
                && Dungeon.level.heroFOV[enemy.pos]
                && !((Mob) enemy).heroShouldInteract() && !hero.isCharmedBy(enemy)
                && !enemy.isInvulnerable(hero.getClass()) && hero.canAttack(enemy)
                && Actor.findChar(enemy.pos) == enemy; // 正在穿越其他角色的妖风等无法被点选
    }

    // 疯狂只在主手确实能砍到敌人时存在。旧存档可能在换装失败后仍带着它。
    public static boolean refresh(Hero hero) {
        if (hero == null || hero.belongings == null || Dungeon.level == null) return false;
        if (!(hero.belongings.weapon instanceof Muramasa) && hero.buff(MuramasaMania.class) == null) return false;
        if (hero.belongings.equippedWeapon() instanceof Muramasa && hero.buff(Terror.class) == null
                && hero.paralysed == 0 && hero.isAlive()) {
            for (Mob enemy : Dungeon.level.mobs) {
                if (canStrike(hero, enemy)) {
                    Buff.affect(hero, MuramasaMania.class);
                    return hero.buff(MuramasaMania.class) != null;
                }
            }
        }
        Buff.detach(hero, MuramasaMania.class);
        return false;
    }

    public static boolean blocksAction(Hero hero) {
        if (!refresh(hero)) return false;
        warn();
        return true;
    }

    public static void warn() {
        GLog.n(Messages.get(MuramasaMania.class, "mania"));
    }

    public static class MuramasaMania extends Buff {
        {
            type = buffType.NEGATIVE;
            announced = true;
        }

        @Override
        public void detach() {
            super.detach();
            updateQuickslot();
        }

        @Override
        public String icon() {
            return BuffIndicator.AMOK;
        }

        @Override
        public void tintIcon(Image icon) {
            icon.hardlight(0.2f, 0.6f, 1f);
        }

    }
}
