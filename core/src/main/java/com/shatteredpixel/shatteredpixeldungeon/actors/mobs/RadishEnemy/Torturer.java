package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.LawFragment;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.TorturerSprite;
import com.watabou.utils.Random;

public class Torturer extends Mob {
    {
        spriteClass = TorturerSprite.class;

        HP = HT = 40;
        defenseSkill = 5;

        baseSpeed = 1f;

        EXP = 5;
        maxLvl = 12;

        properties.add(Property.UNDEAD);
        properties.add(Property.JAIL_INHABITANT);

        loot = Gold.class;
        lootChance = 0.5f;
    }
    public int damageRoll() {
        return Random.NormalIntRange( 5, 5 );
    }

    @Override
    public int attackSkill( Char target ) {
        return 12;
    }

    @Override
    public int drRoll() {
        return Random.NormalIntRange(2, 2);
    }

    @Override
    public void die( Object cause ) {
        // 律法残页 20% 掉落
        if(Random.Float() < 0.2f){
            Dungeon.level.drop(new LawFragment(), pos).sprite.drop();
        }
        super.die( cause );
    }
    @Override
    protected String heroKilledMessage() {
        return Messages.capitalize(Messages.get(Torturer.class, "kill"));
    }
    @Override
    public Item createLoot() {
        return super.createLoot().quantity(Random.Int(100,200));
    }

    @Override
    protected Char chooseEnemy() {
        return Prisoner.guardTarget(this, super.chooseEnemy());
    }

    @Override
    protected boolean canAttack(Char enemy) {
        return super.canAttack(enemy) || (Dungeon.level.distance(pos, enemy.pos) == 2
                && new Ballistica(pos, enemy.pos, Ballistica.PROJECTILE).collisionPos == enemy.pos);
    }
}
