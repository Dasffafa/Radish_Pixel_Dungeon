package com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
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
                desc += Messages.get(this, "desc_plus", WandOfCorret.baseSmiteDamage());
            } else {
                desc += Messages.get(this, "desc", WandOfCorret.baseSmiteDamage());
            }
            return desc;
        }
    }

    public static class LIGHTIMUEE extends RectorSkills {
        public static int baseVitae(boolean battlePriest) {
            int perRegion = battlePriest ? 12 : 8;
            return Dungeon.ruleDepth() < 5 ? perRegion / 2 : Dungeon.ruleDepth() / 5 * perRegion;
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
            String desc = "";
            int level = baseVitae(false);

            if(Dungeon.hero.hasSubClass(HeroSubClasses.BATTLEPREIST)){
                desc += Messages.get(this, "desc_plus", baseVitae(true), Dungeon.ruleDepth()+10,Dungeon.ruleDepth()/5 * 4);
            }  else {
                desc += Messages.get(this, "desc",level, Dungeon.ruleDepth()+10);
            }

            return desc;
        }
    }

    public static class CLEAN extends RectorSkills {
        {
            image = ItemSpriteSheet.CLEAN;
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
