package rpdtest.scenarios;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultBossElemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic;
import com.shatteredpixel.shatteredpixeldungeon.effects.MechMix;
import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic.Theme;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.ConvictLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.effects.SnDBGM;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.Arrays;
import java.util.HashSet;

import static com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic.*;

public class SoundtrackFlow implements Scenario {
	public String describe() { return "新旧主线和支线选曲、全首领映射、原配乐、骰子法师与迟到的淡出"; }

	private static String track() {
		return Reflect.get(Music.INSTANCE, "lastPlayed");
	}

	private void regions(H h) {
		Theme[] areas = {Theme.SEWERS, Theme.PRISON, Theme.CAVES, Theme.CITY, Theme.HALLS};
		Dungeon.branchId = Branches.MAIN;
		for (FloorLayout layout : FloorLayout.values()) {
			Dungeon.layout = layout;
			String last = "";
			for (int d = 1; d < layout.last; d++) {
				Dungeon.depth = d;
				DungeonMusic.enter();
				Theme area = areas[(d-1)/layout.stride];
				String heard = track();
				h.check(current() == area && (area.file(FIRST).equals(heard) || area.file(SECOND).equals(heard))
						&& !last.equals(heard), layout + " " + d + " " + heard);
				DungeonMusic.enter();
				h.check(heard.equals(track()), "重入该层曲目不变");
				last = heard;
			}
		}
		Dungeon.depth = 1;
		String[] ids = {Branches.MOSS, Branches.CONVICT, Branches.MINING, Branches.VAULT};
		for (int i = 0; i < ids.length; i++) {
			Dungeon.branchId = ids[i];
			DungeonMusic.enter();
			h.check(current() == areas[i], "支线 " + ids[i] + " " + current());
		}
		Dungeon.branchId = Branches.MAIN;
	}

	private static String mix() {
		return Reflect.getStatic(MechMix.class, "state").toString();
	}

	private void overdrive(H h, DwarfMech mech) {
		for (int choice : new int[]{FIRST, SECOND}) {
			Theme.MECH.choose(choice);
			DungeonMusic.refresh();
			String song = Theme.MECH.file(choice);
			h.check(song.equals(track()) && mix().equals("NORMAL"), "机甲选曲后以普通版开场");
			h.check(MechMix.load(Gdx.files.internal(song)) != null, "机关鼓层存在 " + song);
			Buff.prolong(mech, DwarfMech.Overdrive.class, 5);
			DungeonMusic.updateMech();
			h.check(mix().equals("RAGING") && song.equals(track()), "狂暴同曲接续");
			DungeonMusic.enter();
			h.check(mix().equals("RAGING"), "带狂暴进入时恢复变奏");
			DungeonMusic.preview(Theme.MECH, choice);
			DungeonMusic.updateMech();
			h.check(mix().equals("OFF") && song.equals(track()), "同曲试听不能带出实战变奏");
			DungeonMusic.endPreview();
			h.check(mix().equals("RAGING") && song.equals(track()), "结束试听恢复战斗版本");
			Buff.detach(mech, DwarfMech.Overdrive.class);
			DungeonMusic.updateMech();
			h.check(mix().equals("NORMAL") && song.equals(track()), "狂暴解除同曲切回");
		}
		Theme.MECH.choose(CLASSIC);
		Buff.prolong(mech, DwarfMech.Overdrive.class, 5);
		DungeonMusic.refresh();
		DungeonMusic.updateMech();
		h.check(mix().equals("OFF") && MechMix.load(Gdx.files.internal(Theme.DM300.file(FIRST))) == null,
				"原版与 DM-300 不混入机甲变奏");
		Buff.detach(mech, DwarfMech.Overdrive.class);
	}

