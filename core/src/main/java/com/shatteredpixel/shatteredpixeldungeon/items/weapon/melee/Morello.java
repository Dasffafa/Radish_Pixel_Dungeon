package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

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
    public boolean doEquip(Hero hero) {
        if (!super.doEquip(hero)) return false;
        Buff.affect(hero, MorelloCabala.class);
        refreshWands(hero);
        return true;
    }

    @Override
    public boolean doUnequip(Hero hero, boolean collect, boolean single) {
        if (!super.doUnequip(hero, collect, single)) return false;
        Buff.detach(hero, MorelloCabala.class);
        refreshWands(hero);
        return true;
    }

    public static void refreshWands(Hero hero) {
        for (Wand.Charger charger : hero.buffs(Wand.Charger.class)) {
            charger.wand().refreshMorello();
        }
        updateQuickslot();
    }

    public static class MorelloCabala extends Buff {

        {
            type = buffType.POSITIVE;
            announced = true;
        }

        public int buffCharge() {
            if (!(target instanceof Hero)) return 0;
            KindOfWeapon weapon = ((Hero) target).belongings.weapon;
            return weapon instanceof Morello ? 2 + (int)Math.ceil(weapon.buffedLvl() * 0.5f) : 0;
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
