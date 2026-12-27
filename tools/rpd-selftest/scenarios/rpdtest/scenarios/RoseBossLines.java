package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultBossElemental;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose.GhostHero;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class RoseBossLines implements Scenario {
	public String describe() {
		return "悲伤幽灵按在场首领说话，双王同场、单独在场和无血条菌核各自只回应一次";
	}

	private static class Listener extends GhostHero {
		int count;
		String line;
		Listener() { super(new DriedRose()); }
		@Override public void yell(String text) {
			count++;
			line = text;
		}
	}

	private void expect(H h, Listener ghost, Class<?> owner, String prefix, String label) {
		Set<String> lines = new HashSet<>();
		for (int i = 1; i <= 3; i++) {
			String key = prefix + i;
			h.require(Messages.isAvailable(owner, key), label + " 有台词 " + key);
			lines.add(Messages.get(owner, key));
		}
		int before = ghost.count;
		ghost.sayBoss();
		ghost.sayBoss();
		h.check(ghost.count == before + 1 && lines.size() == 3 && lines.contains(ghost.line),
				label + " 只回应一次，台词为 " + ghost.line);
	}

	private void checkBosses(H h, Mob[] slots) {
		Mob[] bosses = {new Goo(), new Tengu(), new BigSnake_Zikk(), new DM300(), new DwarfKing(),
				new YogDzewa(), new SewerCrocodile(), new Warden(), new LegendaryFelon(), new CaveDragon(),
				new DwarfMech(), new CrystalSpire(), new GnollGeomancer(), new VaultBossElemental()};
		String[] original = {"goo", "tengu", "snake", "dm300", "king", "yog"};
		Listener ghost = new Listener();
		for (int i = 0; i < bosses.length; i++) {
			Mob boss = slots[slots.length-1] = bosses[i];
			int count = ghost.count;
			ghost.sayBoss();
			h.check(ghost.count == count, "忽略不在本层的 " + boss.name());
			Dungeon.level.mobs.add(boss);
			if (i < original.length) {
				expect(h, ghost, GhostHero.class, "seen_" + original[i] + "_", boss.name());
			} else {
				expect(h, ghost, boss.getClass(), "ghost_", boss.name());
			}
			Dungeon.level.mobs.remove(boss);
		}
		Arrays.fill(slots, null);
		for (int first = 0; first < 2; first++) {
			Mob king = slots[first] = new GnollKing();
			Mob shaman = slots[1-first] = new GnollShamanKing();
			Dungeon.level.mobs.add(king);
			Dungeon.level.mobs.add(shaman);
			expect(h, ghost, GhostHero.class, "seen_twins_", "双王同场");
			slots[0] = slots[1];
			slots[1] = first == 0 ? king : shaman;
			int count = ghost.count;
			ghost.sayBoss();
			h.check(ghost.count == count, "调换血条顺序不重说");
			slots[0].HP = 0;
			expect(h, ghost, slots[1].getClass(), "ghost_", slots[1].name() + " 单独在场");
			Dungeon.level.mobs.remove(king);
			Dungeon.level.mobs.remove(shaman);
		}
		Arrays.fill(slots, null);
	}

	private void checkMine(H h) {
		MiningLevel mine = new MiningLevel();
		mine.mobs = new HashSet<>();
		mine.heroFOV = new boolean[25];
		FungalCore core = new FungalCore();
		core.pos = 12;
		mine.mobs.add(core);
		Dungeon.level = mine;
		Listener ghost = new Listener();
		ghost.sayBoss();
		h.check(ghost.count == 0, "未见且未受伤的菌核不泄露位置");
		mine.heroFOV[12] = true;
		expect(h, ghost, FungalCore.class, "ghost_", "见到菌核");
		mine.heroFOV[12] = false;
		core.HP--;
		expect(h, new Listener(), FungalCore.class, "ghost_", "受伤的菌核");
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		h.world("中英文首领台词", () -> {
			Level old = Dungeon.level;
			Mob[] slots = Reflect.getStatic(BossHealthBar.class, "bosses");
			Mob[] before = slots.clone();
			Languages language = Messages.lang();
			try {
				for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
					Messages.setup(lang);
					Arrays.fill(slots, null);
					Dungeon.level = old;
					checkBosses(h, slots);
					checkMine(h);
				}
			} finally {
				Dungeon.level = old;
				System.arraycopy(before, 0, slots, 0, slots.length);
				Messages.setup(language);
			}
		});
	}
}
