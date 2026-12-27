package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class LongStick extends MeleeWeapon {

    //TODO 待添加
    {
        image = ItemSpriteSheet.LONG_STARK;
        tier = 3;
        ACC = 1;
        DLY = 1;
    }

    @Override
    public int min(int lvl) {
        return 4+lvl;
    }

    @Override
    public int max(int lvl) {
        return 20 + lvl * 4;
    }

    private float evasionBonus(Char owner) {
        // 只读英雄的常态闪避，不用虚构的攻击者触发反击检查。
        float bonus = owner instanceof Hero ? owner.defenseSkill(null) - ((Hero) owner).lvl
                                           : owner.defenseSkill(new Rat());
        return Math.min(1f, Math.max(0, bonus) * 0.01f);
    }

    @Override
    public float delayFactor(Char owner, boolean preview) {
        float bonus = evasionBonus(owner);
        float delay = baseDelay(owner) * (1f / speedMultiplier(owner)) - bonus;
        return Math.max(delay, 0.1f);
    }


    @Override
    public float critChanceBonus(Char attacker, Char defender, boolean surprise) {
        return attacker.defenseSkill(attacker);
    }

    @Override
    public float accuracyFactor(Char owner, Char target) {
        float bonus = evasionBonus(owner);
        return super.accuracyFactor(owner,target) + bonus;
    }
}


