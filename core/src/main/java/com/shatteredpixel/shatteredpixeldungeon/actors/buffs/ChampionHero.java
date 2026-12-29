/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2024 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.IncomingDamageModifier;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.EliteBadge;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wayward;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.BArray;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.HashSet;

public abstract class ChampionHero extends Buff implements IncomingDamageModifier {

    {
        type = buffType.POSITIVE;
    }

    protected int color;
    protected float left;
    private static final String LEFT	= "left";
    @Override
    public boolean act() {
        spend(TICK);
        left -= TICK;
        if (left <= 0){
            detach();
        }
        return true;
    }
    @Override
    public void storeInBundle( Bundle bundle ) {
        super.storeInBundle( bundle );
        bundle.put( LEFT, left );

    }

    @Override
    public void restoreFromBundle( Bundle bundle ) {
        super.restoreFromBundle( bundle );
        left = bundle.getFloat( LEFT );
    }

    public void set( float duration ) {
        this.left = duration;
    }


    @Override
    public String icon() {
        return BuffIndicator.CORRUPT;
    }

    @Override
    public void tintIcon(Image icon) {
        icon.hardlight(color);
    }

    @Override
    public void fx(boolean on) {
        if (on) target.sprite.aura( color );
        else target.sprite.clearAura();
    }

    public void onAttackProc(Char enemy ){

    }

    @Override
    public String desc() {
        return Messages.get(this, "desc",dispTurns(left));
    }
    public boolean canAttackWithExtraReach( Char enemy ){
        return false;
    }

    public float meleeDamageFactor(){
        return 1f;
    }

    @Override
    public void modifyOutgoingAttackDamage(Char attacker, Char defender, DamageInfo info) {
        info.addDirectMultModifier(meleeDamageFactor(), "champion hero", this);
    }

    public float damageTakenFactor(){
        return 1f;
    }

    @Override
    public float finalMultiply(int dmg, DamageInfo info) {
        return damageTakenFactor();
    }

    public float evasionAndAccuracyFactor(){
        return 1f;
    }

    public float speedFactor(){return 1f;}
    // 证章与图鉴都按当前语言查找文本，切换语言时不复用旧译名。
    private static Class<? extends ChampionHero> eliteClass(int index) {
        switch (index) {
            case 1: return Projecting.class;
            case 2: return AntiMagic.class;
            case 3: return Giant.class;
            case 4: return Blessed.class;
            case 5: return Growing.class;
            case 6: return BattleRector.class;
            default: return Blazing.class;
        }
    }

    public static String eliteName(int index) {
        return Messages.get(eliteClass(index), "name");
    }

    public static String eliteDescription(int index) {
        return Messages.get(eliteClass(index), "descforshow");
    }

    public static void rollForElite(Hero hero,float dur){
        getElite(hero, Random.Int(6),dur);
    }
    public static void getElite(Hero hero, int el, float dur, Item s){
        if (el!=5){
            getElite(hero,el,dur);
        }else {
            Buff.affect(hero,Growing.class).set(dur);
            Growing g=hero.buff(Growing.class);
            g.control(s);
        }
    }
    public static void getElite(Hero hero,int el,float dur){
        Buff.affect(hero, eliteClass(el)).set(dur);
    }

    public static class Blazing extends ChampionHero {

        {
            color = 0xFF8800;
        }

        @Override
        public void onAttackProc(Char enemy) {
            Buff.affect(enemy, Burning.class).reigniteFrom(enemy, target);
        }

        @Override
        public float meleeDamageFactor() {
            return 1.25f;
        }

        {
            immunities.add(Burning.class); typeImmunities.add(DamageType.BURNING_STATUS);
        }
    }

    public static class BattleRector extends ChampionHero {

        {
            color = 0x00EEEE;
        }

        @Override
        public String icon() {
            return BuffIndicator.AMULET;
        }

        @Override
        public float meleeDamageFactor() {
            return 1.25f;
        }
        @Override
        public float damageTakenFactor() {
            return 0.75f;
        }
    }

    public static class Projecting extends ChampionHero {

        {
            color = 0x8800FF;
        }

        @Override
        public float meleeDamageFactor() {
            return 1.25f;
        }

