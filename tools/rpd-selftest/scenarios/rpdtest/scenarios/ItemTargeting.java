package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MagneticCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MakeshiftSlingshot;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Scenario;

public class ItemTargeting implements Scenario {
	@Override
	public String describe() {
		return "投石索自瞄不消耗，磁力王冠成功拖拽才扣充能并解除隐形";
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.WARRIOR, "RPDTEST");
		MakeshiftSlingshot sling = h.give(new MakeshiftSlingshot());
		ThrowingStone stone = h.give(new ThrowingStone());
		int stones = h.get(stone::quantity);
		float start = h.now();
		h.use(sling, MakeshiftSlingshot.AC_USE);
		h.input("投石索瞄准自己", () -> GameScene.handleCell(Dungeon.hero.pos));
		h.check(h.get(() -> Dungeon.hero.belongings.contains(sling)
				&& Dungeon.hero.belongings.contains(stone) && stone.quantity() == stones)
				&& h.now() == start, "取消自瞄后保留物品和回合");

		MagneticCrown crown = h.give(new MagneticCrown());
		h.useAndWait(crown, EquipableItem.AC_EQUIP);
		h.affect(h.get(() -> Dungeon.hero), Invisibility.class, 8f);
		int origin = h.heroPos();
		h.use(crown, MagneticCrown.AC_ACTIVATE);
		h.input("王冠选择原地", () -> GameScene.handleCell(origin));
		h.check(h.get(() -> Dungeon.hero.buff(Invisibility.class) != null
				&& "3/3".equals(crown.status())), "未移动时保留隐形和充能");
		h.useOn(crown, MagneticCrown.AC_ACTIVATE, origin + 2);
		h.check(h.get(() -> Dungeon.hero.pos == origin + 2 && Dungeon.hero.buff(Invisibility.class) == null
				&& "2/3".equals(crown.status())), "王冠拖拽成功，消耗一充能并解除隐形");
		h.check(h.get(() -> experience(crown)) == 3, "拖拽自身获得3经验");
		h.world("神器充能", () -> ArtifactRecharge.chargeArtifacts(Dungeon.hero, 4f));
		h.check(h.get(() -> "3/3".equals(crown.status())), "四回合神器充能恢复一充能");
		h.spawn(new Rat(), origin + 6);
		h.useOn(crown, MagneticCrown.AC_ACTIVATE, origin + 4);
		h.check(h.heroPos() == origin + 4, "与敌人等距时优先拉友军");
		int trap = origin + 2;
		h.world("放置警报陷阱", () -> {
			Level.set(trap, Terrain.TRAP);
			Dungeon.level.setTrap(new AlarmTrap().reveal(), trap);
		});
		h.useOn(crown, MagneticCrown.AC_ACTIVATE, trap);
		h.check(h.get(() -> experience(crown) == 21 && Dungeon.hero.pos == trap), "首次拉到有效陷阱获得15经验");
		int pit = origin - 1;
		Rat victim = h.spawn(new Rat(), pit - 1);
		h.world("设置深渊", () -> Level.set(pit, Terrain.CHASM));
		h.useOn(crown, MagneticCrown.AC_ACTIVATE, pit);
		h.check(h.get(() -> experience(crown) == 30 && !victim.isAlive()), "优先拉更近的敌人，坠落获得9经验");
	}

	private static int experience(MagneticCrown crown) {
		Bundle data = new Bundle();
		crown.storeInBundle(data);
		return data.getInt("exp");
	}
}
