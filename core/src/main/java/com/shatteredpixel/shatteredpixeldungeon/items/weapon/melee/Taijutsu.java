package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Calm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CriticalAttack;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class Taijutsu extends MeleeWeapon {

    {
        image = ItemSpriteSheet.TAIKIG;
        hitSound = Assets.Sounds.HIT_SLASH;
        hitSoundPitch = 1f;

        tier = 5;
    }

    @Override
    public int min(int lvl){
        return 1;
    }

    @Override
    public int max(int lvl){
        return 30 + lvl * 7;
    }

    // 复活、找回背包及主副手切换都可能跳过 doEquip。只认当前可用的主手。
    public static void refresh(Hero hero) {
        if (hero.belongings.equippedWeapon() instanceof Taijutsu) {
            Buff.affect(hero, Calm.class);
            Buff.affect(hero, CriticalAttack.class);
        } else {
            Buff.detach(hero, Calm.class);
            Buff.detach(hero, CriticalAttack.class);
        }
    }
}
