package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MagneticCrown;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class CrownFallback implements Scenario {
	public String describe() { return "最近的拉不动时才换目标，失败不消耗充能或回合"; }

	public void run(H h) {
		Arena.start(h);
		MagneticCrown crown = h.give(new MagneticCrown());
		h.useAndWait(crown, EquipableItem.AC_EQUIP);
		int origin = h.heroPos();
		int target = Arena.c(13, 10);
		Rat closest = Arena.dummy(h, Arena.c(13, 8));
		Rat block = Arena.dummy(h, Arena.c(13, 9));
		Rat second = Arena.dummy(h, Arena.c(11, 10));
		h.world("用不可移动的单位堵住两侧", () -> {
			block.properties.add(Char.Property.IMMOVABLE);
			second.properties.add(Char.Property.IMMOVABLE);
		});
		float before = h.now();
		h.use(crown, MagneticCrown.AC_ACTIVATE);
		h.input("两个候选都没有落点", () -> GameScene.handleCell(target));
		h.waitReady();
		h.check(h.heroPos() == origin && h.now() == before && h.get(() -> closest.pos == Arena.c(13, 8)
				&& "3/3".equals(crown.status())), "没有可移动的候选就不耗时、不消耗充能");
		h.world("移开英雄面前的障碍", second::banish);
		h.require(h.get(() -> Dungeon.level.trueDistance(closest.pos, target) < Dungeon.level.trueDistance(origin, target)
				&& Dungeon.level.heroFOV[closest.pos] && Dungeon.level.heroFOV[target]), "近处目标确实在视野和范围内");
		h.use(crown, MagneticCrown.AC_ACTIVATE);
		h.input("最近的敌人被阻挡", () -> GameScene.handleCell(target));
		h.waitReady();
		h.check(h.heroPos() == target && h.get(() -> closest.pos == Arena.c(13, 8)), "略过被堵住的敌人，拉动次近的英雄");
		h.check(h.now() == before + 1 && h.get(() -> "2/3".equals(crown.status())
				&& Reflect.<Integer>get(crown, "exp") == 3), "只结算一次回合、充能和经验");
		h.world("挪开近处的障碍", block::banish);
		h.placeHero(origin);
		h.useOn(crown, MagneticCrown.AC_ACTIVATE, target);
		h.check(h.get(() -> closest.pos == target && Dungeon.hero.pos == origin), "无遮挡时仍优先拉动最近的敌人");
	}
}
