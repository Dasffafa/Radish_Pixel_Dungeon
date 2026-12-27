package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.damage.MixedDamage;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.FlashCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Kinetic;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GnollGuardSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GnollKingSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.shatteredpixel.shatteredpixeldungeon.effects.SnDBGM;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GnollKingBossLevel;
import java.lang.ref.WeakReference;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.GameMath;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.List;

public class GnollKing extends Mob implements Mob.MovingWarning {

    private int stickCooldown;
    public int summonCooldownLimit;
    private int summonCooldown;
    private boolean toughnessTriggered = false;

    {
        spriteClass = GnollKingSprite.class;
        HT = HP = 150;
        defenseSkill = 15;

        EXP = 15;
        maxLvl = 30;

        HUNTING = new Hunting();

        properties.add(Property.BOSS);
        properties.add(Property.GNOLL);
    }

    private int lastEnemyPos = -1;

    @Override
    public float attackDelay() {
        return 1.5f;
    }

    @Override
    protected boolean act() {
        if (paralysed > 0 || buff(Amok.class) != null || buff(Terror.class) != null
                || buff(Dread.class) != null || buff(Sleep.class) != null) {
            return super.act();
        }

        boolean result = super.act();

        if (state == WANDERING){
            leapPos = -1;
            charging = false;
        }

        AiState lastState = state;

        leapCooldown--;

        if (!(lastState == WANDERING && state == HUNTING)) {
            if (enemy != null) {
                lastEnemyPos = enemy.pos;
            } else {
                lastEnemyPos = Dungeon.hero.pos;
            }
        }

        if(stickCooldown <= 0){
            boolean isRe = false;
            for ( Mob mob : Dungeon.level.mobs.toArray(new Mob[0]) ){
                if( mob != null ){
                    if( mob.buff(EyeAttack.class) == null ){
                        Buff.affect(mob, EyeAttack.class,5f);
                        stickCooldown = 15;
                        if(!isRe){
                            isRe = true;
                            GLog.n(Messages.get(this,"eye"));
                        }

                    }
                }
            }
        } else {
            stickCooldown--;
        }

        if(summonCooldown <= 0){
            summonCooldown = 25;
            summonGnollShadow(pos, result);
        } else {
            summonCooldown--;
        }


        return result;
    }

