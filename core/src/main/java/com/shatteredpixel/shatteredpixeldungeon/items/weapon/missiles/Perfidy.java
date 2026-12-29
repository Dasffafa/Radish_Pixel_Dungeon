package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector.Belief;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class Perfidy extends MissileWeapon {
    {
        image = ItemSpriteSheet.SPIRIT_ALT_ARROW;
        hitSound = Assets.Sounds.HIT;
        hitSoundPitch = 1.1f;

        bones = false;

        tier = 1;
        baseUses = 1;
        sticky = false;
    }

    public static int initialBleeding() {
        return Dungeon.floorScalingDepth() + 3;
    }

    @Override
    public String info() {
        // 背信弃义只借用投掷动作，消耗信仰，不作普通投武的命中、伤害和耐久判定。
        return desc();
    }

    @Override
    public void doThrow( Hero hero ) {
        GameScene.selectCell(throwerx);
    }

    @Override
    protected void onThrow(int cell) {

    }

    public static CellSelector.Listener throwerx = new CellSelector.Listener() {
        @Override
        public void onSelect( Integer target ) {
            if (target != null && curItem instanceof Perfidy) {
                Belief belief = curUser.buff(Belief.class);
                if (belief == null || !belief.payFor(Belief.SkillList.BACK)) return;
                if (!curUser.hasSubClass(HeroSubClasses.REDCARDINAL)) curUser.spend(1f);
                curItem.castOnlyEnemy( curUser, target );
            }
        }
        @Override
        public String prompt() {
            return Messages.get(Item.class, "prompt");
        }
    };

    @Override
    public int damageRoll(Char owner) {
        return 0;
    }

    @Override
    public int value() {
        return 0;
    }

    @Override
    public int min() {
        return 0;
    }
    @Override
    public int max() {
        return 0;
    }
}
