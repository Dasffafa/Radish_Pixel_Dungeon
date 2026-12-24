package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfMindVision;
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

    private void zap() {
        spend( 1f );

        Invisibility.dispel(this);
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

    @Override
    protected boolean canAttack( Char enemy ) {
        // 相邻、挑战装备的武器距离、精英（索敌 / 巨型）的额外攻击距离都由父类判定
        return super.canAttack( enemy )
                || new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos == enemy.pos;
    }

    protected boolean doAttack(Char enemy ) {

        // 弹道被挡住还能进到这里，说明是靠父类的攻击距离够到的，和相邻一样走普通攻击
        if (Dungeon.level.adjacent( pos, enemy.pos )
                || new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos != enemy.pos) {

            return super.doAttack( enemy );

        } else {

            if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
                sprite.zap( enemy.pos );
                return false;
            } else {
                zap();
                return true;
            }
        }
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
