package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ArmoredStatue;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Random;

public class SnakeSpear extends MeleeWeapon{
    {
        image = ItemSpriteSheet.SNAKESPEAR;
        hitSound = Assets.Sounds.HIT;
        hitSoundPitch = 1.1f;

        tier = 3;
        RCH = 3;    //lots of extra reach
        DLY=1.2f;
    }

    @Override
    public int max(int lvl) {
        return  4*(tier+1) +    //12 base, down from 20
                lvl*(tier);     //+3 per level, down from +4
    }
    private int bonusMax(Char owner) {
        int empty = 4;
        if (owner instanceof Hero) {
            Belongings slots = ((Hero) owner).belongings;
            empty = 0;
            if (slots.armor == null) empty++;
            if (slots.secondaryArmor == null) empty++;
            if (slots.ring == null) empty++;
            if (slots.misc == null) empty++;
            if (slots.artifact == null) empty++;
        } else if (owner instanceof ArmoredStatue && ((ArmoredStatue) owner).armor() != null) {
            empty--;
        } else if (owner instanceof DriedRose.GhostHero && ((DriedRose.GhostHero) owner).armor() != null) {
            empty--;
        }
        return (3 + buffedLvl()) * empty;
    }

    @Override
    public int damageRoll(Char owner) {
        return super.damageRoll(owner) + Random.IntRange(0, bonusMax(owner));
    }

    @Override
    public String statsInfo() {
        if (levelKnown && isEquipped(Dungeon.hero)) {
            return Messages.get(this, "stats_desc2", bonusMax(Dungeon.hero));
        }
        return Messages.get(this, "stats_desc");
    }
}
