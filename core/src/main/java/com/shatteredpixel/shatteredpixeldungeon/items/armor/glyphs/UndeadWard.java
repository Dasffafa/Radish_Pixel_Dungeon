package com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.damage.IncomingDamageModifier;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

/** 安魂与邪秽共同抵挡亡灵、恶魔的攻击，特殊效果由各自的刻印处理。 */
abstract class UndeadWard extends Armor.Glyph implements IncomingDamageModifier {

    static boolean appliesTo(Char attacker) {
        return attacker != null && (Char.hasProp(attacker, Char.Property.UNDEAD)
                || Char.hasProp(attacker, Char.Property.DEMONIC));
    }

    // 五倍强度以上平滑降低收益。保留基础减伤三成，单戴 +15 奥术时约减免八成。
    private static float incoming(float power) {
        if (power > 5f) power = 5f + 4f * (float)Math.log1p((power - 5f) / 4f);
        return 0.7f / (0.7f + 0.3f * power);
    }

    @Override
    public int proc(Armor armor, Char attacker, Char defender, int damage) {
        if (damage <= 0 || !appliesTo(attacker)) return damage;
        return Math.max(1, Math.round(damage * incoming(procChanceMultiplier(defender))));
    }

    // 死亡凝视、暗影弹等直接造成伤害，不会触发普通攻击的 defenseProc。
    @Override
    public int onAllCalculationFinished(int damage, DamageInfo info) {
        DamageType type = info.getType();
        if (damage <= 0 || (type != DamageType.MAGICAL && type != DamageType.HOLY
                && type != DamageType.WATER && !type.isElemental())) return damage;
        Char wearer = armor == null ? null : armor.wearer;
        Char caster = info.getDirectAttacker();
        if (wearer == null || caster == null || caster == wearer || info.defenseProcessedFor(wearer)
                || wearer.buff(MagicImmune.class) != null) return damage;
        return proc(armor, caster, wearer, damage);
    }

    @Override
    public String desc() {
        float power = descriptionPower();
        return power == 1f ? super.desc()
                : Messages.get(this, "active_desc", Messages.decimalFormat("0.##", 100f * (1f - incoming(power))));
    }
}
