package com.shatteredpixel.shatteredpixeldungeon.custom.dict;

import com.shatteredpixel.shatteredpixeldungeon.custom.messages.M;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

public class Dict {

    public static String description(String key) {
        String intro = M.L(Dict.class, key + "_d");
        Class<?>[] group;
        switch (key) {
            case "weapon_ench1": group = Enchantment.common; break;
            case "weapon_ench2": group = Enchantment.uncommon; break;
            case "weapon_ench3": group = Enchantment.rare; break;
            case "weapon_ench4": group = Enchantment.curses; break;
            case "armor_glyph_1": group = Glyph.common; break;
            case "armor_glyph_2": group = Glyph.uncommon; break;
            case "armor_glyph_3": group = Glyph.rare; break;
            case "armor_glyph_4": group = Glyph.curses; break;
            default: return intro;
        }

        String kind;
        if (group == Enchantment.curses || group == Glyph.curses) {
            kind = Messages.get(Item.class, "curse");
        } else if (key.startsWith("weapon_")) {
            kind = Messages.get(Enchantment.class, "enchant");
        } else {
            kind = Messages.get(Glyph.class, "glyph");
        }

        // 嫉妒等附魔会在构造时消耗随机数，查手册时只读取类型对应的文本。
        StringBuilder text = new StringBuilder(intro);
        for (Class<?> type : group) {
            String name = Messages.titleCase(Messages.get(type, "name", kind));
            text.append("\n\n_").append(name).append("_\n").append(Messages.get(type, "desc"));
        }
        return text.toString();
    }

    public static class HeroStat{

    }
}
