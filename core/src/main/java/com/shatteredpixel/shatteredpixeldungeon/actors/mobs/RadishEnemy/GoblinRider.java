package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.GoldenKey;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Rlyeh;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.FishingSpear;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.GoblinRiderSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * 哥布林骑手：一区跆拳洞穴（苔藓分支第 2 层）的小 Boss。
 *
 * 远程：投掷长矛，伤害略高于石子（3~6）。
 * 近战：与坐骑青蛙一起攻击（哥布林 2~3 + 青蛙 1~5）。
 * 掉落：3 只捕鱼矛 + 金钥匙。
 */
public class GoblinRider extends Goblin {

    {
        spriteClass = GoblinRiderSprite.class;

        // 在普通哥布林（HP 20、命中 14）基础上上调
        HP = HT = 26;
        defenseSkill = 5;

        EXP = 8;
        maxLvl = 12;

        loot = null;
        lootChance = 0f;
    }

    private static final String SPEARREMAIN = "SpearRemain";
    private static final String KEY_DROPPED = "key_dropped";
    private int spearRemain = 3;
    private boolean keyDropped;

    // 本次攻击是否为远程投矛（由 doAttack 设置，onZapComplete 读取）
    private boolean rangedAttack = false;
    // 本次投矛的落点（doAttack 时就算好，动画结束后直接用，避免 enemy 中途失效）
    private int spearCell = -1;

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(SPEARREMAIN, spearRemain);
        bundle.put(KEY_DROPPED, keyDropped);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        spearRemain = bundle.getInt(SPEARREMAIN);
        keyDropped = bundle.getBoolean(KEY_DROPPED);
    }

    @Override
    public int damageRoll() {
        // 哥布林 2~3 + 青蛙 1~5，一起打一次
        return Random.NormalIntRange(2, 3) + Char.combatRoll(1, 5);
    }

    @Override
    public int attackSkill(Char target) {
        return 16;
    }

    @Override
    public int drRoll() {
        return Random.NormalIntRange(1, 4) + Char.combatRoll(0, 2);
    }

    // 骑手投的是长矛而不是石头。canAttack 沿用 Goblin 的写法（父类判定 || canThrowAt），
    // 这样相邻、挑战装备的武器距离、精英的额外攻击距离都不会被覆写丢掉
    @Override
    protected boolean canThrowAt(Char enemy) {
        return spearRemain > 0
                && new Ballistica(pos, enemy.pos, Ballistica.PROJECTILE).collisionPos == enemy.pos;
    }

    /**
     * 近战走标准流程（sprite.attack），远程走投矛流程（sprite.zap）。
     * 可见的投矛要等飞行结束才结算；视野外不等待动画。
     */
    @Override
    protected boolean doAttack(Char enemy) {
        boolean visible = sprite != null && sprite.parent != null && (sprite.visible || (enemy.sprite != null && enemy.sprite.visible));

        // 相邻，或矛已投完 / 弹道被挡但仍在攻击距离内（精英的隔空攻击）：近战
        if (Dungeon.level.adjacent(pos, enemy.pos) || !canThrowAt(enemy)) {
            rangedAttack = false;
            if (windUpWeapon()) return true;
            if (visible) {
                sprite.attack(enemy.pos);
                return false;
            } else {
                attack(enemy);
                Invisibility.dispel(this);
                spend(attackDelay());
                return true;
            }
        }

        // 远程投矛
        rangedAttack = true;
        spearRemain = Math.max(spearRemain - 1, 0);
        spearCell = new Ballistica(pos, enemy.pos, Ballistica.PROJECTILE).collisionPos;
        if (visible) {
            sprite.zap(enemy.pos);
            return false;
        } else {
            resolveSpear(spearCell, new FishingSpear());
            spearCell = -1;
            Invisibility.dispel(this);
            spend(attackDelay());
            rangedAttack = false;
            return true;
        }
    }

    @Override
    public void onAttackComplete() {
        if (rangedAttack) {
            // 远程分支理论上不会走到这里，保底结算，避免回合不结束
            onZapComplete();
        } else {
            super.onAttackComplete();
        }
    }

    @Override
    public void onZapComplete() {
        if (!rangedAttack || spearCell < 0) return;
        int cell = spearCell;
        spearCell = -1;
        FishingSpear spear = new FishingSpear();
        if (sprite == null || sprite.parent == null) {
            landSpear(cell, spear);
        } else {
            // 绑定固定落点，不依赖目标精灵存活。重复的出手回调不能再发射第二支矛。
            ((MissileSprite) sprite.parent.recycle(MissileSprite.class)).reset(
                    sprite, cell, spear, () -> landSpear(cell, spear));
        }
    }

    private void landSpear(int cell, FishingSpear spear) {
        if (!rangedAttack) return;
        rangedAttack = false;
        resolveSpear(cell, spear);
        Invisibility.dispel(this);
        spend(attackDelay());
        next();
    }

    private void resolveSpear(int cell, FishingSpear spear) {
        if (!isAlive()) return;

        Char target = Actor.findChar(cell);
        if (target == null || !target.isAlive() || target == this || target.alignment == alignment) {
            return;
        }

        if (projectileHit(target, spear)) {
            int dmg = Random.NormalIntRange(3, 6);
            dmg = Math.round(dmg * AscensionChallenge.statModifier(this));
            if (Rlyeh.reflect(this, target, dmg)) return;
            dmg = target.defenseProc(this, dmg);
            target.damage(DamageInfo.of(dmg, DamageType.PHYSICAL, this, spear));

            if (!target.isAlive() && target == Dungeon.hero) {
                Dungeon.fail(getClass());
                GLog.n(Messages.get(this, "kill"));
            }
        }
    }

    @Override
    public void die(Object cause) {
        if (!Dungeon.level.mobs.contains(this)) return;
        for (int i = 0; i < 3; i++) {
            Dungeon.level.drop(new FishingSpear(), pos).sprite.drop();
        }
        super.die(cause);
    }

    @Override
    public void rollToDropLoot() {
        super.rollToDropLoot();
        // 腐化会当场结算掉落，之后骑手可能跟随英雄离开本层。
        dropKey(pos);
    }

    @Override
    public void destroy() {
        // 恐惧驱离和诅咒法杖变羊会跳过死亡掉落。
        boolean present = Dungeon.level.mobs.contains(this);
        super.destroy();
        if (present) dropKey(pos);
    }

    public void dropKey(int cell) {
        if (keyDropped) return;
        keyDropped = true;
        if (Dungeon.level.pit[cell]) cell = Dungeon.level.entrance();
        Dungeon.level.drop(new GoldenKey(Dungeon.depth), cell).sprite.drop();
    }

    public void clearKey() {
        keyDropped = true;
    }

    @Override
    public String description() {
        return Messages.get(this, "desc");
    }

    @Override
    protected String heroKilledMessage() {
        return Messages.capitalize(Messages.get(GoblinRider.class, "kill"));
    }
}
