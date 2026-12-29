package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Berserk;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionHero;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Fury;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.Endure;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.BonePile;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.SummonElemental;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PrisonArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfTenacity;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfChallenge;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BoneClaw;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scythe;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.NecromancerSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.ClusteredSkeletonSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class ClusteredSkeleton extends Mob implements Mob.MovingWarning {
    {
        spriteClass = ClusteredSkeletonSprite.class;

        HP = HT = 100;
        defenseSkill = 10;


        EXP = 7;
        maxLvl = 17;

        properties.add(Property.UNDEAD);
        properties.add(Property.INORGANIC);

        loot = new BoneClaw();
        lootChance = 0.25f;
    }

    private boolean isDead = false;

    //和原版 Brute 的 hasRaged 一样要存：否则倒计时期间读档会被当成第一次濒死，护盾重置、预警再弹一遍
    private static final String IS_DEAD = "is_dead";
    private static final String SUMMONED_ALLY = "summoned_ally";

    @Override
    public void storeInBundle( Bundle bundle ) {
        super.storeInBundle( bundle );
        bundle.put( IS_DEAD, isDead );
        // 手术复活只设置阵营，没有可随存档恢复的转化状态。
        if (alignment == Alignment.ALLY && buffs(AllyBuff.class).isEmpty()) bundle.put(SUMMONED_ALLY, true);
    }

    @Override
    public void restoreFromBundle( Bundle bundle ) {
        super.restoreFromBundle( bundle );
        //旧存档没有这个键，保持默认值
        if (bundle.contains( IS_DEAD )) isDead = bundle.getBoolean( IS_DEAD );
        if (bundle.getBoolean(SUMMONED_ALLY)) alignment = Alignment.ALLY;
    }


    @Override
    public float attackDelay() {
        return super.attackDelay() * 1.5f;
    }

    public int damageRoll() {
        return Random.NormalIntRange( 20, 35 );
    }

    @Override
    public int attackSkill( Char target ) {
        return 35;
    }

    @Override
    public int drRoll() {
        return Random.NormalIntRange(2, 6);
    }

    @Override
    protected String heroKilledMessage() {
        return Messages.capitalize(Messages.get(ClusteredSkeleton.class, "kill"));
    }

    @Override
    public Item createLoot() {
        Dungeon.LimitedDrops.CLUSTERED_SKELETON_WEP.count++;
        loot = Random.oneOf(new BoneClaw());
        if(super.createLoot() instanceof Weapon)
            super.createLoot().getCurse(true);
        return super.createLoot();
    }
    @Override
    public float lootChance() {
        return super.lootChance() / (1 + Dungeon.LimitedDrops.CLUSTERED_SKELETON_WEP.count);
    }
    @Override
    public synchronized boolean isAlive() {
        if (super.isAlive()){
            return true;
        } else {
            if (!isDead){
                triggerDeathClock();
            }
            return !buffs(ClusteredSkeleton.DeathClock.class).isEmpty();
        }
    }
    protected void triggerDeathClock(){
        Buff.affect(this, ClusteredSkeleton.DeathClock.class).setShield(20);
        state = PASSIVE;
        spend( TICK );
        isDead = true;

        refreshWarning();
        if (Dungeon.level.heroFOV[pos]) {
            GLog.w(Messages.get(this, "death_warning"));
            Dungeon.hero.interrupt();
        }
    }

    @Override
    public void updateSpriteState() {
        super.updateSpriteState();
        refreshWarning();
    }

    @Override
    public void refreshWarning() {
        if (HP > 0) return;
        DeathClock clock = buff(DeathClock.class);
        if (clock == null) return;
        ArrayList<Integer> cells = new ArrayList<>();
        for (int offset : PathFinder.NEIGHBOURS8) {
            if (!Dungeon.level.solid[pos + offset]) cells.add(pos + offset);
        }
        // 渲染时只读标志，不能持有场景锁再通过 buff() 请求骷髅锁。
        showWarningCells(cells, () -> HP <= 0 && !clock.detached);
    }

    @Override
    public void die( Object cause ) {
        if (banished) return;

        //走到这里就是真的死了，包括坠入深渊这类不经过濒死倒计时的死法：
        //不先置位的话，之后任何一次 isAlive() 都会对着尸体再启动倒计时并弹出爆炸预警
        isDead = true;

        // 死亡会清理状态，先保留决定召唤物阵营的效果。
        java.util.Set<AllyBuff> allies = buffs(AllyBuff.class);
        boolean summoned = alignment == Alignment.ALLY && allies.isEmpty();
        super.die( cause );

        if (cause == Chasm.class) return;

        dropBones();

        CellEmitter.get(pos).burst(Speck.factory(Speck.BONE), 10);

        boolean heroKilled = false;
        for (int i = 0; i < PathFinder.NEIGHBOURS8.length; i++) {
            CellEmitter.get(pos + PathFinder.NEIGHBOURS8[i]).burst(Speck.factory(Speck.BONE), 5);
            Char ch = findChar( pos + PathFinder.NEIGHBOURS8[i] );
            if (ch != null && ch.isAlive()) {
                int damage = Math.round(Random.NormalIntRange(30, 55));
                if (ch.buff(PrisonArmor.myMask.class)!=null) damage=0;
                damage = Math.round( damage * spawnPower() * AscensionChallenge.statModifier(this));
                // 与普通骷髅一样，额外扣一次护甲，另一次由物理伤害流程结算。
                damage = Math.max(0, damage - ch.drRoll());
                ch.damage( DamageInfo.of(damage, DamageType.PHYSICAL, this, this) );
                if (ch == Dungeon.hero && !ch.isAlive()) {
                    heroKilled = true;
                }
            }
            int spawnPos = pos + PathFinder.NEIGHBOURS8[i];
            if (Dungeon.level.passable[spawnPos] && !Dungeon.level.solid[spawnPos]
                    && !Dungeon.level.secret[spawnPos] && Dungeon.level.map[spawnPos] != Terrain.OPEN_DOOR
                    && findChar(spawnPos) == null) {
                if (Random.Int(3) < 2) {
                    Necromancer.NecroSkeleton mySkeleton = fragment();
                    mySkeleton.pos = spawnPos;
                    // 给已逃出爆炸范围的角色留一次行动，避免新骷髅在原地立即补刀。
                    GameScene.add(mySkeleton, TICK);
                    if (summoned) Buff.affect(mySkeleton, SummonElemental.InvisAlly.class);
                    for (AllyBuff ally : allies) {
                        Buff.affect(mySkeleton, ally.getClass());
                    }
                    Dungeon.level.occupyCell(mySkeleton);
                }
            }
        }

        if (Dungeon.level.heroFOV[pos]) {
            Sample.INSTANCE.play( Assets.Sounds.BONES );
        }

        if (heroKilled) {
            Dungeon.fail( getClass() );
            GLog.n( Messages.get(this, "hart_hanson_kill") );
        }
    }
    protected void dropBones() {
        if (Dungeon.hero != null) {
            Dungeon.level.drop(new BonePile().quantity(Random.IntRange(2, 4)), pos).sprite.drop();
        }
    }

    protected Necromancer.NecroSkeleton fragment() {
        return new Necromancer.NecroSkeleton();
    }

    public static class DeathClock extends ShieldBuff {
        private volatile boolean detached;

        @Override
        public void detach() {
            detached = true;
            super.detach();
        }

        {
            type = buffType.POSITIVE;
        }

        @Override
        public boolean act() {

            if (target.HP > 0){
                if (target instanceof ClusteredSkeleton) {
                    ClusteredSkeleton cs = (ClusteredSkeleton) target;
                    cs.state = cs.HUNTING;
                    cs.isDead = false;
                }
                detach();
                return true;
            }

            absorbDamage( 10 );

            if (shielding() <= 0){
                target.die(null);
            } else {
                // 致命一击结算后英雄才会扣除攻击耗时，此时再决定第二拍的引爆时刻。
                spend(warningDelay(TICK));
                postpone(Dungeon.hero.cooldown());
            }

            return true;
        }
        public String desc () {
            return Messages.get(this, "desc", shielding());
        }

        @Override
        public String icon() {
            return BuffIndicator.TERROR;
        }

        {
            immunities.add(Terror.class);
        }
    }
}
