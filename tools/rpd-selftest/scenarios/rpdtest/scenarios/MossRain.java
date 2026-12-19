package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.effects.SceneDetails;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SmallGrassMiniLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Random;
import java.util.Arrays;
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
		inspect(h, "moss-1");
		h.saveAndReload();
		inspect(h, "moss-reload");
		enter(h, Branches.MOSS, 2);
		inspect(h, "moss-2");
		enter(h, Branches.MAIN, 3);
		h.check(h.get(() -> Reflect.get(GameScene.details(), "rainCells") == null), "返回主线不再下雨");
	}
}
