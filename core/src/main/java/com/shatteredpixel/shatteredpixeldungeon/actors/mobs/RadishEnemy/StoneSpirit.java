package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Berserk;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionHero;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Fury;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.Endure;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfTenacity;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfChallenge;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scythe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.StoneSpiritSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class StoneSpirit extends Mob {
    {
        spriteClass = StoneSpiritSprite.class;

        HP = HT = 120;
        defenseSkill = 5;


        EXP = 9;
        maxLvl = 19;

        properties.add(Property.INORGANIC);

        loot = new ThrowingStone().quantity(Random.Int(1,5));
        lootChance = 1f;
    }

    private boolean isNoticed = false;

    private static final String ANNOUNCED = "boost_announced";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(ANNOUNCED, isNoticed);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        isNoticed = bundle.getBoolean(ANNOUNCED);
    }


    private boolean isStandingOnPure() {
        return state != SLEEPING && Dungeon.level != null && Dungeon.level.map[pos] == Terrain.EMPTY;
    }

    public int damageRoll() {
        return isStandingOnPure() ? Random.NormalIntRange(10, 25) : Random.NormalIntRange(4, 8);
    }
    @Override
    public int drRoll() {
        return isStandingOnPure() ? Random.NormalIntRange(5, 10) : Random.NormalIntRange(0, 5);
    }

    @Override
    public int attackSkill( Char target ) {
        return 25;
    }

    @Override
    public void die( Object cause ) {
        super.die( cause );
    }
    @Override
    protected String heroKilledMessage() {
        return Messages.capitalize(Messages.get(StoneSpirit.class, "kill"));
    }
    @Override
    protected boolean act() {
        if (isStandingOnPure()) {
            if (Dungeon.hero != null && fieldOfView != null
                    && fieldOfView[Dungeon.hero.pos] && !isNoticed) {
                GLog.n('\n' + Messages.get(this, "boost"));
                isNoticed = true;
            }
        }
        return super.act();
    }
}
