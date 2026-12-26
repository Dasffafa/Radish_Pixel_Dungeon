package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic;
import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic.Theme;
import com.shatteredpixel.shatteredpixeldungeon.effects.SnDBGM;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.watabou.noosa.audio.Music;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.Arrays;

public class SoundtrackEncounters implements Scenario {
	public String describe() { return "未照面的封场战斗与骰子法师龙窟读档"; }

	private void seal(H h, int depth, Class<? extends Level> type, Theme theme) {
		h.gotoLevel(depth, type);
		h.world("视野外封场 " + type.getSimpleName(), () -> {
			Arrays.fill(Dungeon.level.heroFOV, false);
			Dungeon.level.seal();
			// 王座厅通过 beckon 通知首领。洞穴则先封门，照面时才挂血条。
			h.check(Dungeon.level.locked && BossHealthBar.isAssigned() == CityBossLevel.class.isAssignableFrom(type), "封场血条 " + theme);
		});
		h.frames(4);
		h.check(h.get(() -> DungeonMusic.current() == theme), "尚未照面也能切歌 " + theme);
		h.saveAndReload();
		h.check(h.get(() -> DungeonMusic.current() == theme), "重载封场 " + theme);
	}

	private boolean dice() {
		return Dungeon.hero.subClass == HeroSubClasses.DICE_MAGE
				&& Arrays.equals(Reflect.<String[]>getStatic(SnDBGM.class, "CAVES_TRACKS"),
				Reflect.<String[]>get(Music.INSTANCE, "trackList"));
	}

	public void run(H h) {
		h.newGame(HeroClasses.MOONLIGHT, "MOONSOUND");
		h.setHeroHP(1000, 1000);
		seal(h, 18, CavesBossLevel.class, Theme.DM300);
		seal(h, 24, CityBossLevel.class, Theme.DWARFKING);
		h.gotoLevel(23, null);
		seal(h, 24, CityBossLevel.Mech.class, Theme.MECH);
		h.world("选择骰子法师", () -> Dungeon.hero.subClass = HeroSubClasses.DICE_MAGE);
		h.gotoLevel(18, DragonBossLevel.class);
		h.check(h.get(this::dice), "骰子法师进入龙窟保留洞穴专曲");
		h.world("触发首领战", () -> {
			CaveDragon dragon = RegionBossSupport.find(CaveDragon.class);
			RegionBossSupport.hit(dragon, 1);
		});
		h.frames(4);
		h.check(h.get(() -> DungeonMusic.current() == Theme.DRAGON && dice()), "巨龙战不盖过专曲");
		h.saveAndReload();
		h.check(h.get(() -> DungeonMusic.current() == Theme.DRAGON && dice()), "重载后专曲仍在");
	}
}
