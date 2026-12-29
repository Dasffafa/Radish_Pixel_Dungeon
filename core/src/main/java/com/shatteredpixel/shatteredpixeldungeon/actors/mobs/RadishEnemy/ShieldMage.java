package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Berserk;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionHero;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Fury;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.Endure;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShielding;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfTenacity;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfChallenge;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scythe;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.ShieldMageSprite;
import com.watabou.utils.Random;

import java.util.Collections;
import java.util.Set;

public class ShieldMage extends Mob {
    {
        spriteClass = ShieldMageSprite.class;

        HP = HT = 70;
        defenseSkill = 22;


        EXP = 9;
        maxLvl = 21;

        properties.add(Property.UNDEAD);

        loot = new PotionOfShielding();
        lootChance = 0.15f;
    }

    @Override
    public int attackProc( Char enemy, int damage ) {
        damage = super.attackProc(enemy, damage);
        if(Random.Int(0,4)<1){
            Buff.affect(enemy, Slow.class,2f);
        }
        return damage;
    }


        public int damageRoll() {
        return Random.NormalIntRange( 10, 16 );
    }

    @Override
    public int attackSkill( Char target ) {
        return 30;
    }

    @Override
    public int drRoll() {
        return Random.NormalIntRange(1, 6);
    }

    @Override
    protected String heroKilledMessage() {
        return Messages.capitalize(Messages.get(ShieldMage.class, "kill"));
    }
    private Mob findShieldTarget() {
        if (Dungeon.level == null || fieldOfView == null) return null;
        Mob weakestMob = null;
        for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (!mob.isAlive()
                    || mob.alignment != alignment
                    || mob.shielding() > 0
                    || !fieldOfView[mob.pos]
                    || new Ballistica(pos, mob.pos, Ballistica.MAGIC_BOLT).collisionPos != mob.pos) {
                continue;
            }
            if (weakestMob == null || mob.HP < weakestMob.HP) {
                weakestMob = mob;
            }
        }
        return weakestMob;
    }

    @Override
    protected boolean canAttack( Char enemy ) {
        // 相邻或父类攻击距离；远程仅在存在可套盾的无盾友军时才远程施法，否则靠近肉搏
        return super.canAttack( enemy )
                || (findShieldTarget() != null
                    && new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos == enemy.pos);
    }

    @Override
    protected boolean doAttack(Char enemy ) {
        Mob shieldTarget = findShieldTarget();
        if (Dungeon.level.adjacent( pos, enemy.pos )
                || shieldTarget == null
                || new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos != enemy.pos) {

            return super.doAttack( enemy );

        } else {
            int zapPos = shieldTarget.pos;
            if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
                sprite.zap( zapPos );
                return false;
            } else {
                zap(zapPos);
                return true;
            }
        }
    }
    public void onZapComplete(int cell) {
        zap(cell);
        next();
    }

    private void zap(int cell) {
        spend( 1f );

        Char mob = Actor.findChar(cell);

        // 只给无护盾的同阵营友军套盾，绝不给玩家控制单位或已有护盾目标套盾
        if (mob != null && mob.isAlive() && mob.alignment == alignment && mob.shielding() <= 0) {
            int shield = Math.round(15 * AscensionChallenge.statModifier(this));
            Buff.affect(mob, Barrier.class).setShield(shield);
        }

        Invisibility.dispel(this);
    }
    @Override
    protected boolean act() {
        boolean isAct = super.act();
        return isAct;
    }
}
