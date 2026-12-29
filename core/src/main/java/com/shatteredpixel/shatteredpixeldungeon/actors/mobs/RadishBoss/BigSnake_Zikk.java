package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ToxicImbue;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.PoisonParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.SkeletonKey;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfToxicEssence;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ZikkSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class BigSnake_Zikk extends Mob {

    private boolean LastHP = false;

    {
        spriteClass = ZikkSprite.class;
        HT = HP = 80;
        defenseSkill = 10;
        EXP = 10;

        properties.add(Property.BOSS);
        properties.add(Property.DEMONIC);
        properties.add(Property.ACIDIC);
    }

    @Override
    public int attackProc( Char enemy, int damage ) {
        Buff.affect(enemy, Poison.class).extend(2);
        return super.attackProc(enemy, damage);
    }

    @Override
    public boolean act() {
        boolean bleeding = (HP*2 <= HT);
        if(bleeding && !LastHP){
            Buff.affect(this, ToxicImbue.class).set(ToxicImbue.DURATION);
            sprite.emitter().burst(PoisonParticle.SPLASH, 10);
            GLog.n(Messages.get(this,"poison"));
            LastHP = true;
        }

        return super.act();
    }

    @Override
    public void die( Object cause ) {

        super.die( cause );

        Dungeon.level.unseal();

        GameScene.bossSlain();
        Dungeon.level.drop( new SkeletonKey( Dungeon.depth ), pos ).sprite.drop();
        Dungeon.level.drop( new PotionOfToxicGas(), pos ).sprite.drop();

        if(Random.Float()<0.25f){
            Dungeon.level.drop( new ElixirOfToxicEssence(), pos ).sprite.drop();
        }

        if (Dungeon.level instanceof SewerBossLevel) Badges.validateBossSlain();
        Statistics.bossScores[0] += 1000;

        yell( Messages.get(this, "defeated") );
    }

    @Override
    public void notice() {
        super.notice();
        if (!BossHealthBar.isAssigned()) {
            BossHealthBar.assignBoss(this);
            Dungeon.level.seal();
            yell(Messages.get(this, "notice"));
            for (Char ch : Actor.chars()){
                if (ch instanceof DriedRose.GhostHero){
                    ((DriedRose.GhostHero) ch).sayBoss();
                }
            }
        }
    }

    public static class PoisonBolt{}

    private void zap() {
        spend( 1f );

        if(enemy == null){
            return;
        }

        if (hit( this, enemy, true )) {
            int dmg = 0;
            enemy.damage(DamageInfo.of(dmg, DamageType.POISON, this, new PoisonBolt()));
            Buff.affect(enemy, Poison.class).extend(4);
        } else {
            enemy.sprite.showStatus( CharSprite.NEUTRAL,  enemy.defenseVerb() );
        }

        if (enemy == Dungeon.hero && !enemy.isAlive()) {
            Dungeon.fail( getClass() );
            GLog.n( Messages.capitalize(Messages.get(Char.class, "kill", name())) );
        }
    }

    public void onZapComplete() {
        zap();
        next();
    }

    @Override
    protected boolean canAttack(Char enemy) {
        if (enemy == null || enemy.buff(Poison.class) != null) return false;
        // 三格时精灵固定播放喷毒，不能让精英或武器的额外距离绕过弹道检查。
        if (Dungeon.level.distance(pos, enemy.pos) == 3) {
            return new Ballistica(pos, enemy.pos, Ballistica.PROJECTILE).collisionPos == enemy.pos;
        }
        return super.canAttack(enemy);
    }

    @Override
    public void damage(DamageInfo info) {
        if (!BossHealthBar.isAssigned()){
            BossHealthBar.assignBoss( this );
            Dungeon.level.seal();
        }
        super.damage(info);
        LockedFloor lock = Dungeon.hero.buff(LockedFloor.class);
        if (lock != null && !isImmune(info.getSource().getClass()) && !isInvulnerable(info.getSource().getClass())){
            if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES))   lock.addTime(info.getDamage());
            else                                                    lock.addTime(info.getDamage()*1.5f);
        }
    }

    @Override
    protected boolean getCloser(int target) {
        if (state == HUNTING) {
            if (enemy != null && enemy.buff(Poison.class) != null) {
                return getFurther(target);
            } else if (enemy != null && enemy.buff(Poison.class) == null) {
                return super.getCloser(target);
            }
            return super.getCloser(target);
        } else {
            return super.getCloser(target);
        }
    }

    @Override
    protected boolean doAttack(Char enemy) {
        if (Dungeon.level.distance(pos, enemy.pos) == 3
                && !(sprite != null && (sprite.visible || enemy.sprite.visible))) {
            // 双方不可见时没有动画回调，仍要结算毒液，不能走父类的近战。
            zap();
            return true;
        }
        return super.doAttack(enemy);
    }

    @Override
    public int damageRoll() {
        return Char.combatRoll( 2, 6 );
    }

    @Override
    public int drRoll() {
        return super.drRoll() + Char.combatRoll(1, 2);
    }

    @Override
    public int attackSkill( Char target ) {
        return 10;
    }

    private final String LASTHP = "lasthp";

    @Override
    public void storeInBundle( Bundle bundle ) {
        super.storeInBundle( bundle );
        bundle.put(LASTHP , LastHP );
    }

    @Override
    public void restoreFromBundle( Bundle bundle ) {
        super.restoreFromBundle( bundle );
        // 旧存档写入了原来的五级上限，保留特殊场景单独设置的零上限。
        if (maxLvl == 5) maxLvl = Hero.MAX_LEVEL - 1;
        if (state != SLEEPING) BossHealthBar.assignBoss(this);
        if ((HP*2 <= HT)) BossHealthBar.bleed(true);
        LastHP = bundle.getBoolean( LASTHP );
    }

}
