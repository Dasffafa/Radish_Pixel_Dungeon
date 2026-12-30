package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Web;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.PulseWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TrapHack;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Scenario;

public class PulseWeb implements Scenario {
	public String describe() { return "蛛网挡住弹道，但不跳过网上的敌人，骇客混合目标按整发扣费"; }

	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		int cell = h.heroPos()+4, w = h.get(() -> Dungeon.level.width());
		PulseWand wand = h.get(() -> Dungeon.hero.belongings.getItem(PulseWand.class));
		Rat onWeb = Arena.dummy(h, cell);
		Rat beyond = Arena.dummy(h, cell+2);
		h.world("普通工程师瞄准网后", () -> {
			GameScene.add(Blob.seed(cell, 10, Web.class));
			wand.curCharges = 1;
			h.require(Dungeon.level.solid[cell] && wand.targetingPos(Dungeon.hero, cell+2) == cell, "蛛网拦截落点");
		});
		h.useOn(wand, Wand.AC_ZAP, cell+2);
		h.check(h.get(() -> onWeb.buff(Paralysis.class) != null && onWeb.paralysed > 0), "落点上的敌人正常麻痹");
		h.check(h.get(() -> beyond.buff(Paralysis.class) == null && wand.curCharges == 0), "不穿网，不免充能");
		h.screenshot("pulse-web");
		Rat edge = Arena.dummy(h, cell+w+1);
		h.world("骇客范围混合陷阱和敌人", () -> {
			Dungeon.hero.subClass = HeroSubClasses.HACKER;
			Talent.initSubclassTalents(Dungeon.hero);
			onWeb.banish();
			Level.set(cell-1, Terrain.TRAP);
			Dungeon.level.setTrap(new AlarmTrap().reveal(), cell-1);
			GameScene.add(Blob.seed(cell+w+1, 10, Web.class));
			wand.curCharges = 0;
			wand.partialCharge = 0.5f;
			h.check(!wand.tryToZap(Dungeon.hero, cell), "网上有敌人时不能以陷阱价施法");
			wand.curCharges = 1;
			wand.partialCharge = 0;
		});
		h.useOn(wand, Wand.AC_ZAP, cell);
		h.check(h.get(() -> edge.buff(Paralysis.class) != null && wand.curCharges == 0 && wand.partialCharge < 0.3f
				&& TrapHack.isHacked(Dungeon.level.traps.get(cell-1))), "只有网中敌人和陷阱也消耗整发");
		h.world("去掉上次麻痹", () -> {
			Buff.detach(edge, Paralysis.class);
			wand.curCharges = 1;
		});
		Rat plain = Arena.dummy(h, cell+w-1);
		h.useOn(wand, Wand.AC_ZAP, cell);
		h.check(h.get(() -> edge.buff(Paralysis.class) != null && plain.buff(Paralysis.class) != null),
				"九宫格内有网和无网的敌人都受控");
	}
}
