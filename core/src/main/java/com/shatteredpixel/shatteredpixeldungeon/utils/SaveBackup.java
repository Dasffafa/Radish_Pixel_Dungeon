package com.shatteredpixel.shatteredpixeldungeon.utils;

import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundlable;
import com.watabou.utils.FileUtils;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.zip.CRC32;
import java.util.zip.CheckedOutputStream;
import java.util.zip.GZIPInputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

public final class SaveBackup {

	private static final Pattern FLOOR = Pattern.compile("depth[0-9]{1,3}(-branch_[a-zA-Z0-9_]{1,48})?\\.dat");
	private static final int MB = 1024 * 1024;
	private static final int MAX_ARCHIVE = 32 * MB;
	private static final int MAX_FILES = 128;

	private SaveBackup() {}

	private static File folder(int slot) {
		return FileUtils.getFileHandle(GamesInProgress.gameFolder(slot)).file();
	}

	private static boolean empty(File dir) {
		if (!dir.exists()) return true;
		File[] files = dir.listFiles();
		// 正常删档会留下只有一个字节的 game.dat。读不出预览的旧档不能当作空槽。
		return files != null && (files.length == 0 || (files.length == 1 && files[0].isFile()
				&& files[0].getName().equals("game.dat") && files[0].length() == 1));
	}

	public static int firstEmpty() {
		for (int slot = 1; slot <= GamesInProgress.MAX_SLOTS; slot++) {
			if (empty(folder(slot))) return slot;
		}
		return -1;
	}

	private static boolean saveFile(String name) {
		return name.equals("game.dat") || FLOOR.matcher(name).matches();
	}

	public static void write(int slot, OutputStream output) throws IOException {
		if (slot < 1 || slot > GamesInProgress.MAX_SLOTS || !GamesInProgress.gameExists(slot)) throw new IOException();
		File[] files = folder(slot).listFiles(file -> file.isFile() && saveFile(file.getName()));
		try {
			validate(files);
		} catch (RuntimeException | StackOverflowError badData) {
			throw new IOException(badData);
		}
		try (ZipOutputStream zip = new ZipOutputStream(output)) {
			zip.setLevel(0);
			for (File file : files) {
				zip.putNextEntry(new ZipEntry(file.getName()));
				try (FileInputStream in = new FileInputStream(file)) {
					copy(in, zip, MAX_ARCHIVE);
				}
				zip.closeEntry();
			}
		}
	}

	public static int restore(InputStream input) throws IOException {
		int slot = firstEmpty();
		if (slot < 1) throw new IOException();
		File target = folder(slot);
		File root = target.getAbsoluteFile().getParentFile();
		if (!root.isDirectory() && !root.mkdirs()) throw new IOException();
		File archive = File.createTempFile("rpd-import-", ".zip", root);
		File staged = new File(archive + ".slot");
		File marker = new File(archive + ".empty");
		try {
			try (FileOutputStream out = new FileOutputStream(archive)) {
				// 外层 ZIP 还包含文件名、目录和压缩块头。
				copy(input, out, MAX_ARCHIVE + 64 * 1024);
			}
			if (!staged.mkdir()) throw new IOException();
			unpack(archive, staged);
			validate(staged.listFiles());
			// 整包校验成功才切换同目录下的槽位。即使中途失败，也不覆盖任何游戏进度。
			if (!empty(target)) throw new IOException();
			if (target.exists() && !target.renameTo(marker)) throw new IOException();
			if (!staged.renameTo(target)) {
				if (marker.exists()) marker.renameTo(target);
				throw new IOException();
			}
			if (marker.exists()) {
				new File(marker, "game.dat").delete();
				marker.delete();
			}
			return slot;
		} catch (RuntimeException | StackOverflowError badData) {
			throw new IOException(badData);
		} finally {
			archive.delete();
			File[] files = staged.listFiles();
			if (files != null) for (File file : files) file.delete();
			staged.delete();
		}
	}

	private static void unpack(File archive, File dir) throws IOException {
		Set<String> names = new HashSet<>();
		int remaining = MAX_ARCHIVE;
		try (ZipFile zip = new ZipFile(archive)) {
			if (zip.size() > MAX_FILES) throw new IOException();
			Enumeration<? extends ZipEntry> entries = zip.entries();
			while (entries.hasMoreElements()) {
				ZipEntry entry = entries.nextElement();
				String name = entry.getName();
				if (!saveFile(name) || !names.add(name)) throw new IOException();
				File file = new File(dir, name);
				if (!file.createNewFile()) throw new IOException();
				try (InputStream in = zip.getInputStream(entry); FileOutputStream out = new FileOutputStream(file)) {
					CRC32 crc = new CRC32();
					remaining -= copy(in, new CheckedOutputStream(out, crc), remaining);
					if (crc.getValue() != entry.getCrc()) throw new IOException();
				}
			}
		}
	}

