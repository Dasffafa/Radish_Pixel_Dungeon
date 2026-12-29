package com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator;

import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.*;
import com.watabou.utils.Bundle;

import java.util.Arrays;

// 两种测试生成器原本只保存滑块编号。罕见附魔退役后，旧编号不能直接用作新池下标。
final class RareEnchantSelection {
    private static final Class<?>[] OLD_RARE = {
            Corrupting.class, Grim.class, Vampiric.class, Striking.class, Euphoria.class,
            Survival.class, Jealousy.class, Refined.class, Reversal.class,
            Saturation.class, Harmony.class, Meteor.class, SoulRend.class, VoidRift.class
    };

    static void store(Bundle bundle, int rarity, int id) {
        if (rarity == 3) {
            bundle.put("rare_enchantment", Enchantment.rare[Math.max(0, Math.min(id, Enchantment.rare.length - 1))]);
        }
    }

    static int restore(Bundle bundle, int rarity) {
        int id = bundle.getInt("enchant_id");
        if (rarity != 3) return id;
        Class<?> choice = bundle.contains("rare_enchantment") ? bundle.getClass("rare_enchantment")
                : id >= 0 && id < OLD_RARE.length ? OLD_RARE[id] : null;
        return Arrays.asList(Enchantment.rare).indexOf(choice);
    }
}
