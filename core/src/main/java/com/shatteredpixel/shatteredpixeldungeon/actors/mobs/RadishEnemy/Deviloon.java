package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.ArcaneResin;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.levels.ConvictLevel;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.DeviloonSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnakeSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.particles.PixelParticle;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class Deviloon extends Mob {
    {
        spriteClass = DeviloonSprite.class;

        HP = HT = 100;
        defenseSkill = 28;

        viewDistance = Light.DISTANCE;

        EXP = 12;
        maxLvl = 26;

        HUNTING = new Deviloon.Hunting();

        properties.add(Property.DEMONIC);
        properties.add(Property.HEADLESS);

        loot = new ArcaneResin().quantity(Random.Int(1,2));
        lootChance = 0.20f;
    }
    {
        typeResistances.put(DamageType.FIRE, 0.5f);
    }

    private Ballistica blastRune;
    private int blastTarget = -1;
    private int blastCooldown;
    public boolean blastCharged;

    @Override
    protected boolean canAttack(Char enemy) {
        if (blastCharged) return true;
        if (blastCooldown == 0 && enemy.invisible == 0 && !isCharmedBy(enemy) && fieldOfView[enemy.pos]
                && new Ballistica(pos, enemy.pos, Ballistica.PROJECTILE).collisionPos == enemy.pos) {
            return true;
        }
        return super.canAttack(enemy);
    }

    @Override
    public boolean canTakeBait() {
        return !blastCharged && super.canTakeBait();
    }

    @Override
    protected boolean act() {
        if (blastCharged && state != HUNTING) {
            blastCharged = false;
            blastTarget = -1;
            sprite.idle();
        }
        if (blastCooldown > 0) blastCooldown--;
        return super.act();
    }

    public void onZapComplete() {
        if (!blastCharged || blastRune == null) return;
        callOfRune();
        next();
    }

    @Override
    public void onAttackComplete() {
        // 蛇咬挑战下 SnakeSprite.zap 播的是普通攻击动画，释放印记的回调会落到这里。
        // 普通攻击只在没蓄力时发生，蓄力完成还进到这里就一定是在释放印记；
        // 不接住的话 blastCharged 永远不复位，之后每次行动都是一次无视距离的普通攻击。
        if (blastCharged) {
            onZapComplete();
        } else {
            super.onAttackComplete();
        }
    }

    @Override
    protected boolean doAttack( Char enemy ) {

        // 没蓄力、弹道又被挡住还能进到这里，说明是靠父类的攻击距离够到的，和冷却中一样走普通攻击
        if (blastCooldown > 0
                || (!blastCharged && new Ballistica(pos, enemy.pos, Ballistica.PROJECTILE).collisionPos != enemy.pos)) {
            return super.doAttack(enemy);
        } else if (!blastCharged){
            // 只在蓄力开始时锁定地格，下一回合的索敌不能让弹道追着闪避者转向。
            blastTarget = enemy.pos;
            if (sprite instanceof DeviloonSprite) {
                ((DeviloonSprite)sprite).charge( enemy.pos );
            } else if (sprite instanceof SnakeSprite) {
                ((SnakeSprite)sprite).charge( enemy.pos );
            }
            spend( attackDelay() );
            blastCharged = true;
            return true;
        } else {

            spend( attackDelay() );

            blastRune = new Ballistica(pos, blastTarget, Ballistica.PROJECTILE);
            if (Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[blastRune.collisionPos] ) {
                sprite.zap( blastRune.collisionPos );
                return false;
            } else {
                sprite.idle();
                callOfRune();
                return true;
            }
        }

    }

    public void callOfRune(){
        if (!blastCharged || blastCooldown > 0 || blastRune == null)
            return;

        blastCharged = false;
        blastCooldown = 10;

        boolean terrainAffected = false;

        Invisibility.dispel(this);
        for (int pos : blastRune.subPath(1, blastRune.dist)) {

            if (Dungeon.level.flamable[pos]) {

                Dungeon.level.destroy( pos );
                GameScene.updateMap( pos );
                terrainAffected = true;

            }
            Plant plant = Dungeon.level.plants.get( pos );
            if (plant != null){
                plant.wither();
            }
        }
        int impact = blastRune.collisionPos;
        if (Dungeon.level.heroFOV[impact]) {
            Char hit = Actor.findChar(impact);
            if (hit != null && hit.sprite != null) hit.sprite.flash();
            CellEmitter.center(impact).burst(MagicMissile.ForceParticle.FACTORY, Random.IntRange(1, 2));
        }
        ArrayList<Integer> cells = new ArrayList<>();
        for (int offset : PathFinder.NEIGHBOURS8) {
            int c = impact + offset;
            if (Dungeon.hero != null && c == Dungeon.hero.pos) continue;
            if (!Dungeon.level.insideMap(c) || Dungeon.level.solid[c] || Dungeon.level.pit[c]) continue;
            Heap heap = Dungeon.level.heaps.get(c);
            if (heap == null || heap.type == Heap.Type.HEAP) cells.add(c);
        }
        for (int n = 0; n < 3 && !cells.isEmpty(); n++) {
            int cell = cells.remove(Random.Int(cells.size()));
            BlastRune rune = new BlastRune();
            rune.casterId = id();
            Dungeon.level.drop(rune, cell);
        }

        if (terrainAffected) {
            Dungeon.observe();
        }

        blastRune = null;
        blastTarget = -1;
    }

    private static final String BLAST_TARGET     = "BlastTarget";
    private static final String BLAST_COOLDOWN   = "BlastCooldown";
    private static final String BLAST_CHARGED    = "BlastCharged";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put( BLAST_TARGET, blastTarget);
        bundle.put( BLAST_COOLDOWN, blastCooldown );
        bundle.put( BLAST_CHARGED, blastCharged );
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        if (bundle.contains(BLAST_TARGET))
            blastTarget = bundle.getInt(BLAST_TARGET);
        blastCooldown = bundle.getInt(BLAST_COOLDOWN);
        blastCharged = bundle.getBoolean(BLAST_CHARGED) && blastTarget >= 0;
    }

    private class Hunting extends Mob.Hunting{
        @Override
        public boolean act(boolean enemyInFOV, boolean justAlerted) {
            if (blastCharged && enemy != null) {
                enemySeen = enemyInFOV;
                return doAttack(enemy);
            }
            return super.act(enemyInFOV, justAlerted);
        }
    }

    public int damageRoll() {
        return Random.NormalIntRange( 20, 30 );
    }

    @Override
    public int attackSkill( Char target ) {
        return 20;
    }

    @Override
    public int drRoll() {
        return Random.NormalIntRange(0, 10);
    }

    @Override
    public void die(Object cause) {
        for (Heap heap : Dungeon.level.heaps.valueList()) {
            for (Item item : heap.items) {
                if (item instanceof BlastRune && ((BlastRune) item).casterId == id()) {
                    ((BlastRune) item).ignite(this);
                }
            }
        }
        super.die(cause);
    }

    @Override
    protected String heroKilledMessage() {
        return Messages.capitalize(Messages.get(Deviloon.class, "kill"));
    }

    public static class DeviloonParticle extends PixelParticle {

        public static final Emitter.Factory ATTRACTING = new Emitter.Factory() {
            @Override
            public void emit( Emitter emitter, int index, float x, float y ) {
                ((DeviloonParticle)emitter.recycle( DeviloonParticle.class )).resetAttract( x, y );
            }
            @Override
            public boolean lightMode() {
                return true;
            }
        };

        public DeviloonParticle() {
            super();

            color( 0xFFA500 );
            lifespan = 0.5f;

            speed.set( Random.Float( -10, +10 ), Random.Float( -10, +10 ) );
        }

        public void reset( float x, float y ) {
            revive();

            this.x = x;
            this.y = y;

            left = lifespan;
        }

        public void resetAttract( float x, float y) {
            revive();

            //size = 8;
            left = lifespan;

            speed.polar( Random.Float( PointF.PI2 ), Random.Float( 16, 32 ) );
            this.x = x - speed.x * lifespan;
            this.y = y - speed.y * lifespan;
        }

        @Override
        public void update() {
            super.update();
            // alpha: 1 -> 0; size: 1 -> 4
            size( 4 - (am = left / lifespan) * 3 );
        }
    }

    public static class BlastRune extends Item {
        private static final String CASTER = "caster";
        private static final String TRIGGERED = "triggered";

        private int casterId;
        private Fuse fuse;

        {
            dropsDownHeap = true;
            unique = true;
            image = ItemSpriteSheet.DEVILOON_ITEM;
        }

        @Override
        public boolean collect(Bag container) {
            return false;
        }

        @Override
        public ItemSprite.Glowing glowing() {
            return new ItemSprite.Glowing(0xFF0000, 0.6f);
        }

        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put(CASTER, casterId);
            bundle.put(TRIGGERED, fuse != null);
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            casterId = bundle.getInt(CASTER);
            if (bundle.getBoolean(TRIGGERED)) ignite(null);
        }

        public static void checkContact(Heap heap, Char occupant) {
            if (heap == null || (heap.size() < 2 && (occupant == null || occupant instanceof Deviloon))) return;
            for (Item item : heap.items) {
                if (item instanceof BlastRune) ((BlastRune) item).ignite(null);
            }
        }

        private void ignite(Deviloon caster) {
            if (fuse == null) {
                fuse = new Fuse();
                Actor.add(fuse);
            }
            if (caster != null) fuse.caster = caster;
        }

        // 伤害可能再触发相邻印记或击杀施法者，等堆内物品结算完毕再逐枚引爆。
        private class Fuse extends Actor {
            private Deviloon caster;

            {
                actPriority = BLOB_PRIO + 1;
            }

            @Override
            protected boolean act() {
                Actor.remove(this);
                for (Heap heap : Dungeon.level.heaps.valueList()) {
                    if (!heap.items.contains(BlastRune.this)) continue;
                    heap.remove(BlastRune.this);
                    Actor source = caster != null ? caster : Actor.findById(casterId);
                    explode(heap.pos, source instanceof Deviloon ? (Deviloon) source : null);
                    break;
                }
                return true;
            }
        }

        private void explode(int cell, Deviloon caster) {
            Sample.INSTANCE.play(Assets.Sounds.BLAST);

            ArrayList<Char> affected = new ArrayList<>();

            if (Dungeon.level.heroFOV[cell]) {
                CellEmitter.center(cell).burst(BlastParticle.FACTORY, 30);
            }

            boolean terrainAffected = false;
            for (int n : PathFinder.NEIGHBOURS9) {
                int c = cell + n;
                if (c >= 0 && c < Dungeon.level.length()) {
                    if (Dungeon.level.heroFOV[c]) {
                        CellEmitter.get(c).burst(SmokeParticle.FACTORY, 4);
                    }

                    terrainAffected |= ConvictLevel.blastWall(c);
                    if (Dungeon.level.flamable[c]) {
                        Dungeon.level.destroy(c);
                        GameScene.updateMap(c);
                        terrainAffected = true;
                    }

                    Heap heap = Dungeon.level.heaps.get(c);
                    if (heap != null){
                        heap.explode();
                        for (Item item : heap.items) {
                            if (item instanceof BlastRune) ((BlastRune) item).ignite(null);
                        }
                    }

                    Plant plant = Dungeon.level.plants.get( c );
                    if (plant != null){
                        plant.wither();
                    }
                    Char ch = Actor.findChar(c);
                    if (ch != null) {
                        affected.add(ch);
                    }
                }
            }

            for (Char ch : affected){

                if(!ch.isAlive()){
                    continue;
                }

                int hpBefore = ch.HP;
                int dmg = Math.round(Random.NormalIntRange(20,40) * (caster == null ? 1f : caster.spawnPower()));

                if (dmg > 0) {
                    if(ch.buff(Deminion.Sigil.class)!=null){
                        dmg *= 1.3f;
                    }
                    ch.damage(DamageInfo.of(dmg, DamageType.PHYSICAL, caster, this));
                }
                // 任务 NPC 原本就只有 1 点生命且免伤，只有本次实际扣血到 1 点才处决。
                if (ch.isAlive() && hpBefore > ch.HP && ch.HP == 1) {
                    ch.die(BlastRune.class);
                }
                if (ch == Dungeon.hero && !ch.isAlive()) {
                    GLog.n(Messages.get(this, "ondeath"));
                    Dungeon.fail(Bomb.class);
                }

            }

            if (terrainAffected) {
                Dungeon.observe();
            }
        }
    }
}
