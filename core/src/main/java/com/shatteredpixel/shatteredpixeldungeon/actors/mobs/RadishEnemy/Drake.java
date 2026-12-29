package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import static com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave.throwChar;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Berserk;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionHero;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Fury;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.Endure;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfTenacity;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfChallenge;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scythe;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.DrakeSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnakeSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.*;

public class Drake extends Mob {
    {
        spriteClass = DrakeSprite.class;

        HP = HT = 80;
        defenseSkill = 10;

        baseSpeed = 0.8f;

        EXP = 9;
        maxLvl = 19;

        alignment = Alignment.NEUTRAL;
        state = PASSIVE;

        loot = new MysteryMeat();
        lootChance = 0.25f;
    }

    private boolean gotClose = false;
    private int ultimatum = 2;

    private boolean isNotice = false;
    private boolean isStopHiding = false;
    private boolean eruptionPending;


    public int damageRoll() {
        return Random.NormalIntRange( 8, 15 );
    }

    @Override
    public int attackSkill( Char target ) {
        return 20;
    }

    @Override
    public int drRoll() {
        return Random.NormalIntRange(2,4);
    }

    @Override
    public void die( Object cause ) {
        super.die( cause );
    }
    @Override
    protected String heroKilledMessage() {
        return Messages.capitalize(Messages.get(Drake.class, "kill"));
    }


    @Override
    public boolean interact(Char c) {
        if (alignment != Alignment.NEUTRAL || c != Dungeon.hero) {
            return super.interact(c);
        }
        boolean counter = Dungeon.hero.invisible <= 0
                && Dungeon.hero.buff(Swiftthistle.TimeBubble.class) == null
                && Dungeon.hero.buff(TimekeepersHourglass.timeFreeze.class) == null;
        // 只有主动触碰消耗英雄时间。出土动画结束后再交回行动权，受击和倒计时出土不碰英雄的回合。
        Dungeon.hero.busy();
        Dungeon.hero.spend(TICK);
        stopHiding();
        if (counter) doAttack(Dungeon.hero);
        return true;
    }

    @Override
    protected boolean act() {
        if (alignment == Alignment.NEUTRAL && state != PASSIVE){
            alignment = Alignment.ENEMY;
        }
        if (alignment == Alignment.NEUTRAL && Dungeon.hero != null) {
            boolean heroVisible = Dungeon.hero.invisible == 0;
            boolean heroNear = heroVisible && Dungeon.level.adjacent(pos, Dungeon.hero.pos);
            boolean allyNear = !heroNear && groundedAllyNearby();
            if (heroNear || allyNear) {
                if (heroNear || (!gotClose && Dungeon.level.heroFOV[pos])) {
                    GLog.n('\n' + Messages.get(this, "revealing"));
                }
                gotClose = true;
            }
            // 英雄隐身时仍按原规则暂停，除非旁边还有能惊动亚龙的友军。
            if (gotClose && (heroVisible || allyNear) && --ultimatum < 0) {
                // 本次行动就是出土，不能在动画结算前再向目标移动或攻击。
                stopHiding();
                return true;
            }
        }
        return super.act();
    }

