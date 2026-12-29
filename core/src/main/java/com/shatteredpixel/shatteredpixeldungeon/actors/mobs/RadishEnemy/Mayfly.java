package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HealingBlocked;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.MayflySprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnakeSprite;
import com.watabou.utils.Random;

public class Mayfly extends Mob {
    {
        spriteClass = MayflySprite.class;

        HP = HT = 8;
        defenseSkill = 4;

        EXP = 2;
        maxLvl = 8;

        baseSpeed = 0.5f;

        flying = true;

        loot = Generator.Category.SEED;
        lootChance = 0.5f;
    }
//    private ArrayList<Emitter> HealingPos;
//    private boolean isAlone = true;


    protected boolean doAttack(Char enemy ) {

        if (Dungeon.level.adjacent( pos, enemy.pos )) {

            return super.doAttack( enemy );

        } else {

            if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
                sprite.zap( pos );
                return false;
            } else {
                zap();
                return true;
            }
        }
    }
    private void zap() {
        spend( 1f );
        Invisibility.dispel(this);
//        if (hit( this, enemy, true )) {
////            enemy.damage( damageRoll(), new MagicMissile());
//            attack(enemy);
//        } else {
//            enemy.sprite.showStatus( CharSprite.NEUTRAL,  enemy.defenseVerb() );
//        }
//        attack(this);
    }
    public void onZapComplete() {
        zap();
        next();
    }

    public int damageRoll() {
        return Random.NormalIntRange( 0, 0 );
    }

    public int HealRoll(){
        return healingRoll(2, 4);
    }

    private int healingRoll(int min, int max) {
        int amount = Random.NormalIntRange(min, max);
        // 收服后的蜉蝣给英雄治疗时仍用原数值。
        return alignment == Alignment.ENEMY ? Math.round(amount * AscensionChallenge.passiveModifier(this)) : amount;
    }

    @Override
    protected boolean act() {
        Buff giantBuff = buff(ChampionEnemy.Giant.class);
        if(giantBuff != null){
            giantBuff.detach();
        }
        boolean isAct = super.act();
//        if(this.HealingPos != null){
//            for (Emitter e : HealingPos){
//                e.on = false;
//            }
//        }
        // deprecated on 2024/07/16
//        for(Mob mob:Dungeon.level.mobs){
//            if(isInRange(mob.pos) && mob != this){
//                isAlone = false;
//            }
//            return isAct;
//        }
//        isAlone = true;
        if(!allyNearby() && HP < HT){
            if (heal(healingRoll(0, 1)) > 0) {
                sprite.emitter().burst(Speck.factory(Speck.HEALING), 1);
            }
        } else if (this.buff(Corruption.class)!=null || this.buff(ScrollOfSirensSong.Enthralled.class)!= null) {
            if (Dungeon.hero != null && !HealingBlocked.isBlocked(Dungeon.hero)) {
                if(isInRange(Dungeon.hero.pos) && fieldOfView[Dungeon.hero.pos]
                        && new Ballistica(pos, Dungeon.hero.pos, Ballistica.MAGIC_BOLT).collisionPos == Dungeon.hero.pos){
                    int healthHalo = HealRoll();
                    Dungeon.hero.heal(healthHalo);
                    Dungeon.hero.sprite.emitter().burst(Speck.factory(Speck.HEALING), healthHalo);
                    showHeal(Dungeon.hero.pos, isAct);
                }
            }
        } else if (state == HUNTING) {
            Mob target = null;
            for (Mob mob : Dungeon.level.mobs) {
                if (mob == this
                        || mob.alignment != alignment
                        || mob.HP <= 0
                        || mob.HP >= mob.HT
                        || HealingBlocked.isBlocked(mob)
                        || !isInRange(mob.pos)
                        || !fieldOfView[mob.pos]
                        || new Ballistica(pos, mob.pos, Ballistica.MAGIC_BOLT).collisionPos != mob.pos) {
                    continue;
                }
                if (target == null || mob.HP < target.HP) {
                    target = mob;
                }
            }

            if (target != null) {
                int healthHalo = HealRoll();
                target.heal(healthHalo);
                target.sprite.emitter().burst(Speck.factory(Speck.HEALING), healthHalo);
                showHeal(target.pos, isAct);
            }
        }

        return isAct;
    }

    // 治疗附带在本次行动上。保留攻击或清障正在等待的动画回调，治疗飞弹不再结算回合。
    private void showHeal(int cell, boolean actionDone) {
        CharSprite source = sprite;
        if (source == null || !source.visible || source.parent == null) return;
        boolean snake = source instanceof SnakeSprite;
        if (actionDone && snake) {
            // 蛇咬会自动为无回调的施法补一次攻击，显式指定它只播放飞弹。
            source.zap(cell, () -> {
                if (source.parent != null) {
                    MagicMissile.boltFromChar(source.parent, MagicMissile.FOLIAGE, source, cell, null);
                }
            });
            return;
        }
        if (actionDone) source.zap(cell, null);
        else source.turnTo(pos, cell);
        MagicMissile.boltFromChar(source.parent, snake ? MagicMissile.FOLIAGE : MagicMissile.BLOOD_CONE,
                source, cell, null);
    }

    @Override
    public int attackSkill( Char target ) {
        return 8;
    }


//    @Override
//    public float speed() {
//        if(isAlone)
//            return super.speed() * 0.5f;
//        else
//            return super.speed();
//    }
    @Override
    protected boolean getCloser( int target ) {
        if (state == HUNTING && Dungeon.level.distance(pos,enemy.pos)<=2) {
            return enemySeen && getFurther( target );
        } else {
            return super.getCloser( target );
        }
    }

    @Override
    public void aggro(Char ch) {
        if (ch == null || fieldOfView == null || fieldOfView[ch.pos]) {
            super.aggro(ch);
        }
    }

    @Override
    protected boolean canAttack( Char enemy ) {
//        for(Mob mob:Dungeon.level.mobs){
//            if(isInRange(mob.pos) && mob != this){
//                isAlone = false;
//                break;
//            }
//            isAlone = true;
//        }
        Ballistica attack = new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT);
        return allyNearby() && isInRange(enemy.pos) && attack.collisionPos == enemy.pos && !Dungeon.level.adjacent(pos,enemy.pos);
    }

    private boolean allyNearby() {
        for (Mob mob : Dungeon.level.mobs) {
            if (mob != this && isInRange(mob.pos)
                    && mob.alignment == alignment
                    && fieldOfView[mob.pos]
                    && new Ballistica(pos, mob.pos, Ballistica.MAGIC_BOLT).collisionPos == mob.pos) {
                return true;
            }
        }
        return false;
    }

    public int attackProc( Char enemy, int damage ) {
//        if(this.HealingPos != null){
//            for (Emitter e : HealingPos){
//                e.on = false;
//            }
//        }
//        HealingPos = new ArrayList<Emitter>();
//        for (int i = 0; i < Dungeon.level.length(); i++){
//            if (!Dungeon.level.solid[i] && Dungeon.level.distance(pos,i) <= 3) {
//                Emitter e = CellEmitter.get(i);
////                e.pour(LeafParticle.LEVEL_SPECIFIC, 1f);
//                HealingPos.add(e);
//            }
//        }
        return damage;
    }
    @Override
    public int drRoll() {
        return Random.NormalIntRange(0, 2);
    }

    private boolean isInRange(int pos){
        return Dungeon.level.distance(this.pos,pos)<=3;
    }

    @Override
    public void die( Object cause ) {
        super.die( cause );
//        if(this.HealingPos != null){
//            for (Emitter e : HealingPos){
//                e.on = false;
//            }
//        }
    }
}
