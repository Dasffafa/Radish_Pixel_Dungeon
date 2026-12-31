package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FungalCore;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LegendaryFelon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.BigSnake_Zikk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollShamanKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warden;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultBossElemental;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.ConvictLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.LastLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.Callback;
import com.watabou.utils.DeviceCompat;

import java.util.Locale;

/** 探索与首领各自选曲。在渲染线程播放和试听。新曲的自动选择不占用战斗随机数。 */
public final class DungeonMusic {

	private DungeonMusic() {}

	public static final int ROTATE = 0, FIRST = 1, SECOND = 2, CLASSIC = 3;

	public enum Theme {
		SEWERS, PRISON, CAVES, CITY, HALLS,
		GOO(Goo.class),
		CROCODILE(SewerCrocodile.class),
		TENGU(Tengu.class),
		WARDEN(Warden.class),
		SERPENT(BigSnake_Zikk.class),
		FELON(LegendaryFelon.class),
		DM300(DM300.class),
		DRAGON(CaveDragon.class),
		GNOLLKING(GnollKing.class),
		SHAMAN(GnollShamanKing.class),
		DWARFKING(DwarfKing.class),
		MECH(DwarfMech.class),
		YOG(YogDzewa.class),
		CRYSTAL(CrystalSpire.class),
		FUNGAL(FungalCore.class),
		GEOMANCER(GnollGeomancer.class),
		VAULT(VaultBossElemental.class);

		private final String id = name().toLowerCase(Locale.ROOT);
		private final String first = Assets.Music.RADISH + id + "_a.ogg";
		private final String second = Assets.Music.RADISH + id + "_b.ogg";
		private final Class<? extends Mob> boss;

		Theme() {
			this(null);
		}

		Theme(Class<? extends Mob> boss) {
			this.boss = boss;
		}

		public boolean isBoss() {
			return boss != null;
		}

		public String label() {
			return boss == null ? Messages.get(DungeonMusic.class, id) : Messages.titleCase(Messages.get(boss, "name"));
		}

		public String title(int choice) {
			return Messages.get(DungeonMusic.class, id + (choice == FIRST ? "_a" : "_b"));
		}

		public String file(int choice) {
			return choice == FIRST ? first : second;
		}

		public int choice() {
			return SPDSettings.soundtrack(id);
		}

		public void choose(int mode) {
			SPDSettings.soundtrack(id, mode);
		}
	}

	private static final Theme[] THEMES = Theme.values();
	private static final Theme[] REGIONS = {Theme.SEWERS, Theme.PRISON, Theme.CAVES, Theme.CITY, Theme.HALLS};
	private static Theme current;
	private static FungalCore core;
	private static boolean custom;
	private static boolean finale;
	private static boolean diceMage;
	private static int revision;
	private static String preview;
	private static DwarfMech mech;

	public static Theme current() {
		return current;
	}

	public static void enter() {
		reset();
		if (Dungeon.level instanceof MiningLevel) {
			for (Mob mob : Dungeon.level.mobs) {
				if (mob instanceof FungalCore) {
					core = (FungalCore) mob;
					break;
				}
			}
		}
		play(resolve());
	}

	public static void reset() {
		setMechTrack(false);
		current = null;
		core = null;
		preview = null;
		custom = finale = diceMage = false;
		revision++;
	}

	// 先看本层仍存活的首领，双王同场时先听酋长，避免跟随血条顺序反复切换。
	private static Theme resolve() {
		Level level = Dungeon.level;
		if (level == null || level instanceof LastLevel || finale) return null;
		Theme found = null;
		for (int i = 0; i < BossHealthBar.MAX_BOSSES; i++) {
			Mob mob = BossHealthBar.getBoss(i);
			if (mob == null || !level.mobs.contains(mob) || !mob.isAlive()) continue;
			for (Theme t : THEMES) {
				if (t.boss != null && t.boss.isInstance(mob)) {
					if (found == null || t.ordinal() < found.ordinal()) found = t;
					break;
				}
			}
		}
		if (found != null) return found;
		// 封门时可能还未见到首领，读档后也可能暂时没有血条。
		if (level.locked) {
			if (level instanceof TrollGodLevel) return Theme.YOG;
			if (level instanceof SewerBossLevel.Crocodile
					&& !((SewerBossLevel.Crocodile) level).waitingForSurface()) return Theme.CROCODILE;
			if (level instanceof ConvictLevel) return Theme.FELON;
			if (level instanceof CavesBossLevel) return Theme.DM300;
		}
		if (level instanceof PrisonBossLevel) {
			PrisonBossLevel.State state = ((PrisonBossLevel) level).state();
			if (state == PrisonBossLevel.State.FIGHT_START || state == PrisonBossLevel.State.FIGHT_PAUSE
					|| state == PrisonBossLevel.State.FIGHT_ARENA) return Theme.TENGU;
		}
		if (core != null && core.isAlive() && level.mobs.contains(core) &&
				(core.HP < core.HT || level.heroFOV[core.pos])) return Theme.FUNGAL;
		if (Statistics.amuletObtained && Dungeon.depth == 1 && Branches.MAIN.equals(Dungeon.branchId)) return null;
		return REGIONS[Dungeon.currentRegion() - 1];
	}

