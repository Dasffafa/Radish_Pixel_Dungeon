package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class LightKing extends Trinket {

    {
        image = ItemSpriteSheet.LIGHT_KING;
    }

    @Override
    protected int upgradeEnergyCost() {
        return 6+2*level();
    }

    @Override
    public ItemSprite.Glowing glowing() {
        return new ItemSprite.Glowing(0x00CCCC, 1f);
    }

    private static final int[] BONUS = {25, 33, 41, 50};

    private int rank() {
        return Math.max(0, Math.min(3, buffedLvl()));
    }

    private static int threshold(int rank) {
        return 90 - 5 * rank;
    }

    private static boolean bright(Hero hero, int rank) {
        return hero != null && hero.HT > 0 && hero.HP * 100L >= hero.HT * (long) threshold(rank);
    }

    public int modifyDamage(Hero hero, int damage) {
        if (damage <= 0) return damage;
        int rank = rank();
        float factor = (100 + BONUS[rank]) / 100f;
        // 生命不足时用原倍率作除数，不能直接减去同一百分比。
        if (!bright(hero, rank)) return Math.round(damage / factor);
        return damage + Math.max(1, Math.round(damage * factor - damage));
    }

    @Override
    public String statsDesc() {
        int rank = isIdentified() ? rank() : 0;
        int bonus = BONUS[rank];
        int penalty = Math.round(100f * bonus / (100 + bonus));
        String text = Messages.get(this, isIdentified() ? "stats_desc" : "typical_stats_desc",
                threshold(rank), bonus, penalty);
        if (Dungeon.hero != null && Dungeon.hero.belongings.contains(this)) {
            text += "\n\n" + Messages.get(this, bright(Dungeon.hero, rank) ? "stats_desc_yes" : "stats_desc_no");
        }
        return text;
    }
}
