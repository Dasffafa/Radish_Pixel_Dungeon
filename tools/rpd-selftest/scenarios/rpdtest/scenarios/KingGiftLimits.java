package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.KingAltars;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.RatKing;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.RatKingsGift;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Scenario;

import static rpdtest.scenarios.KingAudience.*;
import static rpdtest.scenarios.KingRituals.*;
import static rpdtest.scenarios.RegionBossSupport.*;

public class KingGiftLimits implements Scenario {

	public String describe() { return "鼠化术满包、最后一格、第三次消耗、换层前清场与机甲隔离"; }

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "RATPARTY");
		h.gotoLevel(24, CityBossLevel.Mech.class);
		h.check(h.get(() -> count(RatKing.class) == 0), "机甲层没有楼梯鼠王");
		h.gotoLevel(24, CityBossLevel.class);
		h.world("模拟旧档楼梯四角已有物品", () -> {
			visitor().banish();
			int w = Dungeon.level.width();
			for (int offset : new int[]{1 - w, -1 - w, 1 + w, -1 + w}) {
				Dungeon.level.drop(new Dagger(), Dungeon.level.entrance() + offset);
			}
		});
		h.saveAndReload();
		h.checkFatal(h.get(() -> count(RatKing.class) == 1 && Dungeon.level.heaps.get(visitor().pos) == null
				&& visitor().distance(Dungeon.hero) == 1), "补位避开楼梯与现有物品");
		h.world("填满背包", () -> {
			Bag pack = Dungeon.hero.belongings.backpack;
			while (pack.items.size() < pack.capacity()) pack.items.add(new Dagger());
		});
		talk(h);
		h.screenshot("no-room");
		h.closeWindows();
		h.check(h.get(() -> gift() == null && items(Bomb.class) + bombs() == 0), "满包时赠礼保留，不能反复拿炸弹");
		h.world("只空出一格", () -> {
			Bag pack = Dungeon.hero.belongings.backpack;
			pack.items.remove(pack.items.size() - 1);
		});
		talk(h);
		h.screenshot("bombs-on-floor");
		h.closeWindows();
		h.checkFatal(h.get(() -> gift() != null && items(Bomb.class) == 2 && bombs() == 0), "最后一格先放体验道具，炸弹落地");
		h.saveAndReload();
		talk(h);
		h.closeWindows();
		h.check(h.get(() -> items(Bomb.class) == 2 && bombs() == 0 && count(RatKing.class) == 1), "重载不重复发放");
		h.setHeroHP(2000, 2000);
		enterCourt(h);
		h.world("第三次试用也要正常结算护盾", () -> {
			Buff.affect(find(KingAltars.Caster.class), DwarfKing.KingDamager.class);
		});
		RatKingsGift item = h.get(KingAudience::gift);
		h.world("体验道具设为快捷栏", () -> Dungeon.quickslot.setSlot(0, item));
		for (int uses = 3; uses > 0; uses--) {
			int cell = h.get(() -> Dungeon.level.mobs.stream().filter(m -> m.buff(DwarfKing.KingDamager.class) != null)
					.filter(KingAltars::canRatify).mapToInt(m -> m.pos).min().orElse(-1));
			h.checkFatal(cell >= 0, "还有可以鼠化的爪牙");
			choose(h, 1);
			h.selectCell(cell);
			h.frames(4);
			int cast = 4 - uses;
			h.check(h.get(() -> king().shielding() == 300 - 25 * cast
					&& count(KingAltars.Companion.class) == cast), "每次化友结算一名爪牙，已施法 " + cast + " 次");
		}
		h.check(h.get(() -> gift() == null && Dungeon.quickslot.getItem(0) != item && GameScene.defaultCellSelection()),
				"第三次后道具消失，清空快捷栏");
		h.world("清场", () -> king().forcedExecute(Dungeon.hero));
		h.frames(8);
		h.closeWindows();
		h.check(h.get(() -> count(KingAltars.Companion.class) == 0 && !Dungeon.level.locked), "三只友鼠随战斗结束消失");
	}
}
