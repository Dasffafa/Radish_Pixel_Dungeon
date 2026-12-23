package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

public class Morello extends MeleeWeapon {

    {
        image = ItemSpriteSheet.MORELLO_BOOK;
        tier = 3;
    }

    @Override
    public int min(int lvl) {
        return 2 + lvl * 2;
    }
    @Override
    public int max(int lvl) {
        return 16 + lvl * 2;
    }

    @Override
    public void activate(Char owner) {
        super.activate(owner);
        // 复活保留或拾回背包时只会重新激活装备，不经过主手替换。
        if (owner instanceof Hero && owner == Dungeon.hero && ((Hero) owner).belongings.equippedWeapon() == this
                && owner.buff(MorelloCabala.class) == null) {
            refreshWands((Hero) owner);
        }
    }

    public static void refreshWands(Hero hero) {
        if (hero.belongings.equippedWeapon() instanceof Morello) {
            Buff.affect(hero, MorelloCabala.class);
        } else if (hero.buff(MorelloCabala.class) != null) {
            Buff.detach(hero, MorelloCabala.class);
        } else {
            return;
        }
        for (Wand.Charger charger : hero.buffs(Wand.Charger.class)) {
            charger.wand().refreshChargeBonus();
        }
        updateQuickslot();
    }

    private static int chargeBonus(int level) {
        return 2 + (int)Math.ceil(level * 0.5f);
    }

    @Override
    public String statsInfo() {
        return Messages.get(this, "stats_desc", chargeBonus(levelKnown ? buffedLvl() : 0));
    }

    public static class MorelloCabala extends Buff {

        {
            type = buffType.POSITIVE;
            announced = true;
        }

        public int buffCharge() {
            if (!(target instanceof Hero)) return 0;
            KindOfWeapon weapon = ((Hero) target).belongings.equippedWeapon();
            return weapon instanceof Morello ? chargeBonus(weapon.buffedLvl()) : 0;
        }

        @Override
        public String icon() {
            return BuffIndicator.UPGRADE;
        }

        @Override
        public void tintIcon(Image icon) {
            icon.hardlight(0.2f, 0.6f, 1f);
        }

        @Override
        public String desc() {
            return Messages.get(this, "desc", buffCharge());
        }

    }
}
