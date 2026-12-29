package com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.VitaeBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Perfidy;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.YetWand.HolyLand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.YetWand.WandOfCorret;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class RectorSkills extends Item {

    public static class CORRECT extends RectorSkills {
        {
            image = ItemSpriteSheet.CORRECT;
        }

        @Override
        public String name(){
            String name = "";
            if(Dungeon.hero.hasSubClass(HeroSubClasses.BATTLEPREIST)){
                name += Messages.get(this, "name_plus");
            }  else {
                name += Messages.get(this, "name");
            }
            return name;
        }

        @Override
        public String desc() {
            String desc = "";
            if(Dungeon.hero.hasSubClass(HeroSubClasses.BATTLEPREIST)){
                desc += Messages.get(this, "desc_plus", WandOfCorret.smiteDamage());
            } else {
                desc += Messages.get(this, "desc", WandOfCorret.smiteDamage());
            }
            return desc;
        }
    }

    public static class LIGHTIMUEE extends RectorSkills {
        public static int baseVitae(boolean battlePriest) {
            int perRegion = battlePriest ? 12 : 8;
            return Dungeon.floorScalingDepth() < 5 ? perRegion / 2 : Dungeon.floorScalingDepth() / 5 * perRegion;
        }

        static int vitae(boolean battlePriest) {
            int base = baseVitae(battlePriest);
            // 保持原有的低血量临时生命加成，生命坚壁由 VitaeBuff 统一计入。
            return Belief.desperatePrayer(1) ? (base + 8) * 3 / 2 : base;
        }

        static int stamina() {
            int duration = Dungeon.floorScalingDepth() + 10;
            return Belief.desperatePrayer(1) ? Math.round(duration * 1.5f) : duration;
        }

        static int adrenaline() {
            return Dungeon.floorScalingDepth() / 5 * 4;
        }

        {
            image = ItemSpriteSheet.LIGHTIMUEE;
        }


        @Override
        public String name(){
            String name = "";
            if(Dungeon.hero.hasSubClass(HeroSubClasses.BATTLEPREIST)){
                name += Messages.get(this, "name_plus");
            }  else {
                name += Messages.get(this, "name");
            }
            return name;
        }

        @Override
        public String desc() {
            boolean battle = Dungeon.hero.hasSubClass(HeroSubClasses.BATTLEPREIST);
            int amount = VitaeBuff.withTalentBonus(vitae(battle));
            return battle ? Messages.get(this, "desc_plus", amount, stamina(), adrenaline())
                    : Messages.get(this, "desc", amount, stamina());
        }
    }

    public static class CLEAN extends RectorSkills {
        {
            image = ItemSpriteSheet.CLEAN;
        }

        @Override
        public String desc() {
            return Belief.desperatePrayer(2) ? Messages.get(this, "empowered") : super.desc();
        }
    }

    public static class PRAYERS extends RectorSkills {
        {
            image = ItemSpriteSheet.PRAYERS;
        }
    }

    public static class BLESS extends RectorSkills {
        {
            image = ItemSpriteSheet.BLESS;
        }
    }

    //RED
    public static class HOLYFIRE extends RectorSkills {
        {
            image = ItemSpriteSheet.HOLYFIRE;
        }
    }

    public static class HOLYLAND extends RectorSkills {
        {
            image = ItemSpriteSheet.HOLYLAND;
        }
        public String desc(){
            return Messages.get(this, "desc", radius(),HolyLand.damagePerTick());
        }

        private String radius() {
            String string;
            switch (Dungeon.hero.pointsInTalent(Talent.SKY_TOWER)) {
                case 1:
                   string = Messages.get(this, "radius1");
                   break;
                case 2:
                    string = Messages.get(this, "radius2");
                    break;
                case 3:
                    string = Messages.get(this, "radius3");
                    break;
                default:
                    string = Messages.get(this, "radius0");
                    break;
            }
            return string;
        }
    }

    //DEAD
    public static class APOWER extends RectorSkills {
        {
            image = ItemSpriteSheet.APOWER;
        }
    }

    public static class BACKMESSAGE extends RectorSkills {
        {
            image = ItemSpriteSheet.BACKMESSAGE;
        }

        @Override
        public String desc() {
            return Messages.get(this, "desc", Perfidy.initialBleeding());
        }
    }

    public static class DEADMODE extends RectorSkills {
        {
            image = ItemSpriteSheet.DEADMODE;
        }
    }

    //MODE SWITCH
    public static class DEADMODE_X extends RectorSkills {
        {
            image = ItemSpriteSheet.DEADMODE;
        }
    }

    public static class NORMALMODE_X extends RectorSkills {
        {
            image = ItemSpriteSheet.BLESS;
        }
    }

}
