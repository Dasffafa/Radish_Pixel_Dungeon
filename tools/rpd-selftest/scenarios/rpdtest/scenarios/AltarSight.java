package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DimSight;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DimAltar;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import rpdtest.H;
import rpdtest.Scenario;

public class AltarSight implements Scenario {
	public String describe() { return "噬光供桌代价、火把、短视、额外感知及读档"; }

	private boolean sees(int n) {
		return Dungeon.level.heroFOV[Arena.c(10+n, 10)];
	}

	private void open(H h) {
		h.input("点击供桌", () -> GameScene.handleCell(Arena.c(9, 10)));
		h.frames(10);
		h.require(h.findWindow(WndOptions.class) != null, "确认代价");
	}

	public void run(H h) {
		Arena.start(h);
		DimAltar altar = h.spawn(new DimAltar(), Arena.c(9, 10));
		h.world("火把照亮黑暗", () -> {
			Dungeon.level.viewDistance = 2;
			Buff.affect(Dungeon.hero, Light.class, 50f);
			Dungeon.observe();
		});
		h.check(h.get(() -> sees(6)), "起初能看清第六格");
		open(h);
		h.screenshot("offer");
		h.chooseOption(1);
		h.check(h.get(() -> Dungeon.hero.buff(DimSight.class) == null && Dungeon.level.mobs.contains(altar)), "取消不付代价");
		h.world("满包", () -> {
			Bag bag = Dungeon.hero.belongings.backpack;
			while (bag.items.size() < bag.capacity()) bag.items.add(new Dagger());
		});
		open(h);
		h.chooseOption(0);
		h.check(h.get(() -> Dungeon.hero.buff(DimSight.class) == null && Dungeon.level.mobs.contains(altar)), "满包不受罚");
		h.world("腾出位置", () -> Dungeon.hero.belongings.backpack.items.removeIf(i -> i instanceof Dagger));
		open(h);
		h.chooseOption(0);
		h.waitReady();
		h.check(h.get(() -> Dungeon.hero.belongings.getItem(SmallRation.class) != null
				&& !Dungeon.level.mobs.contains(altar) && Dungeon.hero.buff(DimSight.class) != null), "拿走小包口粮才受限");
		h.check(h.get(() -> Dungeon.hero.buff(DimSight.class).visualcooldown() == 10f), "领取完成时显示十回合");
		h.check(h.get(() -> sees(3) && !sees(4) && Dungeon.hero.viewDistance == 6), "火把还在，普通视野止于三格");
		h.saveAndReload();
		h.frames(36);
		h.screenshot("dim");
		h.check(h.get(() -> sees(3) && !sees(4) && Dungeon.hero.buff(DimSight.class) != null
				&& Dungeon.level.mobs.stream().noneMatch(DimAltar.class::isInstance)), "重载保留代价，无重复供桌");
		h.world("更暗的楼层和额外感知", () -> {
			Dungeon.level.viewDistance = 2;
			Buff.detach(Dungeon.hero, Light.class);
			h.check(sees(2) && !sees(3), "短视不增加视距");
			Buff.affect(Dungeon.hero, MindVision.class, 12f).distance = 5;
			Dungeon.observe();
			h.check(sees(5), "感知不受自然视野限制");
			Buff.detach(Dungeon.hero, MindVision.class);
			Buff.affect(Dungeon.hero, Light.class, 50f);
			h.check(!sees(4), "再点火把仍受限");
		});
		h.rest(9);
		h.check(h.get(() -> !sees(4) && Dungeon.hero.buff(DimSight.class).visualcooldown() == 1f), "领取后九回合仍受限");
		h.rest(1);
		h.check(h.get(() -> sees(6) && Dungeon.hero.buff(DimSight.class) == null), "十回合到期恢复火把照明");
	}
}
