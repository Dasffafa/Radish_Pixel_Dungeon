package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.levels.ConvictLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.SaveBackup;
import com.watabou.noosa.Game;
import com.watabou.utils.FileUtils;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import rpdtest.H;
import rpdtest.Scenario;

public class SaveBackupRoundTrip implements Scenario {

	@Override
	public String describe() {
		return "单局手动备份：支线和主线完整恢复，拒绝破损文件，空槽导入不覆盖原档";
	}

	private static byte[] file(int slot, String name) {
		return FileUtils.getFileHandle(GamesInProgress.gameFolder(slot) + "/" + name).readBytes();
	}

	private static byte[] archive(int slot, String name) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try (ZipOutputStream zip = new ZipOutputStream(out)) {
			zip.putNextEntry(new ZipEntry("game.dat"));
			zip.write(file(slot, "game.dat"));
			if (name != null) {
				zip.putNextEntry(new ZipEntry(name));
				zip.write(file(slot, "depth1-branch_convict.dat"));
			}
		}
		return out.toByteArray();
	}

	private static void reject(H h, byte[] data, String label) {
		int empty = SaveBackup.firstEmpty();
		try {
			SaveBackup.restore(new ByteArrayInputStream(data));
			h.check(false, label);
		} catch (IOException expected) {
			h.check(SaveBackup.firstEmpty() == empty, label + "，没有残留存档");
		}
	}

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "RPDTEST");
		h.gotoLevel(8, null);
		h.closeWindows();
		int stair = h.get(() -> {
			for (LevelTransition t : Dungeon.level.transitions) {
				if (Branches.CONVICT.equals(t.destBranch)) return t.cell();
			}
			return -1;
		});
		h.require(stair >= 0, "八层找到重犯楼梯");
		h.placeHero(stair);
		h.tap(stair);
		h.waitReady();
		h.closeWindows();
		int original = h.get(() -> GamesInProgress.curSlot);
		int wall = h.get(() -> Dungeon.level.width() + 6);
		h.world("保留支线地形和人物进度", () -> {
			Dungeon.gold = 521;
			ConvictLevel.shakeWall(wall);
		});
		h.saveAndReload();
		h.world("校验备份与实际导入", () -> {
			try {
				ByteArrayOutputStream out = new ByteArrayOutputStream();
				SaveBackup.write(original, out);
				byte[] backup = out.toByteArray();
				byte[] old = file(original, "game.dat");
				reject(h, Arrays.copyOf(backup, backup.length - 10), "拒绝截断备份");
				reject(h, archive(original, null), "拒绝缺少当前楼层的备份");
				reject(h, archive(original, "../depth1-branch_convict.dat"), "拒绝跨目录文件");
				reject(h, archive(original, "settings.xml"), "拒绝夹带无关设置");
				int target = SaveBackup.firstEmpty();
				FileUtils.overwriteFile(GamesInProgress.gameFile(target), 3);
				h.check(SaveBackup.firstEmpty() != target, "损坏的已有存档不能视作空位");
				FileUtils.overwriteFile(GamesInProgress.gameFile(target), 1);
				int restored = SaveBackup.restore(new ByteArrayInputStream(backup));
				h.check(restored == target && restored != original, "回收正常删档留下的单字节标记");
				GamesInProgress.setUnknown(restored);
				h.check(GamesInProgress.check(restored) != null, "恢复后的预览可读");
				h.check(Arrays.equals(file(original, "game.dat"), old), "已有存档保持原样");
				for (String name : new String[]{"game.dat", "depth8.dat", "depth1-branch_convict.dat"}) {
					h.check(Arrays.equals(file(original, name), file(restored, name)), "逐字节核对 " + name);
				}
				GamesInProgress.curSlot = restored;
				Dungeon.hero = null;
				InterlevelScene.mode = InterlevelScene.Mode.CONTINUE;
				Game.switchScene(InterlevelScene.class);
			} catch (IOException failure) {
				throw new AssertionError(failure);
			}
		});
		h.waitReady();
		h.closeWindows();
		h.check(h.get(() -> Dungeon.level instanceof ConvictLevel && Dungeon.gold == 521
				&& Dungeon.level.map[wall] == Terrain.WALL_DECO && original != GamesInProgress.curSlot),
				"从新槽位继续游戏，重犯支线地形和角色进度正常");
		h.tap(h.get(() -> Dungeon.level.entrance()));
		h.waitReady();
		h.closeWindows();
		h.check(h.get(() -> Dungeon.depth == 8 && Branches.MAIN.equals(Dungeon.branchId)), "能从恢复的支线回到八层");
	}
}