	private static int track(Theme theme) {
		if (theme == null || DeviceCompat.isiOS()) return CLASSIC;
		int mode = theme.choice();
		if (mode != ROTATE) return mode;
		if (SnDBGM.active()) return CLASSIC;
		// 同一局同一层读档沿用同一首，相邻探索层交替。首领按局种和身份选取。
		long mix = Dungeon.seed ^ (Dungeon.seed >>> 32);
		return ((mix + (theme.isBoss() ? theme.ordinal() : Dungeon.depth)) & 1) == 0 ? FIRST : SECOND;
	}

	/** 每帧只比对现有血条与状态，不扫描全层、不重启同一首。 */
	public static void update() {
		if (preview != null || finale) return;
		Theme next = resolve();
		if (diceMage != SnDBGM.active()) {
			play(next);
		} else if (next != current) {
			// 原曲之间的过渡仍由关卡处理，避免击败首领时截断剧情淡出。
			// 鳄鱼开场封门时仍在潜伏，首次出水时才切到原版首领曲。
			if (!custom && track(next) == CLASSIC && next != Theme.CROCODILE) current = next;
			else play(next);
		}
	}

	public static void refresh() {
		if (preview == null && Dungeon.level != null && Game.scene() instanceof GameScene) play(resolve());
	}

	private static void setMechTrack(boolean enabled) {
		mech = null;
		if (enabled && Dungeon.level != null) {
			for (int i = 0; i < BossHealthBar.MAX_BOSSES; i++) {
				Mob mob = BossHealthBar.getBoss(i);
				if (mob instanceof DwarfMech && mob.isAlive() && Dungeon.level.mobs.contains(mob)) {
					mech = (DwarfMech) mob;
					break;
				}
			}
		}
		if (mech == null) MechMix.state = MechMix.State.OFF;
		else updateMech();
	}

	// 长动画中也响应狂暴，但不在解码线程访问角色或楼层。
	public static void updateMech() {
		if (mech != null) {
			MechMix.state = mech.raging() ? MechMix.State.RAGING : MechMix.State.NORMAL;
		}
	}

	private static void play(Theme next) {
		revision++;
		current = next;
		diceMage = SnDBGM.active();
		int choice = track(next);
		setMechTrack(next == Theme.MECH && choice != CLASSIC);
		// 骰子法师的专曲也由这里管理，避免没有区域曲的关卡静音或被首领的阶段曲覆盖。
		custom = choice != CLASSIC || diceMage;
		if (choice != CLASSIC) {
			playNew(next.file(choice));
		} else if (diceMage) {
			SnDBGM.playLevelMusic();
		} else if (finale) {
			Music.INSTANCE.play(Assets.Music.THEME_FINALE, true);
		} else {
			Dungeon.level.playLevelMusic();
		}
	}

	private static void playNew(String path) {
		int volume = SPDSettings.musicVol();
		Music.INSTANCE.volume(volume * volume / 100f);
		Music.INSTANCE.play(path, true);
	}

	public static void victory() {
		setMechTrack(false);
		finale = true;
		current = null;
		int id = revision;
		if (preview == null) Music.INSTANCE.fadeOut(5f, () -> {
			if (id == revision && preview == null) refresh();
		});
	}

	// 原配乐的剧情淡出不能截断新曲，也不能跨层或盖过玩家试听。
	public static void fadeOriginal(float duration, Callback after) {
		if (custom || finale || preview != null) return;
		int id = revision;
		Music.INSTANCE.fadeOut(duration, () -> {
			if (id == revision && !custom && !finale && preview == null) after.call();
		});
	}

	public static boolean previewing(Theme theme, int choice) {
		return theme.file(choice).equals(preview);
	}

	public static void preview(Theme theme, int choice) {
		if (previewing(theme, choice)) {
			endPreview();
		} else if (SPDSettings.music() && SPDSettings.musicVol() > 0 && !DeviceCompat.isiOS()) {
			revision++;
			setMechTrack(false);
			preview = theme.file(choice);
			playNew(preview);
		}
	}

	public static void endPreview() {
		if (preview == null) return;
		preview = null;
		if (Game.scene() instanceof GameScene) {
			refresh();
		} else if (Game.scene() instanceof TitleScene) {
			TitleScene.playTitleMusic();
		}
	}
}
