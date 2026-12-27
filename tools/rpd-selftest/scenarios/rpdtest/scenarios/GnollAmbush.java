package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfGnollKing;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfGnollKing.MirrorGnoll;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Flail;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class GnollAmbush implements Scenario {
	@Override public String describe() { return "友方豺狼幻影能被英雄伏击，保留武器限制与敌方闪避"; }

	@Override public void run(H h) {
		Arena.start(h);
		int cell = Arena.c(11, 10);
		h.world("法杖召唤", () -> new WandOfGnollKing().spawnGnoll(cell));
		h.saveAndReload();
		h.world("友方与敌方的伏击判定", () -> {
			Hero hero = Dungeon.hero;
			MirrorGnoll ally = (MirrorGnoll) Actor.findChar(cell);
			h.require(ally != null && ally.alignment == Char.Alignment.ALLY, "幻影按友方恢复");
			Reflect.set(ally, "enemySeen", true);
			ally.fieldOfView = new boolean[Dungeon.level.length()];
			Dungeon.level.updateFieldOfView(ally, ally.fieldOfView);
			hero.belongings.weapon = null;
			h.check(ally.surprisedBy(hero) && ally.defenseSkill(hero) == 0 && Char.hit(hero, ally, 0f, false),
					"友方幻影看到英雄也能被伏击，零命中仍能打中");
			Rat rat = new Rat();
			h.check(!ally.surprisedBy(rat) && ally.defenseSkill(rat) == 4 + Dungeon.scalingDepth(), "其他怪物没有额外命中");
			hero.belongings.weapon = new Flail();
			h.check(!ally.surprisedBy(hero), "链枷仍不能伏击");
			hero.belongings.weapon = null;
			ally.alignment = Char.Alignment.ENEMY;
			h.check(!ally.surprisedBy(hero) && ally.defenseSkill(hero) > 0, "敌对幻影仍然能闪避");
			ally.alignment = Char.Alignment.ALLY;
			h.check(hero.attack(ally) && !ally.isAlive(), "英雄实际攻击击碎幻影");
		});
	}
}
