package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Rlyeh;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MakeshiftSlingshot;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.GoblinSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class Goblin extends Mob {
    {
        spriteClass = GoblinSprite.class;

        HP = HT = 20;
        defenseSkill = 4;

        EXP = 5;
        maxLvl = 10;

        loot = Generator.Category.MIS_T2;
        lootChance = 0.1f;
    }

    private static final String STONEREMAIN	= "StoneRemain";
    public Goblin(){
        super();
        StoneRemain = 2;
    }
    @Override
    public void storeInBundle( Bundle bundle ) {
        super.storeInBundle( bundle );
        bundle.put( STONEREMAIN, StoneRemain );
    }

    @Override
    public void restoreFromBundle( Bundle bundle ) {
        super.restoreFromBundle( bundle );
        StoneRemain = bundle.getInt(STONEREMAIN);
    }

    private int StoneRemain;

    @Override
    protected boolean canAttack( Char enemy ) {
        // 相邻、挑战装备的武器距离、精英（索敌 / 巨型）的额外攻击距离都由父类判定，
        // 不调父类的话石头丢完后的索敌精英只能贴身打
        return super.canAttack( enemy ) || canThrowAt( enemy );
    }

    // 能否向目标投掷：直接由存档里的剩余数量推出，读档后不会凭空多丢一次
    protected boolean canThrowAt( Char enemy ) {
        return StoneRemain > 0
                && new Ballistica( pos, enemy.pos, Ballistica.PROJECTILE).collisionPos == enemy.pos;
    }

    @Override
    protected boolean doAttack(Char enemy ) {

        if (Dungeon.level.adjacent( pos, enemy.pos ) || !canThrowAt( enemy )) {

            // 相邻，或没法投掷但仍在攻击距离内（精英的隔空攻击）：走父类近战流程
            return super.doAttack( enemy );

        } else{
            StoneRemain --;
            if (sprite != null && sprite.parent != null && (sprite.visible || (enemy.sprite != null && enemy.sprite.visible))) {
                // 回合由 GoblinSprite.zap 的投掷物落地回调 onZapComplete() 里的 next() 结束
                sprite.zap( enemy.pos );
                return false;
            } else {
                zap();
                return true;
            }
        }
    }

    protected boolean projectileHit(Char target, MissileWeapon projectile) {
        // 石块和骑手的投矛都是物理投掷，使用普通命中倍率，允许凝神招架。
        boolean hit = hit(this, target, false);
        if ((sprite != null && sprite.visible) || (target.sprite != null && target.sprite.visible)) {
            if (hit) projectile.hitSound(1f);
            else Sample.INSTANCE.play(Assets.Sounds.MISS);
        }
        if (!hit && target.sprite != null) target.sprite.showStatus(CharSprite.NEUTRAL, target.defenseVerb());
        return hit;
    }

    private void zap() {
        spend(1f);
        Invisibility.dispel(this);
        if (enemy == null || !enemy.isAlive()) return;
        ThrowingStone stone = new ThrowingStone();
        if (projectileHit(enemy, stone)) {
            DamageInfo stoneDmg = AttackBundle.build(this, enemy, Random.NormalIntRange(2, 4), false, 1f, 1f, 0f);
            stoneDmg.setSource(stone);
            if (Rlyeh.reflect(this, enemy, stoneDmg.getDamage())) return;
            AttackBundle.foldPostProcessing(this, enemy, stoneDmg);
            if (!enemy.isAlive()) {
                return;
            }
            enemy.damage(stoneDmg);

            if (!enemy.isAlive() && enemy == Dungeon.hero) {
                Dungeon.fail(getClass());
                GLog.n(Messages.get(this, "rock_punk_kill"));
            }
        } else {
            Dungeon.level.drop(stone, enemy.pos).sprite.drop();
        }
    }


    public void onZapComplete() {
        zap();
        next();
    }

    public int damageRoll() {
        return Random.NormalIntRange( 2, 3 );
    }

    @Override
    public int attackSkill( Char target ) {
        return 14;
    }

    @Override
    public int drRoll() {
        return Random.NormalIntRange(1, 3);
    }

    @Override
    public void die( Object cause ) {
        // 简易投石索 10% 掉落
        if(Random.Float() < 0.1f){
            Dungeon.level.drop(new MakeshiftSlingshot(), pos).sprite.drop();
        }
        // Random drop
        if(Random.Float(0,10)<5) loot=Generator.Category.MIS_T3;
        super.die( cause );
    }

    @Override
    public String journalDesc() {
        return super.description();
    }

    @Override
    public String description() {
        return super.description() + (StoneRemain > 0 ? "\n\n" + Messages.get(this, "stone_remain") : "");
    }
    @Override
    protected String heroKilledMessage() {
        return Messages.capitalize(Messages.get(Goblin.class, "rankings_desc"));
    }
}
