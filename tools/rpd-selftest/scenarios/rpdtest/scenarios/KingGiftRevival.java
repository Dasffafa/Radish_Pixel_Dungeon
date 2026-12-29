package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.KingAltars;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.RatKing;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.RatKingsGift;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.Game;
import rpdtest.H;
import rpdtest.Scenario;

import static rpdtest.scenarios.KingAudience.*;
import static rpdtest.scenarios.KingRituals.*;
import static rpdtest.scenarios.RegionBossSupport.*;

public class KingGiftRevival implements Scenario {
	public String describe() { return "王座厅普通十字架复活，保留剩余次数、不重复发礼"; }

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "RATREBORN");
		h.setHeroHP(2000, 2000);
		h.gotoLevel(24, CityBossLevel.class);
		talk(h);
		h.closeWindows();
		int n = h.get(KingAudience::bombs);
		enterCourt(h);
		choose(h, 1);
		h.selectCell(h.get(() -> find(DwarfKing.DKGolem.class).pos));
		h.frames(8);
		h.checkFatal(h.get(() -> gift().status().equals("2") && count(KingAltars.Companion.class) == 1), "已使用一次");
		h.saveAndReload();
		h.world("封门后普通复活", () -> {
			h.require(Dungeon.level.locked, "已封门");
			InterlevelScene.mode = InterlevelScene.Mode.RESURRECT;
			Game.switchScene(InterlevelScene.class);
		});
		h.waitReady();
		h.frames(8);
		h.checkFatal(h.get(() -> Dungeon.level.getClass() == CityBossLevel.class && !Dungeon.level.locked
				&& count(RatKing.class) == 1 && count(KingAltars.Companion.class) == 0), "重建王座厅，友鼠不跨战斗");
		int pack = h.get(() -> {
			for (Heap heap : Dungeon.level.heaps.valueList()) {
				if (heap.peek() instanceof LostBackpack) return heap.pos;
			}
			return -1;
		});
		h.checkFatal(h.get(() -> pack >= 0 && pack != visitor().pos && Dungeon.hero.pos != visitor().pos), "复活人与背包均避开鼠王");
		h.placeHero(pack);
		h.tap(pack);
		h.waitReady();
		h.checkFatal(h.get(() -> !Dungeon.hero.belongings.lostInventory()), "可回收背包");
		h.placeHero(h.get(() -> Dungeon.level.entrance()));
		talk(h);
		h.closeWindows();
		h.check(h.get(() -> gift() != null && gift().status().equals("2")
				&& Dungeon.hero.belongings.getAllItems(RatKingsGift.class).size() == 1 && bombs() == n),
				"读档、重建后赠礼仍只有原来一份，不能刷新次数或炸弹");
		h.world("物品掉在鼠王脚下", () -> Dungeon.level.drop(new Dagger(), visitor().pos));
		advance(h, 2);
		h.check(h.get(() -> Dungeon.level.heaps.get(visitor().pos) == null && items(Dagger.class) == 1),
				"不动的鼠王会把物品让到旁边");
		enterCourt(h);
		int left = h.get(() -> find(DwarfKing.DKMonk.class).pos);
		int center = h.get(() -> find(DwarfKing.DKGolem.class).pos);
		h.world("第二只的视野来自第一只身上的预知护符", () -> {
			Dungeon.hero.viewDistance = Dungeon.level.viewDistance = 1;
			Dungeon.observe();
			h.require(!Dungeon.level.heroFOV[left], "视距外");
			Buff.append(Dungeon.hero, TalismanOfForesight.CharAwareness.class, 5).charID = find(DwarfKing.DKGolem.class).id();
			Dungeon.observe();
			h.require(KingAltars.canRatify(find(DwarfKing.DKMonk.class))
					&& KingAltars.canRatify(find(DwarfKing.DKGolem.class)), "护符使两只均可见");
		});
		choose(h, 0);
		h.input("选第一名", () -> GameScene.handleCell(center));
		h.selectCell(left);
		h.frames(8);
		h.check(h.get(() -> count(KingAltars.CourtRat.class) == 2 && gift().status().equals("1")
				&& !Dungeon.level.heroFOV[left]), "提供视野的一只先变鼠，另一只也能兑现");
		h.world("再一次普通复活", () -> {
			InterlevelScene.mode = InterlevelScene.Mode.RESURRECT;
			Game.switchScene(InterlevelScene.class);
		});
		h.waitReady();
		h.frames(8);
		h.check(h.get(() -> Dungeon.hero.belongings.lostInventory() && gift() != null
				&& gift().status().equals("1")), "再次复活仍能使用最后一次");
		h.placeHero(h.get(() -> Dungeon.level.entrance()));
		enterCourt(h);
		h.world("不取回背包直接击败国王", () -> king().forcedExecute(Dungeon.hero));
		h.frames(8);
		h.closeWindows();
		h.check(h.get(() -> !Dungeon.level.locked && Dungeon.hero.belongings.backpack.items.stream()
				.noneMatch(i -> i instanceof RatKingsGift)), "战后不能在遗失背包中留下失效道具");
	}
}
