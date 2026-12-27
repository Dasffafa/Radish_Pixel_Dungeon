package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class DarkShadowSword extends MeleeWeapon {

    {
        image = ItemSpriteSheet.DARK_SHADOW_SWORD;
        tier = 2;
        ACC = 1.2f;
    }

    @Override
    public float delayFactor(Char user, boolean preview) {
        float delay = super.delayFactor(user, preview);
        if (Dungeon.level == null) return delay;
        boolean[] fov = user.fieldOfView != null ? user.fieldOfView : Dungeon.level.heroFOV;
        if (fov == null) return delay;
        int visibleMobs = 0;
        for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])){
            if(fov[mob.pos] && mob.alignment == Char.Alignment.ENEMY){
                visibleMobs++;
            }
        }
        float speedBonus = (0.2f + 0.05f * level()) * visibleMobs;
        delay *= Math.max(0.25f, 1 - speedBonus);
        return delay;
    }

    @Override
    public String desc() {
        int visibleMobs = 0;
        if (Dungeon.level != null && Dungeon.level.heroFOV != null) {
            for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
                if (Dungeon.level.heroFOV[mob.pos] && mob.alignment == Char.Alignment.ENEMY) visibleMobs++;
            }
        }
        float delay = Math.max(0.25f, 1f - (0.2f + 0.05f * visiblyUpgraded()) * visibleMobs);
        return Messages.get(this, levelKnown ? "desc" : "typical_desc", String.format("%.2f", delay));
    }

    @Override
    public int min(int lvl) {
        return 2 + lvl;
    }
    @Override
    public int max(int lvl) {
        return 12 + lvl * 2;
    }

}
