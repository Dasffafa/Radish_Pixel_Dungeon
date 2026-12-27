package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfMindVision;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.DeminionSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;

public class Deminion extends Mob {
    {
        spriteClass = DeminionSprite.class;

        HP = HT = 60;
        viewDistance = Light.DISTANCE;
        defenseSkill = 24;

        flying = true;

        EXP = 12;
        maxLvl = 26;

        properties.add(Property.DEMONIC);

        loot = new PotionOfMindVision();
        lootChance = 0.4f;
    }


    public int damageRoll() {
        return Random.NormalIntRange( 1, 1 );
    }

    @Override
    public int attackSkill( Char target ) {
        return 30;
    }

    @Override
    public int drRoll() {
        return Random.NormalIntRange(0, 5);
    }

    @Override
    protected String heroKilledMessage() {
        return Messages.capitalize(Messages.get(Deminion.class, "kill"));
    }

    @Override
    public int attackProc(Char enemy, int damage) {
        damage = super.attackProc(enemy, damage);
        if (enemy.isAlive() && enemy.buff(Sigil.class) != null) {
            Buff.prolong(enemy, Sigil.class, Sigil.DURATION);
            AttackBundle.enqueue(enemy, sigilDamage());
        }
        return damage;
    }

    private DamageInfo sigilDamage() {
        return DamageInfo.of(8, DamageType.TRUE, this, new DeminionCritClass())
                .setFloatingTextIcon(FloatingText.CRIT_NO_BLOCK);
    }

    // 只在本次飞行动画内保留目标。中途失去这朵花时不能改为隔墙直击。
    private FireCrystalFlower pendingFlower;

    private void zap() {
        spend( 1f );

        Invisibility.dispel(this);
        FireCrystalFlower flower = pendingFlower;
        pendingFlower = null;
        if (!isActive() || enemy == null || !enemy.isActive()) return;
        if (flower != null) {
            if (canGuide(enemy) && canGuideThrough(flower, enemy)) {
                if (hit(this, flower, true)) {
                    int dmg = Math.round(AscensionChallenge.statModifier(this));
                    flower.damage(DamageInfo.of(dmg, DamageType.MAGICAL, this, new FlowerBolt()));
                } else if (flower.sprite != null) {
                    flower.sprite.showStatus(CharSprite.NEUTRAL, flower.defenseVerb());
                }
            }
            return;
        }

        if (hit( this, enemy, true )) {

            int dmg = Random.NormalIntRange( 1, 1 );
            dmg = Math.round(dmg * AscensionChallenge.statModifier(this));

            boolean marked = enemy.buff(Sigil.class) != null;
            enemy.damage(DamageInfo.of(dmg, DamageType.MAGICAL, this, new MagicMissile()));
            if (enemy.isAlive()) {
                Buff.prolong(enemy, Sigil.class, Sigil.DURATION);
                if (marked) enemy.damage(sigilDamage());
            }

            if (!enemy.isAlive() && enemy == Dungeon.hero) {
                Badges.validateDeathFromEnemyMagic();
                Dungeon.fail( getClass() );
                GLog.n( Messages.get(this, "zap_kill") );
            }
        } else {
            enemy.sprite.showStatus( CharSprite.NEUTRAL,  enemy.defenseVerb() );
        }
    }

    static class FlowerBolt {}

    @Override
    protected Char chooseEnemy() {
        Char selected = super.chooseEnemy();
        // 保留强制目标。普通索敌时，近处的敌人优先于已经盯上的远处猎物。
        if (selected == null || super.canAttack(selected) || buff(Amok.class) != null
                || buff(Terror.class) != null || buff(Dread.class) != null
                || selected.buff(StoneOfAggression.Aggression.class) != null) return selected;
        Char closest = null;
        for (Char ch : Actor.chars()) {
            if (ch == this || ch.alignment == alignment || ch.alignment == Alignment.NEUTRAL
                    || !ch.isActive() || !canSeeEnemy(ch) || isCharmedBy(ch) || !super.canAttack(ch)) continue;
            if (alignment == Alignment.ALLY && ch instanceof Mob
                    && (((Mob) ch).state == ((Mob) ch).PASSIVE || ch.isInvulnerable(getClass()))) continue;
            if (closest == null || distance(ch) < distance(closest)
                    || (distance(ch) == distance(closest) && ch == Dungeon.hero)) closest = ch;
        }
        return closest == null ? selected : closest;
    }

