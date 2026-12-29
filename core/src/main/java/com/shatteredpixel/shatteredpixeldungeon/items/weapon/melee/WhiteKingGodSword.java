package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Midas;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;

import java.util.ArrayList;

public class WhiteKingGodSword extends MeleeWeapon {

    {
        tier = 3;
        image = ItemSpriteSheet.WHITE_KING_GOD_SWORD;
    }

    @Override
    public int min(int lvl) {
        return 3 + lvl * 2;
    }

    @Override
    public boolean doEquip(Hero hero) {
        if(hero.belongings.weapon instanceof WhiteKingGodSword){
            GLog.n(Messages.get(this, "already_wielding"));
            return false;
        }
        // 装备可能失败（手里是脱不下来的诅咒武器、村正狂热），确认装上了再挂 buff。
        // 没装上却挂着 buff 时，视野里的敌人会被白白标记成「已经被圣剑打过」
        if (super.doEquip(hero)) {
            Buff.affect(hero, OnlyOneEyeAttack.class);
            return true;
        }
        return false;
    }

    @Override
    public boolean doUnequip(Hero hero, boolean collect, boolean single){
        // 同理，圣剑被诅咒卸不下来时 buff 不能摘，否则剑还在手上、效果却没了
        if (super.doUnequip(hero, collect, single)) {
            if(hero.buff(OnlyOneEyeAttack.class) != null)
                hero.buff(OnlyOneEyeAttack.class).detach();
            return true;
        }
        return false;
    }

    @Override
    public int max(int lvl) {
        return 16 + lvl * 3;
    }

    public static class OnlyOneEyeAttack extends Buff {
        {
            type = buffType.POSITIVE;
        }

        @Override
        public boolean act() {
            Hero hero = (Hero) target;
            if (!(hero.belongings.weapon instanceof WhiteKingGodSword)) {
                detach();
                return true;
            }
            WhiteKingGodSword weapon = (WhiteKingGodSword) hero.belongings.weapon;
            for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
                if (!mob.isAlive() || mob.alignment != Char.Alignment.ENEMY
                        || mob.eyeAttack || !Dungeon.level.heroFOV[mob.pos]) {
                    continue;
                }
                FallingSword strike = new FallingSword();
                strike.damage = weapon.fallingDamage(weapon.damageRoll(hero), weapon.buffedLvl());
                strike.weapon = weapon;
                if (strike.scheduleOn(mob)) {
                    mob.eyeAttack = true;
                }
            }
            spend(TICK);
            return true;
        }
    }

    public static class FallingSword extends Buff {
        {
            actPriority = VFX_PRIO;
        }

        private WhiteKingGodSword weapon;
        private String savedWeaponKey;
        private int damage;
        private boolean animated;

        private boolean scheduleOn(Char victim) {
            if (!attachTo(victim)) {
                return false;
            }
            // 英雄可能比楼层更早保存，排入待击时就要让原剑持有标识。
            weapon.seekingKey();
            postpone(TICK);
            return true;
        }

        @Override
        public boolean act() {
            if (!animated && launchVolley()) return false;
            detach();
            Hero hero = Dungeon.hero;
            if (hero != null && hero.isAlive() && target.isActive() && weapon != null) {
                // 楼层和英雄分别反序列化。找回同一把剑才能保留收割层数等附魔状态。
                if (savedWeaponKey != null) {
                    for (Item item : hero.belongings) {
                        if (item instanceof WhiteKingGodSword
                                && savedWeaponKey.equals(((WhiteKingGodSword) item).seekingKey())) {
                            weapon = (WhiteKingGodSword) item;
                            break;
                        }
                    }
                }
                // 濡湿等额外附魔在落剑时会先造成伤害，甚至直接击杀。
                boolean midas = target.alignment == Char.Alignment.ENEMY && weapon.hasEnchant(Midas.class, hero);
                int before = target.HP;
                int enchantedDamage = weapon.proc(hero, target, damage);
                if (target.isAlive()) {
                    target.damage(new DamageInfo(enchantedDamage, DamageType.PHYSICAL_NO_ARMOR, hero, weapon, this)
                            .setFloatingTextIcon(FloatingText.PHYS_DMG_NO_BLOCK));
                }
                if (midas) Midas.awardFallingSword(hero, weapon, before - Math.max(0, target.HP));
            }
            return true;
        }

        // 同一时刻到期的剑一起落下。动画只唤醒行动队列，伤害仍由各自的待击记录结算。
        private boolean launchVolley() {
            ArrayList<Mob> visible = new ArrayList<>();
            for (Mob mob : Dungeon.level.mobs) {
                FallingSword strike = mob.buff(FallingSword.class);
                if (strike == null || strike.animated || strike.cooldown() > 0) continue;
                strike.animated = true;
                if (mob.isActive() && Dungeon.level.heroFOV[mob.pos] && mob.sprite != null
                        && mob.sprite.visible && mob.sprite.parent != null) visible.add(mob);
            }
            if (visible.isEmpty()) return false;
            int[] remaining = {visible.size()};
            Callback landed = () -> {
                if (--remaining[0] == 0) next();
            };
            for (Mob mob : visible) {
                ((MissileSprite) mob.sprite.parent.recycle(MissileSprite.class))
                        .resetFromAbove(mob.pos, new WKNOR(), landed);
            }
            return true;
        }

        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put("damage", damage);
            Bundle weaponState = new Bundle();
            weapon.storeInBundle(weaponState);
            weaponState.remove("quickslotpos");
            bundle.put("weapon", weaponState);
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            damage = bundle.getInt("damage");
            weapon = new WhiteKingGodSword();
            weapon.restoreFromBundle(bundle.getBundle("weapon"));
            savedWeaponKey = weapon.seekingKey();
        }
    }

    private int fallingDamage(int roll, int lvl) {
        float factor = augment == Augment.DAMAGE ? 1.5f : augment == Augment.SPEED ? 0.7f : 1f;
        return Math.round((int) (roll * 0.6f) * factor + 0.1f * lvl);
    }

    @Override
    public String desc() {
        int lvl = buffedVisiblyUpgraded();
        int low = fallingDamage(augment.damageFactor(min(lvl)), lvl);
        int high = fallingDamage(augment.damageFactor(max(lvl)), lvl);
        return Messages.get(this, levelKnown ? "desc" : "typical_desc", low, high);
    }

    public static class WKNOR extends WhiteKingGodSword{
        @Override
        public Emitter emitter() {
            Emitter e = new Emitter();
            e.pos(0, 10);
            e.fillTarget = false;
            e.pour(MagicMissile.MagicParticle.ATTRACTING, 0.05f);
            return e;
        }
    }

}
