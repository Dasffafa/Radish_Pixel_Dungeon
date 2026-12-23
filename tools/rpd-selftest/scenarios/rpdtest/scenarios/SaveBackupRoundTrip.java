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
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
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

	private static byte[] withExtraFile(byte[] backup, String name) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(backup));
				ZipOutputStream zip = new ZipOutputStream(out)) {
			ZipEntry entry;
			while ((entry = in.getNextEntry()) != null) {
				byte[] data = in.readAllBytes();
				zip.putNextEntry(new ZipEntry(entry.getName()));
				zip.write(data);
				if (entry.getName().equals("depth9.dat")) {
					zip.putNextEntry(new ZipEntry(name));
					zip.write(data);
				}
			}
		}
		return out.toByteArray();
	}

	private static byte[] damaged(byte[] backup, String key) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(backup));
				ZipOutputStream zip = new ZipOutputStream(out)) {
			ZipEntry entry;
			while ((entry = in.getNextEntry()) != null) {
				String name = entry.getName();
				if (name.equals(key)) continue;
				byte[] data = in.readAllBytes();
				zip.putNextEntry(new ZipEntry(name));
				boolean game = name.equals("game.dat") && (key.equals("branch_id") || key.equals("seed"));
				if (game || (name.equals("depth9.dat") && (key.equals("visited") || key.equals("mapped")))) {
					Bundle bundle = Bundle.read(new ByteArrayInputStream(data));
					if (key.equals("seed")) {
						bundle.put("custom_seed", "");
						bundle.put("seed", -1L);
					} else if (game) bundle.remove(key);
					else bundle.getBundle("level").put(key, new boolean[1]);
					ByteArrayOutputStream encoded = new ByteArrayOutputStream();
					if (!Bundle.write(bundle, encoded, true)) throw new IOException();
					data = encoded.toByteArray();
				}
				zip.write(data);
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
		h.gotoLevel(9, null);
		h.closeWindows();
		int stair = h.get(() -> {
			for (LevelTransition t : Dungeon.level.transitions) {
				if (Branches.CONVICT.equals(t.destBranch)) return t.cell();
			}
			return -1;
		});
		h.require(stair >= 0, "九层找到重犯楼梯");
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
				reject(h, damaged(backup, "depth1-branch_convict.dat"), "拒绝缺少当前楼层的备份");
				reject(h, withExtraFile(backup, "../depth1-branch_convict.dat"), "拒绝跨目录文件");
				reject(h, withExtraFile(backup, "settings.xml"), "拒绝夹带无关设置");
				for (String key : new String[]{"depth9.dat", "branch_id", "visited", "mapped"}) {
					reject(h, damaged(backup, key), "拒绝返程层或存档字段损坏的备份 " + key);
				}
				reject(h, damaged(backup, "seed"), "拒绝会导致存档详情打不开的无效随机种子");
				int target = SaveBackup.firstEmpty();
				Bundle legacy = Bundle.read(new ByteArrayInputStream(old));
				Bundle item = new Bundle();
				item.put("__className", "com.shatteredpixel.shatteredpixeldungeon.custom.testmode.SnDItemBox");
				legacy.put("legacy_item", item);
				try {
					FileUtils.bundleToFile(GamesInProgress.gameFile(original), legacy);
					ByteArrayOutputStream legacyZip = new ByteArrayOutputStream();
					SaveBackup.write(original, legacyZip);
					h.check(legacyZip.size() > 0, "旧版物品类名仍能导出");
				} finally {
					FileUtils.getFileHandle(GamesInProgress.gameFile(original)).writeBytes(old, false);
				}
				FileUtils.getFileHandle(GamesInProgress.gameFile(target)).writeBytes(old, false);
				try {
					SaveBackup.write(target, new ByteArrayOutputStream());
					h.check(false, "缺少当前楼层不能提示导出成功");
				} catch (IOException expected) {
					h.check(Arrays.equals(file(target, "game.dat"), old), "导出失败也不能动原存档");
				}
				FileUtils.overwriteFile(GamesInProgress.gameFile(target), 3);
				h.check(SaveBackup.firstEmpty() != target, "损坏的已有存档不能视作空位");
				FileUtils.overwriteFile(GamesInProgress.gameFile(target), 1);
				int restored = SaveBackup.restore(new ByteArrayInputStream(backup));
				h.check(restored == target && restored != original, "回收正常删档留下的单字节标记");
				GamesInProgress.setUnknown(restored);
				h.check(GamesInProgress.check(restored) != null, "恢复后的预览可读");
				h.check(Arrays.equals(file(original, "game.dat"), old), "已有存档保持原样");
				for (String name : new String[]{"game.dat", "depth9.dat", "depth1-branch_convict.dat"}) {
					h.check(Arrays.equals(file(original, name), file(restored, name)), "逐字节核对 " + name);
				}
				for (int slot = 1; slot <= GamesInProgress.MAX_SLOTS; slot++) {
					if (slot != original && slot != restored) FileUtils.overwriteFile(GamesInProgress.gameFile(slot), 3);
				}
				h.check(SaveBackup.firstEmpty() == -1, "没有可安全导入的空位");
				reject(h, backup, "满存档时拒绝导入");
				h.check(Arrays.equals(file(original, "game.dat"), old) && Arrays.equals(file(restored, "game.dat"), old),
						"没有可用位置时原档和先前导入的档都保持原样");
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
		h.check(h.get(() -> Dungeon.depth == 9 && Branches.MAIN.equals(Dungeon.branchId)), "能从恢复的支线回到九层");
	}
}