	private void bosses(H h) {
		Mob[] slots = Reflect.getStatic(BossHealthBar.class, "bosses");
		Mob[] before = slots.clone();
		Mob[] mobs = {new Goo(), new SewerCrocodile(), new Tengu(), new Warden(), new BigSnake_Zikk(),
				new LegendaryFelon(), new DM300(), new CaveDragon(), new GnollKing(), new GnollShamanKing(),
				new DwarfKing(), new DwarfMech(), new YogDzewa(), new CrystalSpire(), new GnollGeomancer(),
				new VaultBossElemental()};
		Theme[] themes = {Theme.GOO, Theme.CROCODILE, Theme.TENGU, Theme.WARDEN, Theme.SERPENT, Theme.FELON,
				Theme.DM300, Theme.DRAGON, Theme.GNOLLKING, Theme.SHAMAN, Theme.DWARFKING, Theme.MECH, Theme.YOG,
				Theme.CRYSTAL, Theme.GEOMANCER, Theme.VAULT};
		try {
			Arrays.fill(slots, null);
			DungeonMusic.enter();
			for (int i = 0; i < mobs.length; i++) {
				Mob mob = slots[slots.length - 1] = mobs[i];
				Theme t = themes[i];
				DungeonMusic.update();
				h.check(current() == Theme.SEWERS, "忽略旧层血条 " + t);
				Dungeon.level.mobs.add(mob);
				t.choose(SECOND);
				DungeonMusic.update();
				h.check(current() == t && t.file(SECOND).equals(track()), t + " 选曲 " + track());
				if (mob instanceof DwarfMech) overdrive(h, (DwarfMech) mob);
				t.choose(ROTATE);
				Dungeon.level.mobs.remove(mob);
			}
			Arrays.fill(slots, null);
			Mob king = new GnollKing();
			Mob shaman = new GnollShamanKing();
			Dungeon.level.mobs.add(king);
			Dungeon.level.mobs.add(shaman);
			slots[0] = shaman;
			slots[1] = king;
			DungeonMusic.update();
			h.check(current() == Theme.GNOLLKING, "血条顺序不改变主旋律");
			king.HP = 0;
			DungeonMusic.update();
			h.check(current() == Theme.SHAMAN, "酋长先阵亡改用大祭司曲");
			Dungeon.level.mobs.remove(king);
			Dungeon.level.mobs.remove(shaman);
			DungeonMusic.update();
			h.check(current() == Theme.SEWERS, "双王全灭回到探索");
		} finally {
			System.arraycopy(before, 0, slots, 0, slots.length);
		}
	}

	private void mine(H h) {
		MiningLevel level = new MiningLevel();
		level.mobs = new HashSet<>();
		level.heroFOV = new boolean[25];
		FungalCore core = new FungalCore();
		core.pos = 12;
		level.mobs.add(core);
		Dungeon.level = level;
		Dungeon.branchId = Branches.MINING;
		DungeonMusic.enter();
		h.check(current() == Theme.CAVES, "没见到菌核时仍在探索");
		level.heroFOV[12] = true;
		DungeonMusic.update();
		h.check(current() == Theme.FUNGAL, "无血条菌核可触发战斗曲");
		core.HP--;
		level.heroFOV[12] = false;
		DungeonMusic.enter();
		h.check(current() == Theme.FUNGAL, "重载已受伤的菌核");
		level.mobs.clear();
		DungeonMusic.update();
		h.check(current() == Theme.CAVES, "击败菌核恢复探索曲");
	}

	private void diceBranch(H h, Level level, String branch, int depth, String group) {
		Dungeon.branchId = branch;
		Dungeon.depth = depth;
		Dungeon.level = level;
		level.mobs = new HashSet<>();
		DungeonMusic.enter();
		String[] expected = Reflect.getStatic(SnDBGM.class, group + "_TRACKS");
		h.check(Arrays.equals(expected, Reflect.<String[]>get(Music.INSTANCE, "trackList")),
				"骰子法师 " + level.getClass().getSimpleName() + " " + group);
	}

