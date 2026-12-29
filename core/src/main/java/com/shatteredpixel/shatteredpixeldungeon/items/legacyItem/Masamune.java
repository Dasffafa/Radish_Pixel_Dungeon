package com.shatteredpixel.shatteredpixeldungeon.items.legacyItem;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;

// 正宗
public class Masamune extends MeleeWeapon {
    {
        image = ItemSpriteSheet.KATANA;
        hitSound = Assets.Sounds.HIT;
        hitSoundPitch = 1.1f;
        tier = 1;
    }

    @Override
    public int min(int lvl) {
        return 8+lvl*2;
    }

    @Override
    public int max(int lvl) {
        return 20+lvl*4;
    }


    @Override
    public int proc(Char attacker, Char defender, int damage) {
        if (defender.properties().contains(Char.Property.DEMONIC)
                || defender.properties().contains(Char.Property.UNDEAD)) {
            if (defender.sprite != null) {
                defender.sprite.emitter().start(ShadowParticle.UP, 0.05f, 10 + buffedLvl());
                Sample.INSTANCE.play(Assets.Sounds.BURNING);
            }
            damage = (int) (damage * 1.35f);
        }
        return super.proc(attacker, defender, damage);
    }

    public static boolean heldBy(Char ch) {
        if (!(ch instanceof Hero)) return false;
        Hero hero = (Hero) ch;
        return hero.belongings != null && (hero.belongings.equippedWeapon() instanceof Masamune
                || hero.belongings.secondWep() instanceof Masamune);
    }

    // 装备效果与临时赐福分开维护，旧档也以当前两把武器为准。
    public static void refreshBlessing(Hero hero) {
        if (hero == null || hero.belongings == null) return;
        if (heldBy(hero)) Buff.affect(hero, MasamuneBless.class);
        else Buff.detach(hero, MasamuneBless.class);
    }

    @Override
    public void activate(Char ch) {
        super.activate(ch);
        if (ch instanceof Hero) refreshBlessing((Hero) ch);
    }

    @Override
    public boolean doUnequip(Hero hero, boolean collect, boolean single) {
        if (!super.doUnequip(hero, collect, single)) return false;
        refreshBlessing(hero);
        return true;
    }

    public static class MasamuneBless extends Buff {
        {
            type = buffType.POSITIVE;
            announced = true;
        }

        @Override
        public void detach() {
            super.detach();
            updateQuickslot();
        }

        @Override
        public String icon() {
            return BuffIndicator.BLESS;
        }

        @Override
        public void tintIcon(Image icon) {
            icon.hardlight(0.2f, 0.6f, 1f);
        }

    }
}
