package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hex;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class RatArmor extends Armor{
    int debuffCount=0;
    {
        image = ItemSpriteSheet.ARMOR_RAT;
    }

    public RatArmor() {
        super( 2 );
    }
    @Override
    protected ArmorBuff buff( ) {
        return new Plague();
    }
    @Override
    public int DRMax(int lvl){
        return 2 * (3 + lvl) + augment.defenseFactor(lvl);
    }
    @Override
    public int DRMin(int lvl, MeleeWeapon weapon, int weaponLevel){
        return lvl + 1;
    }
    private static final String DEBUFF_COUNT       = "debuff_count";

    @Override
    protected void storeEffect( Bundle bundle ) {
        bundle.put(DEBUFF_COUNT,debuffCount);
    }

    @Override
    protected void restoreEffect( Bundle bundle ) {
        if (bundle.contains(DEBUFF_COUNT))
            debuffCount = bundle.getInt(DEBUFF_COUNT);
        else
            debuffCount =0;
    }
    public class Plague extends ArmorBuff {

        @Override
        public boolean act() {
            spend( TICK);
            debuffCount++;
            if (debuffCount>=30) {
                switch (Random.Int(5)) {
                    case 0:
                    default:
                        Buff.affect(target, Hex.class, 2f);
                        break;
                    case 1:
                        Vertigo vertigo = Buff.affect(target, Vertigo.class, 2f);
                        if (target == Dungeon.hero && target.buff(Vertigo.class) == vertigo) {
                            GLog.w(Messages.get(RatArmor.class, "vertigo"));
                        }
                        break;
                    case 2:
                        Buff.affect(target, Weakness.class, 2f);
                        break;
                    case 3:
                        Buff.affect(target, Vulnerable.class, 2f);
                        break;
                    case 4:
                        Buff.affect(target, Poison.class).set(2f);
                        break;
                }
                debuffCount-=30;
            }
            return true;
        }
    }
}
