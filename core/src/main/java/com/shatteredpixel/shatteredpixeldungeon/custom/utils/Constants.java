package com.shatteredpixel.shatteredpixeldungeon.custom.utils;

import com.watabou.noosa.Game;

public class Constants {
    //public static Group parent = Dungeon.hero.sprite.parent;

    public static boolean gameIsAndroid(){
        return Game.platform.getClass().getSimpleName().contains("Android");
    }
}
