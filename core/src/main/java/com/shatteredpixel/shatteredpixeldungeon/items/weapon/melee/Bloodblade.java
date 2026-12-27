package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

public class Bloodblade extends MeleeWeapon{

    public static final String AC_SAC	= "SAC";
    private static final int HEALTH_COST = 5;
    private static final int BONUS = 3;
    public int sac=0;
    {
        image = ItemSpriteSheet.BLOODBLADE1;
        hitSound = Assets.Sounds.HIT_SLASH;
        hitSoundPitch = 1f;

        tier = 4;
        defaultAction= AC_SAC;
    }
    @Override
    public float critChanceBonus(Char attacker, Char defender, boolean surprise) {
        return sac;
    }

    @Override
    public ArrayList<String> actions(Hero hero ) {
        ArrayList<String> actions = super.actions( hero );
        actions.add( AC_SAC );
        return actions;
    }
    private void updateImage(){
        if (sac >= 10 * BONUS){
            image =ItemSpriteSheet.BLOODBLADE3;
        }
        else if (sac >= 5 * BONUS){
            image =ItemSpriteSheet.BLOODBLADE2;
        }
        else image = ItemSpriteSheet.BLOODBLADE1;
        updateQuickslot();
    }
    @Override
    public void execute( Hero hero, String action ) {

        super.execute( hero, action );

        if (action.equals( AC_SAC )) {
            if (!isEquipped( hero )){
                GLog.w(Messages.get(this,"not_equipped"));
            }
            else {
                // 使用 hero.HT 而非硬编码公式，兼容月华等非标准HP成长角色
                if (hero.HT <= HEALTH_COST){
                    GLog.w(Messages.get(this,"low_ht"));
                }
                else {
                    hero.HTBoost -= HEALTH_COST;
                    hero.updateHT(false);
                    sac += BONUS;
                    GLog.i(Messages.get(this,"sac"));
                    updateImage();
                    Regeneration r=hero.buff(Regeneration.class);
                    if (r!=null){
                        r.reduce_regen+=0.04f;
                    }
                }
            }
        }
    }
    @Override
    public int max(int lvl) {
        return  4*(tier+1) +    //20 base, down from 25
                lvl*(tier+1)   //scaling unchanged
                +sac;
    }

    @Override
    public String statsInfo() {
        int sacrifices = sac / BONUS;
        String info = Messages.get(this, "stats_desc", HEALTH_COST)
                + "\n\n" + (sacrifices == 1 ? Messages.get(this, "first") : Messages.get(this, "cnt", sacrifices));
        if (sacrifices >= 10) info += Messages.get(this, "sac2");
        else if (sacrifices >= 5) info += Messages.get(this, "sac1");
        return info;
    }

    private static final String SACR = "sacr";
    @Override
    public void restoreFromBundle( Bundle bundle ) {
        super.restoreFromBundle(bundle);
        sac = bundle.getInt(SACR);
        updateImage();
    }

    @Override
    public void storeInBundle( Bundle bundle ) {
        super.storeInBundle(bundle);
        bundle.put(SACR, sac);
    }
}
