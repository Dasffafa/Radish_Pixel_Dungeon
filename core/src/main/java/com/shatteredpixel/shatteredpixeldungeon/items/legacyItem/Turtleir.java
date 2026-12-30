package com.shatteredpixel.shatteredpixeldungeon.items.legacyItem;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.damage.IncomingDamageModifier;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.utils.LegacyItemArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

// 玄冥
// DoggingDog on 20250517
public class Turtleir extends LegacyItemArmor {
    {
        image = ItemSpriteSheet.TURTLEIR;
    }

    public Turtleir() {
        super(1);
    }

    @Override
    public int DRMax(int lvl){
        return 10 + Math.max(2 * lvl + augment.defenseFactor(5 * lvl), 5 * lvl);
    }

    @Override
    public int DRMin(int lvl, MeleeWeapon weapon, int weaponLevel){
        return 6 + 2 * lvl;
    }

    @Override
    protected ArmorBuff buff( ) {
        return new Turtleir.Mass_Energy();
    }

    @Override
    public int proc(Char attacker, Char defender, int damage ) {
        if (!(buff instanceof Mass_Energy)) return super.proc(attacker, defender, damage);
        int dmg = Math.max(0,damage-Dungeon.hero.drRoll());
        dmg = Math.max(0, (int) (dmg * ((Mass_Energy) buff).rawMultiply(dmg, null)));
        if (dmg != 0) {
            ((Mass_Energy) buff).add(Mass_Energy.DURATION);
        } else if (((Mass_Energy)buff).getLvl() != 0) {

            int pos = Dungeon.hero.pos;
            WandOfBlastWave.BlastWave.blast(pos);
            Sample.INSTANCE.play(Assets.Sounds.BLAST);
            Dungeon.observe();
            for (int i  : PathFinder.NEIGNBOURS24){
                Char ch = Actor.findChar(pos + i);
                if (ch != null && ch != Dungeon.hero){
                    ch.damage(DamageInfo.of(((Mass_Energy) buff).blastDamage(), DamageType.MAGICAL, attacker, this));
                }
            }
            ((Mass_Energy) buff).clr();
        }
        return super.proc(attacker,defender,damage);
    }

    @Override
    public float speedFactor( Char owner, float speed ){
        if(buff instanceof Mass_Energy){
            return super.speedFactor(owner,speed) * ((Mass_Energy) buff).slowRate();
        }
        return super.speedFactor(owner,speed);
    }


    private static final String ENERGY_LEVEL = "Energy_Lvl";
    private int pressure;

    @Override
    protected void storeEffect(Bundle bundle) {
        bundle.put(ENERGY_LEVEL, pressure);
    }

    @Override
    protected void restoreEffect(Bundle bundle) {
        pressure = bundle.getInt(ENERGY_LEVEL);
    }

    public class Mass_Energy extends ArmorBuff implements IncomingDamageModifier {
        {
            type = buffType.POSITIVE;
            announced = true;
        }
        public static final int DURATION = 1;

        @Override
        public String icon() {
            return BuffIndicator.ARMOR;
        }


        @Override
        public String desc() {
            return Messages.get(this, "desc", pressure);
        }

        @Override
        public String iconTextDisplay() {
            return pressure +"/8";
        }

        public float slowRate(){
            return 1f - pressure * 0.1f;
        }

        public int getLvl(){
            return pressure;
        }

        @Override
        public float rawMultiply(int dmg, DamageInfo info){
            return 1f - pressure * 0.15f;
        }

        public void add(int Lv){
            pressure = Math.min(8, pressure + Lv);
        }

        public void clr(){
            pressure = 0;
        }

        public int blastDamage(){
            return (Dungeon.ruleDepth()/5 + 1) * pressure * 3;
        }

        @Override
        public void detach() {
            clr();
            super.detach();
        }

    }

}
