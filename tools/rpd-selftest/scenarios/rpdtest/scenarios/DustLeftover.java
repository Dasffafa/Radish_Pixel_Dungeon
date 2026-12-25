package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Wandmaker;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CorpseDust;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CorpseDust.DustGhostSpawner;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndWandmaker;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class DustLeftover implements Scenario {
	public String describe() { return "测试副本已交差，再捡墓室尸尘也能放下"; }

	public void run(H h) {
		Arena.start(h);
		Hero hero = h.get(() -> Dungeon.hero);
		Wandmaker maker = DustQuest.prepare(h, hero);
		CorpseDust original = new CorpseDust();
		h.world("仅用测试副本交任务", () -> maker.interact(hero));
		h.frames(6);
		WndWandmaker dialog = h.findWindow(WndWandmaker.class);
		h.require(dialog != null, "老杖匠打开交付窗口");
		h.screenshot("handover");
		h.world("提交副本", () -> Reflect.call(dialog, "selectReward", new Class<?>[]{Item.class}, Wandmaker.Quest.wand1));
		h.waitReady();
		h.world("任务结束再拾取墓室尸尘", () -> Dungeon.level.drop(original, hero.pos));
		h.tap(h.heroPos());
		h.check(h.get(() -> hero.belongings.contains(original) && original.actions(hero).contains(Item.AC_DROP)), "任务结束可放下多余尸尘");
		h.saveAndReload();
		CorpseDust copy = h.get(() -> Dungeon.hero.belongings.getItem(CorpseDust.class));
		h.require(copy != null && h.get(() -> copy.actions(Dungeon.hero).contains(Item.AC_DROP)), "交付后读档也能清理");
		h.world("普通模式不受影响", () -> {
			Dungeon.challenges &= ~Challenges.TEST_MODE;
			h.check(copy.actions(Dungeon.hero).isEmpty(), "普通模式始终不能放下任务原件");
			Dungeon.challenges |= Challenges.TEST_MODE;
		});
		h.use(copy, Item.AC_DROP);
		h.waitReady();
		h.check(h.get(() -> Dungeon.hero.belongings.getItem(CorpseDust.class) == null
				&& Dungeon.hero.buff(DustGhostSpawner.class) == null), "交付后放下多余原件可正常结束召唤");
	}
}
