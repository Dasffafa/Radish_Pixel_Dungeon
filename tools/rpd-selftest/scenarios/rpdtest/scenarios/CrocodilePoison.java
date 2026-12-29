package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.SkeletonKey;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoCell;
import rpdtest.H;
import rpdtest.Scenario;

import static rpdtest.scenarios.CrocodileDive.*;
import static rpdtest.scenarios.RegionBossSupport.*;

public class CrocodilePoison implements Scenario {

	public String describe() { return "水下保留原时间，洗掉火与淤泥，中毒死亡在潜水点结算一次"; }

	public void run(H h) {
		int step = pool(h);
		SewerCrocodile boss = h.get(() -> find(SewerCrocodile.class));
		int origin = boss.pos + step;
		int id = h.get(boss::id);
		h.world("带有多种状态和小数行动时间", () -> {
			Buff.affect(boss, Poison.class).set(12);
			Buff.affect(boss, Burning.class).reignite(boss);
			Buff.affect(boss, Ooze.class).set(9);
			Buff.prolong(boss, Slow.class, 10);
			boss.time = Actor.now() + .375f;
			boss.move(origin, false);
			h.require(hidden(), "成功潜水");
			h.check(boss.buff(Burning.class) == null && boss.buff(Ooze.class) == null, "入水灭火并洗掉淤泥");
			h.check(boss.buff(Poison.class) != null && Actor.all().contains(boss.buff(Poison.class)), "毒的行动仍在队列");
			h.check(boss.cooldown() == .375f && Actor.findById(id) == boss, "潜水不重设时间和编号");
			Level.set(origin + Dungeon.level.width() * 2, Terrain.WATER);
			SewerBossLevel.Crocodile floor = (SewerBossLevel.Crocodile) Dungeon.level;
			h.check(floor.dangerousWater(origin + step) && !floor.dangerousWater(origin + Dungeon.level.width() * 2),
					"只标记相连的水面");
		});
		h.examine(origin + step);
		h.check(h.findWindow(WndInfoCell.class) != null, "潜水格仍可检视");
		h.screenshot("water");
		h.closeWindows();
		advance(h, 1);
		h.world("水下首轮", () -> {
			h.check(boss.HP < 108 && boss.HP > 90 && BossHealthBar.isAssigned(boss), "毒持续掉血且血条保留");
			h.check(boss.cooldown() == 1.375f && hidden(), "减速按照本体的行动间隔生效，余时 " + boss.cooldown());
		});
		h.saveAndReload();
		h.world("潜伏中重载", () -> {
			SewerCrocodile restored = (SewerCrocodile) Actor.findById(id);
			h.require(restored != null && !restored.isActive() && restored.sprite != null, "原对象回到队列但不占格");
			h.check(restored.cooldown() == 1.375f && restored.buff(Poison.class) != null, "小数时间和毒均保存");
			h.check(!restored.sprite.visible && BossHealthBar.isAssigned(restored), "隐藏精灵，不隐藏首领血条");
			restored.HP = 1;
		});
		advance(h, 1);
		h.world("水下毒杀", () -> {
			h.require(!hidden() && !Dungeon.level.locked && Actor.findById(id) == null, "潜伏结束，机关解锁");
			h.check(!BossHealthBar.isAssigned() && Actor.findChar(origin) == null, "没有残留血条或占格");
			h.check(items(SkeletonKey.class) == 1 && items(GooBlob.class) >= 2, "钥匙和材料正常发放");
			for (Heap heap : Dungeon.level.heaps.valueList()) {
				for (Object item : heap.items) {
					if (item instanceof SkeletonKey || item instanceof GooBlob) h.check(heap.pos == origin, "物品落在潜水点");
				}
			}
		});
		h.saveAndReload();
		advance(h, 3);
		h.check(h.get(() -> !hidden() && !Dungeon.level.locked && items(SkeletonKey.class) == 1
				&& Dungeon.level.mobs.stream().noneMatch(SewerCrocodile.class::isInstance)), "死亡重载不复活不重复发钥匙");
	}
}
