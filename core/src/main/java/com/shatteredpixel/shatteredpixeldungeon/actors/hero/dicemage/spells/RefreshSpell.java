package com.shatteredpixel.shatteredpixeldungeon.actors.hero.dicemage.spells;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicPoint;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.dicemage.DiceMageSpell;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

/**
 * 更新（紧急学派 L2）：至多恢复至40点，每次施法后上限降低2点。
 */
public class RefreshSpell extends DiceMageSpell {

    private static final float COOLDOWN = 250f;

    @Override
    public String desc() {
        MagicPoint mp = MagicPoint.inst();
        if (mp == null) return super.desc();
        return super.desc() + "\n\n" + (mp.refreshValue() > 0
                ? Messages.get(this, "limit", mp.refreshValue()) : Messages.get(this, "exhausted"));
    }

    @Override
    public Talent school() {
        return Talent.SCHOOL_EMERGENCY;
    }

    @Override
    public int level() {
        return 2;
    }

    @Override
    public int mpCost() {
        return 1;
    }
    @Override
    public String sndImageName() {
        return "renew";
    }



    @Override
    protected boolean requiresHealing() {
        return true;
    }

    @Override
    protected void onCast(Hero hero) {
        MagicPoint mp = hero.buff(MagicPoint.class);
        if (mp == null) return;
        int refreshValue = mp.refreshValue();
        if (refreshValue <= 0) {
            GLog.w(Messages.get(this, "exhausted"));
            return;
        }
        if (!spendMagic(hero)) return;

        // 只补到指定值，不降低当前生命。
        int healed = hero.heal(refreshValue - hero.HP, false);
        mp.decayRefreshValue();
        startCooldown(hero, COOLDOWN);
        if (healed > 0) {
            CellEmitter.center(hero.pos).start(Speck.factory(Speck.HEALING), 0.12f, 3);
        } else {
            GLog.i(Messages.get(this, "no_heal", mp.refreshValue()));
        }
        hero.spendAndNext(1f);
    }
}