        @Override
        public boolean canAttackWithExtraReach( Char hero ) {
            return target.fieldOfView[hero.pos]; //if it can see it, it can attack it.
        }
    }
        //TODO
    public static class AntiMagic extends ChampionHero {

        {
            color = 0x00FF00;
        }
            public static final HashSet<Class> MY_ANTI_MAGIC=new HashSet<>();
        static {
            MY_ANTI_MAGIC.addAll(com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.RESISTS);
            MY_ANTI_MAGIC.add(Slow.class);
            MY_ANTI_MAGIC.add(Drowsy.class);
            MY_ANTI_MAGIC.add(Wayward.WaywardBuff.class);
        }
            @Override
            public boolean attachTo(Char target) {
            for (Buff b:target.buffs()){
                //集合里放的是状态的类，要拿类去比；拿状态实例去比永远不相等，已有的负面状态一个也清不掉
                if (MY_ANTI_MAGIC.contains(b.getClass())){
                    b.detach();
                }
            }
                return super.attachTo(target);
            }
        @Override
        public float damageTakenFactor() {
            return 0.75f;
        }

        {
            immunities.addAll(MY_ANTI_MAGIC);
        }

    }
    //TODO
    //Also makes target large, see Char.properties()
    public static class Giant extends ChampionHero {

        {
            color = 0x0088FF;
        }

        @Override
        public float damageTakenFactor() {
            return 0.25f;
        }
        @Override
        public float speedFactor(){
            if (Dungeon.level.openSpace[target.pos]) return 1f;
            return 0.5f;
        }
        @Override
        public boolean canAttackWithExtraReach(Char enemy) {
            boolean[] passable = BArray.not(Dungeon.level.solid, null);
            for (Char ch : Actor.chars()) {
                //our own tile is always passable
                passable[ch.pos] = ch == target;
            }

            PathFinder.buildDistanceMap(enemy.pos, passable, 2);

            return PathFinder.distance[target.pos] <= 2;
        }
    }

    public static class Blessed extends ChampionHero {

        {
            color = 0xFFFF00;
        }

        @Override
        public float evasionAndAccuracyFactor() {
            return 3f;
        }
    }

    public static class Growing extends ChampionHero {

        {
            color = 0xFF0000;
        }

        public float multiplier = 1.19f;
        private EliteBadge source;
        private String sourceKey;
        private int count;

        public void control(Item item) {
            source = item instanceof EliteBadge ? (EliteBadge) item : null;
            sourceKey = source == null ? null : source.growthKey();
            if (source != null) multiplier = source.growing_mul;
        }

        @Override
        public boolean act() {
            count++;
            if (count>=3) {
                multiplier += 0.01f;
                count-=3;
            }
            return super.act();
        }
        @Override
        public void detach() {
            // 旧档或神明附体的成长没有来源标记，不能推断为身上的任意证章。
            if (source == null && sourceKey != null && target instanceof Hero) {
                for (Item item : ((Hero) target).belongings) {
                    if (item instanceof EliteBadge && ((EliteBadge) item).startedGrowth(sourceKey)) {
                        source = (EliteBadge) item;
                        break;
                    }
                }
            }
            if (source != null) source.record_growing(multiplier);
            super.detach();
        }

        @Override
        public float meleeDamageFactor() {
            return multiplier;
        }

        @Override
        public float damageTakenFactor() {
            return 1f/multiplier;
        }

        @Override
        public float evasionAndAccuracyFactor() {
            return multiplier;
        }

        @Override
        public String desc() {
            return Messages.get(this, "desc", Math.round(100*(multiplier-1)), (int)(100*(1 - 1f/multiplier)),dispTurns(left));
        }

        private static final String MULTIPLIER = "hero_multiplier";
        private static final String GROWTH_TURNS = "growth_turns";
        private static final String SOURCE_KEY = "growth_source";

        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put(MULTIPLIER, multiplier);
            bundle.put(GROWTH_TURNS, count);
            if (sourceKey != null) bundle.put(SOURCE_KEY, sourceKey);
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            if (bundle.contains(MULTIPLIER)) multiplier = bundle.getFloat(MULTIPLIER);
            count = bundle.getInt(GROWTH_TURNS);
            sourceKey = bundle.contains(SOURCE_KEY) ? bundle.getString(SOURCE_KEY) : null;
        }
    }

}
