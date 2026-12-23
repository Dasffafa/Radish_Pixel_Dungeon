package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Bones;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Longsword;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GnollKingBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.noosa.Game;
import rpdtest.Reflect;

import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_TwinKingFall implements Scenario {

	@Override
	public String describe() {
		return "双王层坠落物、英雄和上局遗骸进入入口周围五乘五的安全格，避开楼梯和封场线";
	}

	private boolean safe(int cell) {
		Level level = Dungeon.level;
		return cell >= 0 && level.distance(level.entrance(), cell) <= 2
				&& level.getTransition(cell) == null && level.passable[cell] && !level.pit[cell];
	}

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "RPDTEST");
		h.setHeroHP(300, 300);
		h.gotoLevel(17, null);
		h.closeWindows();
		h.world("从洞穴末层坠落", () -> {
			Statistics.gnollMustBoss = true;
			Statistics.DM300MustBoss = false;
			Reflect.setStatic(Bones.class, "layout", Dungeon.layout);
			Reflect.setStatic(Bones.class, "depth", 18);
			Reflect.setStatic(Bones.class, "branchId", Branches.MAIN);
			Reflect.setStatic(Bones.class, "heroClass", HeroClasses.WARRIOR);
			for (int i = 0; i < 32; i++) Dungeon.dropToChasm(new Longsword());
			InterlevelScene.mode = InterlevelScene.Mode.FALL;
			InterlevelScene.fallIntoPit = false;
			Game.switchScene(InterlevelScene.class);
		});
		h.waitReady();
		h.closeWindows();
		h.require(h.get(() -> Dungeon.depth == 18 && Dungeon.level instanceof GnollKingBossLevel), "实际进入双王层");
		h.check(h.get(() -> safe(Dungeon.hero.pos) && !Dungeon.level.locked), "落在入口附近，不踩楼梯或提前封场");
		h.world("在新地图成为活动楼层之前查询楼梯", () -> {
			Level loaded = Dungeon.level;
			try {
				Dungeon.level = new GnollKingBossLevel();
				h.check(loaded.getTransition(loaded.entrance()) != null, "按被查询地图自身宽度定位楼梯");
			} finally {
				Dungeon.level = loaded;
			}
		});
		verify(h);
		h.saveAndReload();
		verify(h);
		h.world("复核通常坠落、陷坑坠落和战后新入口", () -> {
			for (int pass = 0; pass < 2; pass++) {
				boolean valid = true;
				for (int n = 0; n < 512; n++) valid &= safe(Dungeon.level.fallCell((n & 1) == 0));
				h.check(valid, "第 " + (pass + 1) + " 处入口的 512 个落点均有效");
				if (pass == 0) Dungeon.level.unseal();
			}
		});
	}

	private void verify(H h) {
		h.world("核对坠落物和上局遗骸", () -> {
			int remains = 0, swords = 0;
			boolean valid = true;
			for (Heap heap : Dungeon.level.heaps.valueList()) {
				if (heap.type == Heap.Type.REMAINS && safe(heap.pos)) remains++;
				for (Item item : heap.items) if (item instanceof Longsword) {
					swords++;
					valid &= safe(heap.pos) && heap.type == Heap.Type.HEAP;
				}
			}
			h.check(remains == 1, "入口旁恰有一处上局遗骸");
			h.check(swords == 32 && valid, "三十二件坠落物未丢失、不混入遗骸且都在安全区");
		});
	}
}
