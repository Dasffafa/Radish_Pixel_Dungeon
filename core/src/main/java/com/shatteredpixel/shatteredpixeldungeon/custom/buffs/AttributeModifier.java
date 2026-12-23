package com.shatteredpixel.shatteredpixeldungeon.custom.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.custom.utils.GME;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.IncomingDamageModifier;
import com.shatteredpixel.shatteredpixeldungeon.events.HitCheckEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class AttributeModifier extends FlavourBuff implements IncomingDamageModifier {
    {
        type = buffType.NEUTRAL;
        announced = true;
    }

    public float atk_m = 1f;
    public float def_m = 1f;
    public float acc_m = 1f;
    public float eva_m = 1f;
    public float dmg_m = 1f;
    public float hp_m =  1f;
    public float atk_l = 0f;
    public float def_l = 0f;
    public float acc_l = 0f;
    public float eva_l = 0f;
    public float dmg_l = 0f;
    public float hp_l =  0f;
    public int orig_HT = -1;

    public void merge(AttributeModifier another){
        atk_m *= another.atk_m;
        def_m *= another.def_m;
        acc_m *= another.acc_m;
        eva_m *= another.eva_m;
        dmg_m *= another.dmg_m;
        hp_m  *= another.hp_m;
        atk_l += another.atk_l;
        def_l += another.def_l;
        acc_l += another.acc_l;
        eva_l += another.eva_l;
        dmg_l += another.dmg_l;
        hp_l  += another.hp_l;
    }

    public static AttributeModifier active(Char ch) {
        return ch instanceof Mob && Dungeon.isChallenged(Challenges.TEST_MODE)
                ? ch.buff(AttributeModifier.class) : null;
    }

    @SubscribeEvent(event = HitCheckEvent.class, priority = 0)
    public static void onHitCheck(HitCheckEvent event) {
        AttributeModifier attacker = active(event.getAttacker());
        AttributeModifier defender = active(event.getDefender());
        if (attacker != null && event.getAccuracy() < Char.INFINITE_ACCURACY) {
            event.setAccuracy(Math.max(0, attacker.affectAcc(event.getAccuracy())));
        }
        if (defender != null && event.getEvasion() < Char.INFINITE_EVASION) {
            event.setEvasion(Math.max(0, defender.affectEva(event.getEvasion())));
        }
    }

    @Override
    public int onAllCalculationFinished(int damage, DamageInfo info) {
        // 护盾之前调节实际承伤。完全格挡、免疫和不受伤害限制的结算不加固定伤害。
        if (damage <= 0 || info.ignoresDamageLimits() || active(target) != this
                || (dmg_m == 1f && dmg_l == 0f)) return damage;
        return Math.max(0, affectDmg(damage));
    }

    public int affectAtk(float attackPower){
        return GME.accurateRound(attackPower * atk_m + atk_l);
    }

    public int affectDef(float defensePower){
        return GME.accurateRound(defensePower * def_m + def_l);
    }

    public float affectAcc(float accuracy){
        return accuracy * acc_m + acc_l;
    }

    public float affectEva(float evasion){
        return evasion * eva_m + eva_l;
    }

    public int affectDmg(float damage){
        return GME.accurateRound(damage * dmg_m + dmg_l);
    }

    public void affectHp(Char ch){
        if (orig_HT < 0) orig_HT = ch.HT;
        scaleHealth(ch, Math.max(1, (int) (orig_HT * hp_m + hp_l)));
    }

    public void setHPBack(Char ch){
        if (orig_HT > 0) scaleHealth(ch, orig_HT);
    }

    private void scaleHealth(Char ch, int max) {
        // 读档会恢复调整后的生命上限。同一数值不再舍入，避免每次加载改变当前生命。
        if (ch.HT == max) return;
        if (ch.HP > 0 && ch.HT > 0) {
            ch.HP = Math.max(1, GME.accurateRound((float) ch.HP / ch.HT * max));
        }
        ch.HT = max;
    }

    public AttributeModifier setAtk(float m, float l){
        atk_m = m; atk_l = l;
        return this;
    }

    public AttributeModifier setDef(float m, float l){
        def_m = m; def_l = l;
        return this;
    }

    public AttributeModifier setAcc(float m, float l){
        acc_m = m; acc_l = l;
        return this;
    }

    public AttributeModifier setEva(float m, float l){
        eva_m = m; eva_l = l;
        return this;
    }

    public AttributeModifier setDmg(float m, float l){
        dmg_m = m; dmg_l = l;
        return this;
    }

    public AttributeModifier setHP(float m, float l){
        hp_m = m; hp_l = l;
        if(target != null){
            affectHp(target);
        }
        return this;
    }

    public AttributeModifier setAll(float[] mul, float[] add){
        atk_m = mul[0];
        def_m = mul[1];
        acc_m = mul[2];
        eva_m = mul[3];
        dmg_m = mul[4];
        hp_m = mul[5];
        atk_l = add[0];
        def_l = add[1];
        acc_l = add[2];
        eva_l = add[3];
        dmg_l = add[4];
        hp_l = add[5];
        if(target != null){
            affectHp(target);
        }
        return this;
    }

    @Override
    public boolean attachTo(Char target) {
        for(Buff b: target.buffs()){
            if(b instanceof AttributeModifier){
                merge((AttributeModifier) b);
                b.detach();
            }
        }
        boolean ret_val = super.attachTo(target);
        if (ret_val && orig_HT < 0) {
            affectHp(target);
        }
        return ret_val;
    }

    @Override
    public void detach() {
        setHPBack(target);
        super.detach();
    }

    @Override
    public String icon() {
        return BuffIndicator.COMBO;
    }

    @Override
    public String toString() {
        return Messages.get(this, "name");
    }

    // 倍率允许低至 0.0001，加值范围为正负一百万，固定两位小数会显示为零或溢出按钮。
    public static String displayValue(float value, boolean signed) {
        if (value == 0f) return signed ? "+0" : "0";
        float magnitude = Math.abs(value);
        String digits = Messages.decimalFormat(magnitude < 0.0001f ? "0.##E0" : "0.####", magnitude);
        return (value < 0 ? "-" : signed ? "+" : "") + digits;
    }

    public static String describe(Object source, float[] factors, float[] offsets, Char subject) {
        Object[] values = new Object[subject == null ? 12 : 14];
        for (int i = 0; i < 6; i++) {
            values[2 * i] = displayValue(factors[i], false);
            values[2 * i + 1] = displayValue(offsets[i], true);
        }
        if (subject != null) {
            values[12] = subject.HP;
            values[13] = subject.HT;
        }
        return Messages.get(source, "desc", values);
    }

    @Override
    public String desc() {
        if (target == null) return Messages.get(this, "journal_desc");
        return describe(this, new float[]{atk_m, def_m, acc_m, eva_m, dmg_m, hp_m},
                new float[]{atk_l, def_l, acc_l, eva_l, dmg_l, hp_l}, target);
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put("atk_mul", atk_m);
        bundle.put("def_mul", def_m);
        bundle.put("acc_mul", acc_m);
        bundle.put("eva_mul", eva_m);
        bundle.put("dmg_mul", dmg_m);
        bundle.put("hp_mul", hp_m);
        bundle.put("atk_lin", atk_l);
        bundle.put("def_lin", def_l);
        bundle.put("acc_lin", acc_l);
        bundle.put("eva_lin", eva_l);
        bundle.put("dmg_lin", dmg_l);
        bundle.put("hp_lin", hp_l);
        bundle.put("orig_hp", orig_HT);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        atk_m = bundle.getFloat("atk_mul");
        def_m = bundle.getFloat("def_mul");
        acc_m = bundle.getFloat("acc_mul");
        eva_m = bundle.getFloat("eva_mul");
        dmg_m = bundle.getFloat("dmg_mul");
        hp_m  = bundle.getFloat("hp_mul");
        atk_l = bundle.getFloat("atk_lin");
        def_l = bundle.getFloat("def_lin");
        acc_l = bundle.getFloat("acc_lin");
        eva_l = bundle.getFloat("eva_lin");
        dmg_l = bundle.getFloat("dmg_lin");
        hp_l  = bundle.getFloat("hp_lin");
        orig_HT = bundle.getInt("orig_hp");
    }
}
