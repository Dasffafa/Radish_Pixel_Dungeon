package com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlessAWP;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class ScrollOfBlessGoTend extends Scroll {

    {
        image = ItemSpriteSheet.BLESS_SCROLL;
        unique = true;
    }

    @Override
    public boolean isIdentified() {
        return true;
    }

    @Override
    public boolean isKnown() {
        return true;
    }

    @Override
    public void doRead() {
        detach(curUser.belongings.backpack);
        Buff.affect(curUser, BlessAWP.WeaponGetReady.class).set(100, 1);
        Buff.affect(curUser, BlessAWP.ArmorGetReady.class).set(100, 1);
        identify();
        curUser.sprite.emitter().start(Speck.factory(Speck.UP), 0.2f, 3);
        readAnimation();
    }
}
