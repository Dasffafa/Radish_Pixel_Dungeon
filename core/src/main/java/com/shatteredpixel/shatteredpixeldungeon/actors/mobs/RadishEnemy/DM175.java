package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.DM175_Sprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class DM175 extends Mob {

    private boolean onlyShield = false;

    {
        spriteClass = DM175_Sprite.class;

        HP = HT = 20;
        defenseSkill = 14;
        HUNTING = new Hunting();

        EXP = 7;
        maxLvl = 17;

        properties.add(Property.INORGANIC);
        properties.add(Property.HEADLESS);

        loot = Generator.Category.SCROLL;
        lootChance = 0.1f;
    }


    public int damageRoll() {
        return Random.NormalIntRange( 4, 15 );
    }

    @Override
    public int attackSkill( Char target ) {
        return 16;
    }

    @Override
    public int drRoll() {
        return Random.NormalIntRange(1, 6);
    }

    @Override
    public void die( Object cause ) {
        super.die( cause );
    }
    @Override
    protected String heroKilledMessage() {
        return Messages.capitalize(Messages.get(DM175.class, "kill"));
    }

    private static final String STRING = "first";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(STRING, onlyShield);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        onlyShield = bundle.getBoolean(STRING);
    }

    private class Hunting extends Mob.Hunting {
        @Override
        public boolean act(boolean enemyInFOV, boolean justAlerted) {
            // 使用本回合的追猎目标和机械自身的视野，玩家单方面看见它不会触发。
            if (!onlyShield && enemyInFOV && !isCharmedBy(enemy)) {
                int shield = Math.round(60 * AscensionChallenge.statModifier(DM175.this));
                Buff.affect(DM175.this, Barrier.class).setShield(shield);
                onlyShield = true;
            }
            return super.act(enemyInFOV, justAlerted);
        }
    }
}