	private static void validate(File[] files) throws IOException {
		if (files == null || files.length > MAX_FILES) throw new IOException();
		Set<String> classes = new HashSet<>();
		Set<String> names = new HashSet<>();
		Set<String> required = new HashSet<>();
		long remaining = MAX_ARCHIVE;
		for (File file : files) {
			if ((remaining -= file.length()) < 0) throw new IOException();
			String name = file.getName();
			names.add(name);
			JsonValue data = readData(file, classes);
			if (name.equals("game.dat")) {
				JsonValue hero = data.require("hero");
				int depth = data.getInt("depth");
				FloorLayout layout = FloorLayout.ofSize(data.getInt(FloorLayout.KEY, FloorLayout.CLASSIC.stride));
				if (!data.getBoolean("daily", false) && data.getString("custom_seed", "").isEmpty()) {
					long seed = data.getLong("seed");
					if (seed < 0 || seed >= DungeonSeed.TOTAL_SEEDS) throw new IOException();
				}
				String branch = data.getString("branch_id");
				if (!Hero.class.getName().equals(hero.getString("__className"))
						|| hero.getInt("HT") < 1 || hero.getInt("lvl") < 1
						|| !HeroClasses.fromSaveName(hero.getString("class")).name().equals(hero.getString("class"))
						|| !validFloor(layout, branch, depth)) throw new IOException();
				required.add(new File(GamesInProgress.depthFile(1, depth, branch)).getName());
				JsonValue generated = data.require("generated_levels");
				if (!generated.isArray() || generated.size >= MAX_FILES) throw new IOException();
				for (JsonValue entry = generated.child; entry != null; entry = entry.next) {
					String key = entry.asString();
					int split = key.lastIndexOf('_');
					if (split <= 0) throw new IOException();
					String id = key.substring(0, split);
					int floor = Integer.parseInt(key.substring(split + 1));
					if (!validFloor(layout, id, floor)) throw new IOException();
					required.add(new File(GamesInProgress.depthFile(1, floor, id)).getName());
				}
				checkVersion(data.getInt("version"));
			} else {
				JsonValue level = data.require("level");
				checkVersion(level.getInt("version"));
				int w = level.getInt("width"), h = level.getInt("height");
				JsonValue map = level.require("map");
				if (w < 3 || h < 3 || w > 512 || h > 512 || !map.isArray() || map.size != w * h
						|| !Level.class.isAssignableFrom(gameClass(level.getString("__className")))) throw new IOException();
				checkFlags(level.require("visited"), map.size);
				checkFlags(level.require("mapped"), map.size);
				for (JsonValue tile = map.child; tile != null; tile = tile.next) {
					if (!tile.isLong() || tile.asLong() < 0 || tile.asLong() >= Terrain.flags.length) throw new IOException();
				}
			}
		}
		if (required.isEmpty() || !names.containsAll(required)) throw new IOException();
	}

	// 导入先验证备份自己的楼层布局，不能根据最近一次打开的存档判断上限。
	private static boolean validFloor(FloorLayout layout, String branch, int depth) {
		return depth >= 1 && Branches.exists(branch)
				&& depth <= (Branches.MAIN.equals(branch) ? layout.last : Branches.get(branch).maxDepth);
	}

	private static void checkFlags(JsonValue flags, int size) throws IOException {
		if (!flags.isArray() || flags.size != size) throw new IOException();
		for (JsonValue flag = flags.child; flag != null; flag = flag.next) {
			if (!flag.isBoolean()) throw new IOException();
		}
	}

	private static void checkVersion(int version) throws IOException {
		if (version < ShatteredPixelDungeon.v1_4_3 || version > Game.versionCode) throw new IOException();
	}

	private static JsonValue readData(File file, Set<String> classes) throws IOException {
		// 存档本身也是压缩文件，外层 ZIP 的大小不能限制解包后的地图和角色数据。
		try (InputStream raw = new FileInputStream(file); InputStream in = new GZIPInputStream(raw)) {
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			copy(in, out, 8 * MB);
			JsonValue data = new JsonReader().parse(out.toString("UTF-8"));
			checkClasses(data, classes, 0);
			return data;
		}
	}

	private static void checkClasses(JsonValue node, Set<String> classes, int depth) throws IOException {
		if (depth > 96) throw new IOException();
		for (JsonValue child = node.child; child != null; child = child.next) {
			if ("__className".equals(child.name) && classes.add(child.asString())) gameClass(child.asString());
			if (child.child != null) checkClasses(child, classes, depth + 1);
		}
	}

	private static Class<?> gameClass(String name) throws IOException {
		if (!name.startsWith("com.shatteredpixel.shatteredpixeldungeon.")) throw new IOException();
		try {
			Class<?> type = ShatteredPixelDungeon.saveAlias(name);
			if (type == null) type = Class.forName(name, false, SaveBackup.class.getClassLoader());
			if (!Bundlable.class.isAssignableFrom(type)) throw new IOException();
			return type;
		} catch (ClassNotFoundException | LinkageError e) {
			throw new IOException(e);
		}
	}

	private static int copy(InputStream in, OutputStream out, int limit) throws IOException {
		byte[] buf = new byte[8192];
		int total = 0, n;
		while ((n = in.read(buf)) != -1) {
			if ((total += n) > limit) throw new IOException();
			out.write(buf, 0, n);
		}
		return total;
	}
}
