package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.IncomingDamageModifier;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Random;

/**
 * 标记（特殊学派）：持续20回合，期间目标每次受到伤害时额外受到7-11点伤害。
 */
public class MarkDebuff extends FlavourBuff implements IncomingDamageModifier {

    {
        type = buffType.NEGATIVE;
        announced = true;
    }

    @Override
    public float rawAddFlat(int dmg, DamageInfo info) {
        return Random.IntRange(7, 11);
    }

    @Override
    public String icon() {
        return BuffIndicator.MARK;
    }

    @Override
    public String desc() {
        return Messages.get(this, "desc", (int) visualcooldown());
    }
}