    private boolean canGuide(Char target) {
        return target != null && target.alignment != alignment && fieldOfView != null
                && target.buff(Sigil.class) != null && buff(Amok.class) == null
                && !isCharmedBy(target) && canSeeEnemy(target) && !super.canAttack(target);
    }

    private boolean canGuideThrough(FireCrystalFlower flower, Char target) {
        return flower != target && flower.isActive() && !super.canAttack(flower)
                && flower.buff(StoneOfAggression.Aggression.class) == null
                && !isCharmedBy(flower) && canSeeEnemy(flower)
                && (target == Dungeon.hero ? Dungeon.level.heroFOV[flower.pos]
                    : Dungeon.level.canSeeNow(target, flower.pos))
                && new Ballistica(pos, flower.pos, Ballistica.MAGIC_BOLT).collisionPos == flower.pos
                && flower.canFireAt(target) && flower.canCounter(this);
    }

    // 烙印优先借花，能选多朵时先看总路程，再按格号选择。
    private FireCrystalFlower guideFor(Char target) {
        if (!canGuide(target)) return null;
        FireCrystalFlower best = null;
        float length = Float.MAX_VALUE;
        for (Mob mob : Dungeon.level.mobs) {
            if (!(mob instanceof FireCrystalFlower) || !canGuideThrough((FireCrystalFlower) mob, target)) continue;
            float via = Dungeon.level.trueDistance(pos, mob.pos) + Dungeon.level.trueDistance(mob.pos, target.pos);
            if (best == null || via < length || (via == length && mob.pos < best.pos)) {
                best = (FireCrystalFlower) mob;
                length = via;
            }
        }
        return best;
    }

    private boolean directShot(Char target) {
        return new Ballistica(pos, target.pos, Ballistica.MAGIC_BOLT).collisionPos == target.pos;
    }

    @Override
    protected boolean canAttack(Char enemy) {
        return super.canAttack(enemy) || directShot(enemy) || guideFor(enemy) != null;
    }

    @Override
    protected boolean doAttack(Char enemy) {
        pendingFlower = null;
        if (super.canAttack(enemy)) return super.doAttack(enemy);
        pendingFlower = guideFor(enemy);
        if (pendingFlower == null && !directShot(enemy)) {
            spend(TICK);
            return true;
        }

        Char aim = pendingFlower == null ? enemy : pendingFlower;
        if (sprite != null && (sprite.visible || (aim.sprite != null && aim.sprite.visible))) {
            sprite.zap(aim.pos);
            return false;
        }
        zap();
        return true;
    }

    public void onZapComplete() {
        zap();
        next();
    }

    public static class Sigil extends FlavourBuff implements Hero.Doom {
        public static final float DURATION = 10f;
        {
            type = buffType.NEGATIVE;
            announced = true;
        }
        @Override
        public String icon() {
            return BuffIndicator.DEMON_BRAND;
        }
        @Override
        public float iconFadePercent() {
            return Math.max(0, (DURATION - visualcooldown()) / DURATION);
        }

        @Override
        public void onDeath() {
            Badges.validateDeathFromPoison();

            Dungeon.fail( getClass() );
            GLog.n( Messages.get(this, "ondeath") );
        }
    }

    // 这是为了表明Deminion攻击带有印记的敌人的时候造成了固定的真实伤害
    public static class DeminionCritClass{}
}
