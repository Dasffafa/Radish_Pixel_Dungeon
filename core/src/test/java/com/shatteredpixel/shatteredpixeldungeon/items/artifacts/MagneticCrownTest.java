package com.shatteredpixel.shatteredpixeldungeon.items.artifacts;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Golem;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.utils.PathFinder;
import org.junit.*;

import java.util.Arrays;

import static org.junit.Assert.*;

public class MagneticCrownTest {
    private final Level previous = Dungeon.level;
    private static String version;

    @BeforeClass
    public static void initialize() {
        version = Game.version;
        Game.version = "test";
        GdxNativesLoader.load();
        TextureCache.put(Assets.Effects.TEXT_ICONS,
                new SmartTexture(new Pixmap(256, 256, Pixmap.Format.RGBA8888)) {
                    @Override public void delete() { bitmap.dispose(); bitmap = null; }
                });
    }

    @AfterClass
    public static void cleanup() {
        TextureCache.remove(Assets.Effects.TEXT_ICONS);
        Game.version = version;
    }

    @Before
    public void setup() {
        Dungeon.level = new SewerLevel();
        Dungeon.level.setSize(9, 9);
        Arrays.fill(Dungeon.level.passable, true);
        Arrays.fill(Dungeon.level.openSpace, true);
    }

    @After
    public void restore() {
        Dungeon.level = previous;
        if (previous != null) PathFinder.setMapSize(previous.width(), previous.height());
    }

    private int pull(Char ch, int target) {
        ch.pos = 38;
        return MagneticCrown.pullDestination(ch, new Ballistica(ch.pos, target, Ballistica.PROJECTILE));
    }

    @Test
    public void largeTargetStopsBeforeNarrowSpace() {
        Dungeon.level.openSpace[41] = false;
        assertEquals(41, pull(new Rat(), 41));
        assertEquals(40, pull(new Golem(), 41));
        Dungeon.level.openSpace[39] = Dungeon.level.openSpace[40] = false;
        assertEquals(38, pull(new Golem(), 41));
    }

    @Test
    public void occupiedCellBlocksPullWithoutSidewaysJump() {
        Rat blocker = new Rat();
        blocker.pos = 40;
        Actor.add(blocker);
        try {
            assertEquals(39, pull(new Rat(), 41));
            blocker.pos = 39;
            assertEquals(38, pull(new Rat(), 41));
        } finally {
            Actor.remove(blocker);
        }
    }

    @Test
    public void normalDoorCanBeReachedButNotCrossed() {
        Dungeon.level.map[40] = Terrain.DOOR;
        Dungeon.level.solid[40] = true;
        assertEquals(40, pull(new Rat(), 40));
        Dungeon.level.passable[40] = false;
        assertEquals(39, pull(new Rat(), 40));
    }
}