	private void original(H h) {
		Dungeon.branchId = Branches.MAIN;
		Dungeon.level = new SewerLevel();
		Dungeon.level.mobs = new HashSet<>();
		Dungeon.hero.subClass = HeroSubClasses.DICE_MAGE;
		SPDSettings.musicVol(4);
		DungeonMusic.enter();
		String[] dice = Reflect.get(Music.INSTANCE, "trackList");
		h.check(dice != null && dice[0].startsWith("music/snd/") &&
				Math.abs(Reflect.<Float>get(Music.INSTANCE, "volume") - .24f) < .001f, "保留骰子法师的专属曲与增益");
		DungeonMusic.fadeOriginal(.3f, () -> Music.INSTANCE.play(Assets.Music.CITY_BOSS_FINALE, true));
		h.check(Reflect.<Float>get(Music.INSTANCE, "fadeTotal") == -1f, "原版阶段切曲不能覆盖骰子专曲");
		diceBranch(h, new DragonBossLevel(), Branches.MAIN, 18, "CAVES");
		diceBranch(h, new ConvictLevel(), Branches.CONVICT, 1, "PRISON");
		diceBranch(h, new MiningLevel(), Branches.MINING, 1, "CAVES");
		diceBranch(h, new VaultLevel(), Branches.VAULT, 1, "CITY");
		diceBranch(h, new SewerLevel(), Branches.MAIN, 1, "SEWERS");
		Theme.SEWERS.choose(FIRST);
		DungeonMusic.refresh();
		h.check(Theme.SEWERS.file(1).equals(track()) &&
				Math.abs(Reflect.<Float>get(Music.INSTANCE, "volume") - .16f) < .001f, "手选新曲恢复标准音量");
		Dungeon.hero.subClass = HeroSubClasses.NONE;
		Theme.SEWERS.choose(CLASSIC);
		DungeonMusic.refresh();
		h.check(Arrays.equals(SewerLevel.SEWER_TRACK_LIST, Reflect.<String[]>get(Music.INSTANCE, "trackList")), "可选原曲");
		Theme.SEWERS.choose(ROTATE);
		Statistics.amuletObtained = true;
		DungeonMusic.refresh();
		h.check(current() == null && Assets.Music.THEME_FINALE.equals(track()), "一层归途保留终曲");
		for (String branch : new String[]{Branches.MOSS, Branches.VAULT}) {
			Dungeon.branchId = branch;
			DungeonMusic.refresh();
			h.check(current() == (branch.equals(Branches.MOSS) ? Theme.SEWERS : Theme.CITY),
					"支线一层保留探索曲 " + branch);
		}
	}

	public void run(H h) {
		Arena.start(h);
		h.world("逐一核对曲目、楼层和血条", () -> {
			SPDSettings.music(true);
			HashSet<String> files = new HashSet<>();
			for (Theme t : Theme.values()) for (int i = FIRST; i <= SECOND; i++) {
				String file = t.file(i);
				h.check(files.add(file) && Gdx.files.internal(file).length() > 10000, "独立资源 " + file);
			}
			h.check(files.size() == 44, "五区和十七位首领");
			int depth = Dungeon.depth;
			Level level = Dungeon.level;
			FloorLayout layout = Dungeon.layout;
			String branch = Dungeon.branchId;
			HeroSubClass sub = Dungeon.hero.subClass;
			boolean amulet = Statistics.amuletObtained;
			try {
				Random.pushGenerator(802L);
				int expected = Random.Int(100000);
				Random.popGenerator();
				Random.pushGenerator(802L);
				try {
					regions(h);
					h.check(Random.Int(100000) == expected, "探索选曲不占用游戏随机序列");
				} finally {
					Random.popGenerator();
				}
				bosses(h);
				mine(h);
				original(h);
			} finally {
				Dungeon.depth = depth;
				Dungeon.layout = layout;
				Dungeon.level = level;
				Dungeon.branchId = branch;
				Dungeon.hero.subClass = sub;
				Statistics.amuletObtained = amulet;
				DungeonMusic.enter();
			}
		});
		boolean[] called = new boolean[2];
		h.world("保护曲目切换", () -> {
			DungeonMusic.fadeOriginal(.05f, () -> called[0] = true);
			h.check(Reflect.<Float>get(Music.INSTANCE,"fadeTotal") == -1f, "新曲不触发原曲淡出");
			Theme.SEWERS.choose(CLASSIC);
			DungeonMusic.refresh();
			DungeonMusic.fadeOriginal(.05f, () -> called[1] = true);
		});
		h.frames(15);
		h.check(!called[0] && called[1], "原曲淡出仍能完成");
		h.world("静音时打断淡出", () -> {
			SPDSettings.music(false);
			DungeonMusic.fadeOriginal(.05f, () -> called[0] = true);
			DungeonMusic.reset();
			DungeonMusic.enter();
		});
		h.frames(15);
		h.check(!called[0], "迟到的旧层回调不能抢走新层音乐");
	}
}
