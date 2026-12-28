package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic;
import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic.Theme;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.effects.SceneDetails;
import com.shatteredpixel.shatteredpixeldungeon.levels.BranchStairsVisual;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SmallGrassMiniLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoCell;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Random;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class MossRain implements Scenario {
	public String describe() { return "苔藓洞穴两层的配乐、可见雨点、暂停与读档，离开支线后清除"; }

	private void enter(H h, String branch, int depth) {
		h.world("切换到" + branch + depth, () -> {
			InterlevelScene.mode = InterlevelScene.Mode.RETURN;
			InterlevelScene.returnBranchId = branch;
			InterlevelScene.returnDepth = depth;
			InterlevelScene.returnPos = -1;
			Game.switchScene(InterlevelScene.class);
		});
		h.waitReady();
		h.require(h.get(() -> Dungeon.branchId.equals(branch) && Dungeon.depth == depth), "抵达指定楼层");
	}

	private void inspect(H h, String tag) {
		h.frames(48);
		h.screenshot(tag);
		h.world("降雨和曲目", () -> {
			SceneDetails details = GameScene.details();
			float volume = Reflect.getStatic(SceneDetails.class, "RAIN_VOLUME");
			h.check(volume > 0 && volume <= 0.12f, "保留雨声并降低环境音量 " + volume);
			Level level = Dungeon.level;
			h.require(level instanceof SmallGrassMiniLevel, "使用苔藓洞穴地形");
			String[] tracks = Reflect.get(Music.INSTANCE, "trackList");
			float[] chances = Reflect.get(Music.INSTANCE, "trackChances");
			h.check(Arrays.equals(tracks, SewerLevel.SEWER_TRACK_LIST) && Arrays.equals(chances, SewerLevel.SEWER_TRACK_CHANCES)
					&& !Arrays.asList(tracks).contains(Assets.Music.SEWERS_TENSE), "与普通下水道曲目和播放权重相同");
			int count = Reflect.get(details, "rainCount");
			int[] cells = Reflect.get(details, "rainCells");
			boolean valid = count > 0 && count <= cells.length;
			for (int i = 0; i < count; i++) {
				int c = cells[i];
				valid &= level.heroFOV[c] && !level.solid[c] && !level.pit[c];
			}
			h.check(valid && (float)Reflect.get(details, "rainIn") > 0, "雨点限于可见地面或水面，雨声已计时");
			boolean frozen = Emitter.freezeEmitters;
			float time = Reflect.get(details, "time");
			try {
				Emitter.freezeEmitters = true;
				details.update();
				h.check((float)Reflect.get(details, "time") == time, "冻结环境特效时停止降雨计时");
			} finally {
				Emitter.freezeEmitters = frozen;
			}
			boolean[] fov = level.heroFOV;
			try {
				level.heroFOV = new boolean[fov.length];
				Reflect.call(details, "scan", new Class[0]);
				h.check((int)Reflect.get(details, "rainCount") == 0, "没有视野时不生成雨点");
			} finally {
				level.heroFOV = fov;
			}
			Random.pushGenerator(39L);
			int expected;
			try {
				expected = Random.Int();
			} finally {
				Random.popGenerator();
			}
			Random.pushGenerator(39L);
			try {
				Reflect.call(details, "scan", new Class[0]);
				details.update();
				h.check(Random.Int() == expected, "降雨扫描和计时不消费战斗随机数");
			} finally {
				Random.popGenerator();
			}
		});
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, Arena.SEED);
		h.check(h.get(() -> Reflect.get(GameScene.details(), "rainCells") == null), "主线没有雨景");
		enter(h, Branches.MOSS, 1);
		h.world("苔藓洞穴沿用下水道选曲", () -> {
			String heard = Reflect.get(Music.INSTANCE, "lastPlayed");
			h.check(DungeonMusic.current() == Theme.SEWERS && (Theme.SEWERS.file(1).equals(heard)
					|| Theme.SEWERS.file(2).equals(heard)), "苔藓洞穴也有新探索曲");
			Theme.SEWERS.choose(DungeonMusic.CLASSIC);
			DungeonMusic.refresh();
		});
		inspect(h, "moss-1");
		h.saveAndReload();
		inspect(h, "moss-reload");
		enter(h, Branches.MOSS, 2);
		inspect(h, "moss-2");
		enter(h, Branches.MAIN, Dungeon.mossRoute.exit);
		h.check(h.get(() -> Reflect.get(GameScene.details(), "rainCells") == null), "返回主线不再下雨");
		for (Languages language : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
			if (language == Languages.ENGLISH) h.saveAndReload();
			h.world("检视主线的苔藓单向传送门", () -> {
				Messages.setup(language);
				int cell = Dungeon.level.requireTransition(Dungeon.mossRoute.exitLink).cell();
				boolean zh = language == Languages.CHINESE;
				Level level = Dungeon.level;
				HashSet<CustomTilemap> original = level.customTiles;
				try {
					for (boolean borderFirst : new boolean[]{true, false}) {
						level.customTiles = new LinkedHashSet<>();
						for (CustomTilemap tile : original) {
							if ((tile instanceof BranchStairsVisual) == borderFirst) level.customTiles.add(tile);
						}
						level.customTiles.addAll(original);
						String name = WndInfoCell.cellName(cell);
						h.check(EnchantmentText.readable(name, zh) && name.contains(zh ? "单向" : "One-way"),
								"黄边优先 " + borderFirst + " 标题 " + name);
						WndInfoCell window = new WndInfoCell(cell);
						String desc = "";
						for (Object child : Reflect.<List<?>>get(window, "members")) {
							if (child instanceof RenderedTextBlock) desc = ((RenderedTextBlock) child).text();
						}
						h.check(EnchantmentText.readable(desc, zh) && desc.contains(zh ? "苔藓" : "mossy")
								&& desc.contains(zh ? "另一侧" : "other side"), "黄边优先 " + borderFirst + " 说明 " + desc);
						if (borderFirst) window.destroy();
						else GameScene.show(window);
					}
				} finally {
					level.customTiles = original;
				}
			});
			h.frames(12);
			h.screenshot("one-way-" + language);
			h.closeWindows();
		}
	}
}
