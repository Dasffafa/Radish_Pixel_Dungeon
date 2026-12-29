package com.shatteredpixel.shatteredpixeldungeon.items.rings;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

import java.text.DecimalFormat;

public class RingOfKing extends Ring {

    {
        icon = ItemSpriteSheet.Icons.RING_KING;
    }

    public String statsInfo() {
        if (isIdentified()){
            if (Dungeon.hero != null && isEquipped(Dungeon.hero)) {
                int cost = Dungeon.hero.buff(MagicImmune.class) == null ? strengthCost() : 0;
                int bonus = Dungeon.hero.buff(Degrade.class) == null ? cost : 0;
                return Messages.get(this, "stats", bonus, cost);
            }
            return Messages.get(this, "stats", soloBonus(), soloBonus());
        } else {
            return Messages.get(this, "typical_stats", 1, new DecimalFormat("#.##").format(1f));
        }
    }

    @Override
    public String upgradeStat1(int level) {
        if (cursed && cursedKnown) level = Math.min(-1, level-3);
        return Integer.toString(level+1);
    }

    @Override
    public String upgradeStat2(int level) {
        if (cursed && cursedKnown) level = Math.min(-1, level-3);
        return Integer.toString(level+1);
    }

    @Override
    protected RingBuff buff( ) {
        return new KingUpdate();
    }

    public static int updateMultiplier(Char target) {
        return target.buff(Degrade.class) == null ? strengthModifier(target) : 0;
    }

    public static int strengthModifier(Char target) {
        return getBuffedBonus(target, KingUpdate.class);
    }

    private int strengthCost() {
        return bonusAt(gearLevel(LevelUse.STRENGTH));
    }

    public class KingUpdate extends RingBuff {
        @Override
        public int buffedLvl() {
            // 降级只暂停装备等级加成，力量代价仍取未降级时的数值。
            return strengthCost();
        }
    }

}
