package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class CircleSword extends MeleeWeapon {

    {
        image = ItemSpriteSheet.CIRCLE_SWORD;
        tier = 4;
        RCH = 2;    //extra reach
    }


    @Override
    public int proc(Char attacker, Char defender, int damage) {
		int shieldDamage = 0;
		for (ShieldBuff shield : attacker.buffs(ShieldBuff.class)) {
			shieldDamage += shield.shielding();
			shield.detach();
		}
		damage += shieldDamage;
        new Bomb().explodeMobs(defender.pos, (int) (damage/4f+damage*(0.05f*level())), attacker);
        return super.proc(attacker, defender, damage);
    }

    @Override
    public int damageRoll(Char owner) {
        // 基础伤害 + 持有者护甲/树肤转化为攻击（玩家与怪物行为一致，且这些防御不再生效）
        int dmg = augment.damageFactor(rollWeaponRange(minBeforeArmor(buffedLvl()), maxBeforeArmor(buffedLvl())));

        if (owner instanceof Hero) {
            int exStr = ((Hero) owner).STR() - STRReq();
            if (exStr > 0) {
                dmg += Char.combatRoll(0, exStr);
            }
        }

        Armor arm = (Armor) Char.defendingArmor(owner);
        if (arm != null) {
            dmg += Char.combatRoll(arm.DRMin(), arm.DRMax());
        }
        dmg += Char.combatRoll(0, Barkskin.currentLevel(owner));
        return dmg;
    }

    @Override
    public String statsInfo() {
        if (Dungeon.hero != null && isEquipped(Dungeon.hero)
                && Dungeon.hero.belongings.armor() != null && !hidesArmorBonus()) {
            Armor armor = Dungeon.hero.belongings.armor();
            return Messages.get(this, "stats_desc") + "\n\n" + Messages.get(this, "stats_desc2", armor.displayMinBlock(armor.buffedLvl()), armor.DRMax());
        }
        return Messages.get(this, "stats_desc");
    }

    private boolean hidesArmorBonus() {
        return Dungeon.hero != null && isEquipped(Dungeon.hero)
                && Dungeon.hero.belongings.armor() != null && (!Dungeon.hero.belongings.armor().levelKnown
                || (!levelKnown && Dungeon.hero.hasTalent(Talent.SWORD_SHIELD_KNIGHT)));
    }

    @Override
    protected int displayMin() {
        return hidesArmorBonus() ? minBeforeArmor(buffedVisiblyUpgraded()) : super.displayMin();
    }

    @Override
    protected int displayMax() {
        return hidesArmorBonus() ? maxBeforeArmor(buffedVisiblyUpgraded()) : super.displayMax();
    }

    // 剑盾骑士先由武器决定护甲下限，不能再把该护甲转化的伤害计入基数。
    @Override
    protected int minBeforeArmor(int lvl) {
        return 8 + lvl;
    }

    private int maxBeforeArmor(int lvl) {
        return 20 + 5 * lvl;
    }

    private int armorBonus(int lvl, boolean maximum, boolean preview) {
        if (Dungeon.hero == null || !isEquipped(Dungeon.hero)) return 0;
        Armor armor = Dungeon.hero.belongings.armor();
        if (armor == null) return 0;
        if (maximum) return armor.DRMax();
        if (Dungeon.hero.belongings.equippedWeapon() == this) return armor.DRMin(armor.buffedLvl(), this, lvl);
        return preview ? armor.displayMinBlock(armor.buffedLvl()) : armor.DRMin();
    }

    @Override
    public int min(int lvl) {
        return minBeforeArmor(lvl) + armorBonus(lvl, false, false);
    }

    @Override
    public int max(int lvl) {
        return maxBeforeArmor(lvl) + armorBonus(lvl, true, false);
    }

    @Override
    public int augmentedDamage(int lvl, boolean maximum) {
        // 防御转化发生在武器本体增幅之后，不能再乘一次增幅。
        int base = maximum ? maxBeforeArmor(lvl) : minBeforeArmor(lvl);
        return augment.damageFactor(base) + (hidesArmorBonus() ? 0 : armorBonus(lvl, maximum, true));
    }

}