    private void summonGnollShadow(int pos, boolean playAnim){
        if(summonCooldownLimit <= 0){
            //本回合的行动还在等精灵回调（普攻动画、突进）时不能换动画：
            //攻击动画被顶掉后 onAttackComplete 不会再触发，这个回合永远结束不了
            if (playAnim) ((GnollKingSprite)sprite).shadow( pos );
            Mob gs1 = new GnollGuardShadow();
            gs1.state = gs1.HUNTING;
            GameScene.add(gs1);
            ScrollOfTeleportation.appear(gs1,178);

            Mob gs2 = new GnollGuardShadow();
            gs2.state = gs2.HUNTING;
            GameScene.add(gs2);
            ScrollOfTeleportation.appear(gs2,182);
            summonCooldownLimit  = 2;
        } else {
            for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])){
                if (mob instanceof GnollGuardShadow) {
                    Buff.affect(mob, Barrier.class).setShield( 20 );
                }
            }
        }

    }

    public static class EyeAttack extends FlavourBuff {

        public static final float DURATION = 5f;

        {
            announced = true;
            type = buffType.NEGATIVE;
        }

        @Override
        public String icon() {
            return BuffIndicator.MIND_VISION;
        }

        @Override
        public void tintIcon(Image icon) {
            icon.hardlight(Window.RADISH);
        }

        @Override
        public float iconFadePercent() {
            return Math.max(0, (DURATION - visualcooldown()) / DURATION);
        }


        @Override
        public boolean act() {
            if(target instanceof Mob) {
                ((Mob) target).beckon(Dungeon.hero.pos);
            }
            return super.act();
        }
    }

    public static class EnergyDart extends FlavourBuff {
        static final float DURATION = 5f;

        {
            type = buffType.POSITIVE;
        }

        @Override
        public String icon() {
            return BuffIndicator.PINCUSHION;
        }

        @Override
        public float visualcooldown() {
            return Math.min(DURATION, super.visualcooldown());
        }
    }

    public static class GnollGuardShadow extends GnollGuard {

        public boolean grantDart() {
            if (buff(EnergyDart.class) != null) return false;
            Buff.affect(this, EnergyDart.class, EnergyDart.DURATION);
            return buff(EnergyDart.class) != null;
        }

        public boolean dartReady() {
            EnergyDart dart = buff(EnergyDart.class);
            return dart != null && dart.cooldown() <= EnergyDart.DURATION - 1f;
        }

        @Override
        protected boolean usesSpear() {
            return !dartReady();
        }

        @Override
        protected boolean isDamageable() {
            return true;
        }

        {
            spriteClass = GnollGuardSprite.GnollGuardShadowSprite.class;
            maxLvl = -1;
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            if (bundle.getBoolean("REACH_ATTACK") && buff(EnergyDart.class) == null) {
                Buff.affect(this, EnergyDart.class, EnergyDart.DURATION - 1f);
            }
        }

        @Override
        public boolean usesRangedAttack(Char target) {
            return dartReady() && !Dungeon.level.adjacent(pos, target.pos);
        }

        @Override
        public boolean attack(Char enemy, float dmgMulti, float dmgBonus, float accMulti ) {
            boolean fired = enemy != null && usesRangedAttack(enemy);
            boolean result = super.attack( enemy, dmgMulti, dmgBonus, accMulti );
            if (fired) Buff.detach(this, EnergyDart.class);
            return result;
        }

        @Override
        public void damage(DamageInfo info) {
            super.damage(info);
            LockedFloor lock = Dungeon.hero.buff(LockedFloor.class);
            if (lock != null && !isImmune(info.getSource().getClass()) && !isInvulnerable(info.getSource().getClass())){
                lock.addTime(info.getDamage()*1.25f);
            }
        }

        @Override
        protected boolean getCloser( int target ) {
            if (state == HUNTING && buff(EnergyDart.class) != null) {
                return enemySeen && getFurther( target );
            } else {
                return super.getCloser( target );
            }
        }

        @Override
        protected boolean canAttack( Char enemy ) {
            if (buff(EnergyDart.class) != null) {
                return dartReady() && !Dungeon.level.adjacent( pos, enemy.pos )
                        && (super.canAttack(enemy) || new Ballistica( pos, enemy.pos, Ballistica.PROJECTILE).collisionPos == enemy.pos);
            } else {
                return super.canAttack(enemy);
            }
        }

        @Override
        public void die( Object cause ) {
            super.die(cause);
            for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])){
                if (mob instanceof GnollKing) {
                    ((GnollKing) mob).summonCooldownLimit--;
                } else if(mob instanceof GnollShamanKing){
                    ((GnollShamanKing) mob).summonCooldownLimit--;
                }
            }
        }

    }

    @Override
    public int attackSkill( Char target ) {
        return 20;
    }

    @Override
    public int drRoll() {
        return super.drRoll() + Char.combatRoll(0, 6);
    }

    @Override
    public int damageRoll() {
        return Char.combatRoll( 10, 25 );
    }

    @Override
    public int attackProc(Char enemy, int damage) {
        Kinetic.ConservedDamage stored = buff(Kinetic.ConservedDamage.class);
        if (stored != null) stored.consume(enemy);
        return super.attackProc(enemy, damage);
    }

    private static final String STICK_COOLDOWN = "stick_cooldown";
    private static final String LAST_ENEMY_POS = "last_enemy_pos";
    private static final String LEAP_POS = "leap_pos";
    private static final String LEAP_CD = "leap_cd";
    private static final String CHARGING = "charging";
    private static final String CHECK_HP = "check_hp";
    private static final String SUMMON_COOLDOWNLIMIT = "summonCooldownLimit";
    private static final String SUMMON_COOLDOWN= "summonCooldown";
    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(STICK_COOLDOWN, stickCooldown);

        bundle.put(LAST_ENEMY_POS, lastEnemyPos);
        bundle.put(LEAP_POS, leapPos);
        bundle.put(LEAP_CD, leapCooldown);
        bundle.put(CHARGING, charging);

        bundle.put(CHECK_HP,toughnessTriggered);

        bundle.put(SUMMON_COOLDOWNLIMIT,summonCooldownLimit);
        bundle.put(SUMMON_COOLDOWN,summonCooldown);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        stickCooldown = bundle.getInt(STICK_COOLDOWN);

        lastEnemyPos = bundle.getInt(LAST_ENEMY_POS);
        leapPos = bundle.getInt(LEAP_POS);
        leapCooldown = bundle.getFloat(LEAP_CD);
        charging = bundle.getBoolean(CHARGING);

        toughnessTriggered = bundle.getBoolean(CHECK_HP);

        summonCooldownLimit = bundle.getInt(SUMMON_COOLDOWNLIMIT);
        summonCooldown = bundle.getInt(SUMMON_COOLDOWN);
        if (state != SLEEPING) BossHealthBar.assignBoss(this);
        if (HP * 2 < HT || toughnessTriggered) BossHealthBar.bleed(this, true);
    }

    private boolean clearReach(int target) {
        int middle = (pos + target) / 2;
        return !Dungeon.level.solid[middle] && Actor.findChar(middle) == null;
    }

    @Override
    public boolean canAttack(Char target) {
        if (Dungeon.level.trueDistance(pos, target.pos) == 2) return clearReach(target.pos);
        return super.canAttack(target);
    }

    @Override
    protected boolean getCloser( int target ) {
        if (Dungeon.level.adjacent(pos, target) || (Dungeon.level.trueDistance(pos, target) == 2 && clearReach(target))) {
            return false;
        }
        return super.getCloser(target);
    }

    @Override
    public void updateSpriteState() {
        super.updateSpriteState();
        refreshWarning();
    }

    private static List<Integer> leapCells(Ballistica line) {
        // 预警和释放都只取碰撞点之前（含落点）的前四格。斜线的直线距离可能比格数大。
        return line.subPath(1, Math.min(4, line.dist));
    }

    private List<Integer> leapCells() {
        return leapCells(new Ballistica(pos, leapPos, Ballistica.STOP_TARGET | Ballistica.STOP_SOLID));
    }

    @Override
    public void refreshWarning() {
        if (!charging || leapPos == -1) return;
        showWarningCells(leapCells(), () -> charging && leapPos != -1);
    }

    private int leapPos = -1;
    private float leapCooldown = 0;
    private boolean charging = false;
    private List<Char> leapTargets = new ArrayList<>();
    private List<Integer> leapPath = new ArrayList<>();

    public class Hunting extends Mob.Hunting {

        @Override
        public boolean act( boolean enemyInFOV, boolean justAlerted ) {

            if (leapPos != -1){

                leapCooldown = 8;

                //蓄力期间被击退/拉拽后，可能已经站在落点上，或者朝落点的第一格就是墙：
                //这时突进路径是空的，下面取路径最后一格会越界崩溃，按被定身处理直接取消
                List<Integer> path = leapCells();
                if (rooted || path.isEmpty()){
                    leapPos = -1;
                    charging = false;
                    leapTargets.clear();
                    leapPath.clear();
                    return true;
                }

                int endPos = path.get(path.size() - 1);

                // 保存突进路径
                leapPath.clear();
                leapPath.addAll(path);

                // 收集沿途的所有目标
                leapTargets.clear();
                for (int p : path) {
                    Char victim = Actor.findChar(p);
                    if (victim != null && victim != GnollKing.this) {
                        leapTargets.add(victim);
                    }
                }

                sprite.visible = Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[endPos];
                // 突刺本身占用一次行动，否则落地立刻又走一步或补一次普攻。
                spend(TICK);
                ((GnollKingSprite)sprite).stick( endPos );
                sprite.jump(pos, endPos, 0f, 0.5f, new Callback() {
                    @Override
                    public void call() {
                        for (Char victim : leapTargets) {
                            if(!(victim instanceof GnollShamanKing)){
                                int damage = 25;
                                victim.damage(DamageInfo.of(damage, DamageType.PHYSICAL, GnollKing.this, GnollKing.this));
                                victim.sprite.flash();
                                Sample.INSTANCE.play(Assets.Sounds.HIT);

                                if (victim.isAlive()) {
                                    victim.sprite.showStatus(CharSprite.NEUTRAL, victim.defenseVerb());
                                } else if (victim == Dungeon.hero) {
                                    //突进伤害不经过 Char.attack，撞死英雄要自己记录死因，否则这局不会进排行榜
                                    Dungeon.fail(GnollKing.this.getClass());
                                    GLog.n(Messages.capitalize(Messages.get(Char.class, "kill", name())));
                                }
                            }
                        }
                        leapTargets.clear();
                        leapPath.clear();

                        // 检查终点是否有其他角色
                        Char endPosChar = Actor.findChar(endPos);
                        if (endPosChar != null && endPosChar != GnollKing.this) {
                            // 找到终点周围8个方向中可用的随机位置
                            int newPos = -1;
                            List<Integer> validPositions = new ArrayList<>();
                            for (int i : PathFinder.NEIGHBOURS8) {
                                int p = endPos + i;
                                // 检查坐标是否在地图范围内、可通行且没有角色
                                if (p >= 0 && p < Dungeon.level.length() &&
                                        Dungeon.level.passable[p] &&
                                        Actor.findChar(p) == null) {
                                    validPositions.add(p);
                                }
                            }

                            if (!validPositions.isEmpty()) {
                                // 随机选择一个有效的位置
                                newPos = validPositions.get(Random.Int(validPositions.size()));
                                Actor.add(new Pushing(GnollKing.this, endPos, newPos));
                            } else {
                                // 如果没有可用位置，就不移动
                                newPos = pos;
                            }

                            pos = newPos;
                        } else {
                            // 如果终点没有其他角色，直接移动到终点
                            pos = endPos;
                        }

                        leapPos = -1;
                        charging = false;
                        Dungeon.level.occupyCell(GnollKing.this);
                        sprite.idle();
                        next();
                    }
                });
                return false;
            }

            enemySeen = enemyInFOV;
            if (enemyInFOV && !isCharmedBy( enemy ) && canAttack( enemy )) {

                return doAttack( enemy );

            } else {

                if (enemyInFOV) {
                    target = enemy.pos;
                } else if (enemy == null) {
                    state = WANDERING;
                    target = Dungeon.level.randomDestination( GnollKing.this );
                    return true;
                }

                if (leapCooldown <= 0 && enemyInFOV && !rooted
                        && Dungeon.level.distance(pos, enemy.pos) >= 1) {

                    int targetPos = enemy.pos;
                    if (lastEnemyPos != enemy.pos){
                        int closestIdx = 0;
                        for (int i = 1; i < PathFinder.CIRCLE8.length; i++){
                            if (Dungeon.level.trueDistance(lastEnemyPos, enemy.pos+PathFinder.CIRCLE8[i])
                                    < Dungeon.level.trueDistance(lastEnemyPos, enemy.pos+PathFinder.CIRCLE8[closestIdx])){
                                closestIdx = i;
                            }
                        }
                        targetPos = enemy.pos + PathFinder.CIRCLE8[(closestIdx+4)%8];
                    }

                    Ballistica b = new Ballistica(pos, targetPos, Ballistica.STOP_TARGET | Ballistica.STOP_SOLID);
                    if (b.collisionPos != targetPos && targetPos != enemy.pos){
                        targetPos = enemy.pos;
                        b = new Ballistica(pos, targetPos, Ballistica.STOP_TARGET | Ballistica.STOP_SOLID);
                    }
                    //被魅惑时目标可以贴脸走过来，预判的落点会正好是自己脚下：
                    //路径为空，下面取路径最后一格会越界崩溃，这回合不突进
                    if (b.collisionPos == targetPos && targetPos != pos){
                        List<Integer> path = leapCells(b);
                        int actualEndPos = path.get(path.size() - 1);

                        if (!charging) {
                            charging = true;
                            leapPos = actualEndPos;

                            leapPath.clear();
                            leapPath.addAll(path);

                            spendWarningAttack(TICK);
                            refreshWarning();

                            if (Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[leapPos]){
                                GLog.w(Messages.get(GnollKing.this, "leap"));

                                ((GnollKingSprite)sprite).stickAttack( leapPos );
                                Dungeon.hero.interrupt();
                            }
                            return true;
                        } else {
                            spend(GameMath.gate(attackDelay(), (int)Math.ceil(enemy.cooldown()), 3*attackDelay()));
                            return true;
                        }
                    }
                }

                int oldPos = pos;
                if (target != -1 && getCloser( target )) {

                    spend( 1 / speed() );
                    return moveSprite( oldPos,  pos );

                } else {
                    spend( TICK );
                    if (!enemyInFOV) {
                        sprite.showLost();
                        state = WANDERING;
                        target = Dungeon.level.randomDestination( GnollKing.this );
                    }
                    return true;
                }
            }
        }

    }


    @Override
    public void damage(DamageInfo info) {
        super.damage(withToughness(this, info));
        checkFirstHalfHealthTrigger();

        LockedFloor lock = Dungeon.hero.buff(LockedFloor.class);
        if (lock != null && !isImmune(info.getSource().getClass()) && !isInvulnerable(info.getSource().getClass())){
            lock.addTime(info.getDamage()*1.5f);
        }
    }

    // 坚韧仍在护甲前结算。攻击者和来源都不能区分同一角色打出的物理与魔法伤害。
    static DamageInfo withToughness(Mob boss, DamageInfo info) {
        int damage = info.getDamage();
        DamageInfo hit = info.withResolvedDamage(damage);
        if (damage == 0 || info.isTrueDamage()) return hit;

        float scale = AscensionChallenge.statModifier(boss);
        int scaled = (int) (Math.round(damage / scale) * scale);
        float extra = (boss.HT - boss.HP) / 10f * 2;
        float reduced = scaled * Math.max(0f, 0.75f * (1 - extra / 100));
        if (!info.isMixed()) {
            if (resists(boss, info.getType())) hit.setBaseDamage(Math.max(1, Math.round(reduced)));
            return hit;
        }

        // 仍算一次受击。用减伤后的占比交给后续抗性和免疫，避免让另一种成分也分摊减伤。
        MixedDamage parts = info.getMixed();
        if (parts == null) return hit;
        float[] amounts = new float[parts.size()];
        float total = 0;
        for (int i = 0; i < parts.size(); i++) {
            amounts[i] = parts.percentAt(i) * (resists(boss, parts.typeAt(i)) ? reduced : damage);
            total += amounts[i];
        }
        hit.setBaseDamage(Math.max(1, Math.round(total)));
        if (total > 0) {
            MixedDamage remaining = new MixedDamage();
            for (int i = 0; i < parts.size(); i++) {
                remaining.add(parts.typeAt(i), amounts[i] / total);
            }
            hit.setMixedDamage(remaining);
        }
        return hit;
    }

    private static boolean resists(Mob boss, DamageType type) {
        // 与 Char.applyDamage 对旧来源的兜底一致。
        if (type == DamageType.UNKNOWN) type = DamageType.PHYSICAL;
        return boss instanceof GnollKing ? type.isPhysical() : type.isMagical();
    }

    /**
     * 检查是否首次血量低于50%，触发被动效果：5回合全面净化 + 30点恒动
     */
    private void checkFirstHalfHealthTrigger() {
        if (!toughnessTriggered && HP > 0 && HP < HT * 0.5f) {
            toughnessTriggered = true;
            spendConstant(TICK);
            GLog.w(Messages.get(this, "half_health"));
            if (sprite != null && sprite.visible) {
                new Flare(6, 32).color(0xFFFF00, true).show(sprite, 2f);
            }
            PotionOfCleansing.cleanse(this, 5f);
            Buff.affect(this, Kinetic.ConservedDamage.class).setBonus(30);
            BossHealthBar.bleed(this,true);
            if (Dungeon.level instanceof GnollKingBossLevel) {
                GnollKingBossLevel arena = (GnollKingBossLevel) Dungeon.level;
                Game.runOnRenderThread(() -> {
                    if (Dungeon.level != arena || !arena.locked || SnDBGM.active()) return;
                    // 音频管理器会保留上次淡出的回调，不让它持有整个旧楼层。
                    WeakReference<GnollKingBossLevel> fading = new WeakReference<>(arena);
                    DungeonMusic.fadeOriginal(0.5f, () -> {
                        GnollKingBossLevel current = fading.get();
                        if (current != null && Dungeon.level == current && current.locked) current.playLevelMusic();
                    });
                });
            }
        }
    }

    @Override
    public void die( Object cause ) {
        super.die( cause );

        onKingDefeated(pos);
        yell( Messages.get(this, "defeated") );
    }

    static void onKingDefeated(int pos) {
        // 双王各 100% 掉落2个闪晶
        if(Dungeon.LimitedDrops.FLASH_CRYSTAL_KING.count < 6){
            Dungeon.LimitedDrops.FLASH_CRYSTAL_KING.count++;
            Dungeon.level.drop(new FlashCrystal().quantity(2), pos).sprite.drop();
        }

        // 测试模式可以在同一存档重新召唤双王，上一战的击杀数不能提前结束本场。
        for (Mob mob : Dungeon.level.mobs) {
            if (mob.isAlive() && (mob instanceof GnollKing || mob instanceof GnollShamanKing)) {
                Statistics.gnoll_boss = 1;
                return;
            }
        }
        for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (mob instanceof GnollGuardShadow && mob.isAlive()) {
                Buff.affect(mob, Dread.class).object = Dungeon.hero.id();
            }
        }
        if (Statistics.gnoll_boss == 0) {
            Statistics.gnoll_boss = 1;
            return;
        }
        if (Statistics.gnoll_boss != 1) return;
        Statistics.gnoll_boss = 2;

        Badges.validateRectorUnlock();
        GameScene.bossSlain();
        Dungeon.level.unseal();
        Dungeon.level.drop(new Gold(1500), pos).sprite.drop();
        Dungeon.level.drop(new ScrollOfUpgrade(), pos).sprite.drop();
        Statistics.bossScores[2] += 3000;
    }

    @Override
    public void notice() {
        super.notice();
        if (!BossHealthBar.isAssigned()) {
            BossHealthBar.assignBoss(this);
            yell(Messages.get(this, "notice"));
            for (Char ch : Actor.chars()){
                if (ch instanceof DriedRose.GhostHero){
                    ((DriedRose.GhostHero) ch).sayBoss();
                }
            }
        }
    }


}