    private boolean groundedAllyNearby() {
        for (Mob mob : Dungeon.level.mobs) {
            if (mob.alignment == Alignment.ALLY && !mob.flying && mob.invisible == 0
                    && mob.isAlive() && Dungeon.level.adjacent(pos, mob.pos)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public CharSprite sprite() {
        if (alignment == Alignment.NEUTRAL && !isStopHiding) {
            DrakeSprite sprite = (DrakeSprite) Reflection.newInstance(DrakeSprite.class);
            sprite.hideDrake();
            return sprite;
        }
        return Dungeon.isChallenged(Challenges.SNAKE_BITE)
                ? new SnakeSprite()
                : Reflection.newInstance(DrakeSprite.class);
    }
    @Override
    public void onAttackComplete() {
        super.onAttackComplete();
        if (alignment == Alignment.NEUTRAL){
            alignment = Alignment.ENEMY;
        }
    }

    @Override
    public void damage(DamageInfo info) {
        if (state == PASSIVE){
            alignment = Alignment.ENEMY;
            stopHiding();
        }
        super.damage(info);
    }

    @Override
    public boolean add(Buff buff) {
        boolean buffAdd = super.add(buff);
        if (buff.type == Buff.buffType.NEGATIVE && alignment == Alignment.NEUTRAL){
            alignment = Alignment.ENEMY;
            stopHiding();
            if (sprite != null) sprite.idle();
        }
        return buffAdd;
    }

    public void stopHiding() {
        // 出土动画和等待期间也可能收到减益，开始出土时就结束潜伏。
        if (isStopHiding) return;
        isStopHiding = true;
        if (alignment == Alignment.NEUTRAL) alignment = Alignment.ENEMY;
        state = HUNTING;
        if (sprite != null) sprite.idle();
        if (!Actor.chars().contains(this)) return;
        spend(2f * TICK);
        eruptionPending = true;
        queueEruption();
        if (Dungeon.hero.ready && Dungeon.hero.curAction == null
                && Actor.getCurrentActorClass() == Dungeon.hero.getClass()) {
            Dungeon.hero.busy();
            Dungeon.hero.next();
        }
    }

    @Override
    protected void onAdd() {
        super.onAdd();
        // 读档不会恢复跳跃回调，只补排尚未结算的出土，不再扣行动时间。
        if (eruptionPending) queueEruption();
    }

    private void queueEruption() {
        Actor.add(new Actor() {
            { actPriority = VFX_PRIO; }

            @Override
            protected boolean act() {
                Actor.remove(this);
                if (!eruptionPending) return true;
                boolean visible = sprite != null && sprite.parent != null && Dungeon.level.heroFOV[pos];
                Callback eruption = new Callback() {
                    @Override
                    public void call() {
                        if (eruptionPending) {
                            eruptionPending = false;
                            erupt(this, visible);
                        }
                        if (visible) next();
                    }
                };
                if (!visible) {
                    eruption.call();
                    return true;
                }
                GLog.w("\n" + Messages.get(Drake.this, "reveal"));
                sprite.jump(pos, pos, eruption);
                return false;
            }
        });
    }

    private void erupt(Callback source, boolean visible) {
        if (visible) {
            WandOfBlastWave.BlastWave.blast(pos);
            Sample.INSTANCE.play(Assets.Sounds.BLAST);
            Dungeon.observe();
        }

        float power = spawnPower() * AscensionChallenge.statModifier(this);
        for (int i : PathFinder.NEIGNBOURS24) {
            Char ch = Actor.findChar(pos + i);

            if (visible) {
                CellEmitter.get(pos+i).burst(Speck.factory(Speck.ROCK), 10);
                WandOfBlastWave.BlastWave.blast(pos+i);
                WandOfBlastWave.BlastWave.blast(pos+2*i);
                WandOfBlastWave.BlastWave.blast(pos+3*i);
            }
            if (ch == null || ch == this) continue;
            if (ch.alignment != Char.Alignment.ALLY) {
                ch.damage(DamageInfo.of(Math.round(damageRoll() * power), DamageType.PHYSICAL, this, source));
            }
            if (ch.pos != pos + i) continue;

            Ballistica trajectory = new Ballistica(ch.pos, ch.pos + i, Ballistica.MAGIC_BOLT);
            // 排行榜需要亚龙的类名，不能传入动画回调的匿名类。
            throwChar(ch, trajectory, 2, false, true, Drake.class);
            // 出土已排队时仍可能被收服。保留土石的误伤和击退，但不放大对己方的误伤。
            float impact = alignment == Alignment.ALLY && ch.alignment == Alignment.ALLY ? spawnPower() : power;
            ch.damage(DamageInfo.of(Math.round(Random.Int(10, 25) * impact), DamageType.PHYSICAL, this, source));
            if (ch == Dungeon.hero && !ch.isAlive()) {
                Dungeon.fail(Drake.class);
                GLog.n('\n' + Messages.get(Drake.class, "rock_punk_kill"));
            }
        }
    }

    @Override
    public boolean reset() {
        if (state != PASSIVE) state = WANDERING;
        return true;
    }


    private static final String STOPHIDING	= "weapon";

    private static final String ERUPTION_PENDING = "eruption_pending";
    private static final String GOT_CLOSE = "got_close";
    private static final String ULTIMATUM = "ultimatum";

    @Override
    public void storeInBundle( Bundle bundle ) {
        super.storeInBundle( bundle );
        bundle.put( STOPHIDING, isStopHiding );
        bundle.put(ERUPTION_PENDING, eruptionPending);
        bundle.put( GOT_CLOSE, gotClose );
        bundle.put( ULTIMATUM, ultimatum );
    }

    @Override
    public void restoreFromBundle( Bundle bundle ) {
        super.restoreFromBundle( bundle );
        isStopHiding = bundle.getBoolean(STOPHIDING);
        // 旧档没有倒计时或待结算标记时沿用原状态，已经出土的亚龙不能重复命中。
        if (bundle.contains(GOT_CLOSE)) gotClose = bundle.getBoolean(GOT_CLOSE);
        if (bundle.contains(ULTIMATUM)) ultimatum = bundle.getInt(ULTIMATUM);
        eruptionPending = isStopHiding && bundle.getBoolean(ERUPTION_PENDING);
        if (isStopHiding && !eruptionPending) state = WANDERING;
        //阵营不进存档，读回来是初始的中立。没在潜伏的亚龙要和 act() 开头一样改回敌对，
        //否则它在自己行动之前会显示成石头，点它触发的是钻地而不是攻击。
        //buff 在 super 里已经挂回，腐化、魅惑设好的友方阵营不能在这里覆盖掉，所以只改中立的
        if (alignment == Alignment.NEUTRAL && state != PASSIVE) alignment = Alignment.ENEMY;
    }
}
