package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import org.junit.Test;

import static org.junit.Assert.*;

public class BadgeEligibilityTest {

	@Test
	public void testModeSkipsNewBadgeAndPopupEvenForJournal() throws Exception {
		String version = Game.version;
		Hero hero = Dungeon.hero;
		int challenges = Dungeon.challenges;
		String seed = Dungeon.customSeedText;
		java.lang.reflect.Field global = Badges.class.getDeclaredField("global");
		global.setAccessible(true);
		Object previous = global.get(null);
		GdxNativesLoader.load();
		TextureCache.put(Assets.Effects.TEXT_ICONS,
				new SmartTexture(new Pixmap(256, 256, Pixmap.Format.RGBA8888)) {
					@Override public void delete() { bitmap.dispose(); bitmap = null; }
				});
		try {
			Game.version = "test";
			Dungeon.hero = new Hero();
			Dungeon.challenges = Challenges.TEST_MODE;
			Dungeon.customSeedText = "";
			global.set(null, new java.util.HashSet<Badges.Badge>());
			Badges.validateRectorUnlock();
			Badges.validateCatalogBadges();
			Badges.validateCatalogBadges();
			assertTrue(Badges.allUnlocked().isEmpty());
		} finally {
			TextureCache.remove(Assets.Effects.TEXT_ICONS);
			global.set(null, previous);
			Dungeon.hero = hero;
			Dungeon.challenges = challenges;
			Dungeon.customSeedText = seed;
			Game.version = version;
		}
	}
}
