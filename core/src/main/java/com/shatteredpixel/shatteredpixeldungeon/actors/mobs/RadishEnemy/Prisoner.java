package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.LawFragment;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.PrisonerSprite;
import com.watabou.utils.Random;

public class Prisoner extends Mob {
    {
        spriteClass = PrisonerSprite.class;

        HP = HT = 80;
        defenseSkill = 0;

        baseSpeed = 1f;

        EXP = 5;
        maxLvl = 12;

        properties.add(Property.UNDEAD);
        properties.add(Property.JAIL_INHABITANT);

        loot = Random.oneOf(Generator.Category.SEED,Generator.Category.STONE);
        lootChance =0.4f;
    }
    // 恐惧、狂乱和敌意符石仍按通用选敌规则处理。
    public static Char guardTarget(Mob guard, Char normalTarget) {
        if (guard.buff(Terror.class) != null || guard.buff(Dread.class) != null
                || guard.buff(Amok.class) != null || guard.alignment == Alignment.NEUTRAL
                || (normalTarget != null && normalTarget.buff(StoneOfAggression.Aggression.class) != null)) {
            return normalTarget;
        }
        for (Mob mob : Dungeon.level.mobs) {
            if (mob instanceof Prisoner && mob.isAlive() && mob.invisible <= 0
                    && guard.fieldOfView[mob.pos] && mob.alignment != Alignment.NEUTRAL
                    && !(guard.alignment == Alignment.ALLY && mob.alignment == Alignment.ALLY)
                    && !mob.isInvulnerable(guard.getClass()) && !guard.isCharmedBy(mob)) {
                return mob;
            }
        }
        return normalTarget;
    }

    public int damageRoll() {
        return Random.NormalIntRange( 2, 12 );
    }

    @Override
    public int attackSkill( Char target ) {
        return 15;
    }

    @Override
    public int drRoll() {
        return Random.NormalIntRange(1, 4);
    }

    @Override
    public void rollToDropLoot() {
        super.rollToDropLoot();
        // 律法残页 30% 掉落（受等级上限约束）
        if (Dungeon.hero != null && Dungeon.hero.lvl <= maxLvl + 2 && Random.Float() < 0.3f) {
            Dungeon.level.drop(new LawFragment(), pos).sprite.drop();
        }
    }

    @Override
    protected String heroKilledMessage() {
        return Messages.capitalize(Messages.get(Prisoner.class, "kill"));
    }

    @Override
    public Item createLoot() {
        if(super.createLoot() instanceof Plant.Seed){
            int BonusRate = (int)(1f/Random.Float(0.4f,1.0f));
            return super.createLoot().quantity(BonusRate);
        }
        return super.createLoot();
    }
}
