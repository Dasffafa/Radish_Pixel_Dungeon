package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;
import static rpdtest.scenarios.RegionBossSupport.*;

public class MechTactics implements Scenario {
	public String describe() { return "投弹边界、机枪误伤、炸弹推移与毒气免疫"; }

	public void run(H h) {
		MechBattle.enter(h);
		int center = h.heroPos();
		h.world("投向入口门内和出口门内", () -> {
			CityBossLevel.Mech level = (CityBossLevel.Mech) Dungeon.level;
			DwarfMech mech = find(DwarfMech.class);
			for (int edge : new int[]{-5, 5}) {
				int cell = CityBossLevel.throne + edge * level.width();
				for (int i=0; i<12; i++) {
					Reflect.call(mech, "placeBombs", new Class[]{int.class}, cell);
					PrimedBomb bomb = find(PrimedBomb.class);
					h.check(level.insideArena(bomb.pos), "投弹限制在门内 " + bomb.pos);
					bomb.banish();
				}
			}
			Buff.prolong(mech, DwarfMech.BombCooldown.class, 20);
		});
		advance(h, 1);
		h.require(h.get(() -> pending(find(DwarfMech.class)).equals("GUN")), "锁定十字");
		h.world("炸弹进入十字", () -> {
			PrimedBomb bomb = new PrimedBomb();
			bomb.pos = center+1;
			GameScene.add(bomb, 1);
			h.check(bomb.isImmune(ToxicGas.class), "非生物免疫毒气");
		});
		advance(h, 1);
		h.world("检查扫射并推动炸弹", () -> {
			PrimedBomb bomb = find(PrimedBomb.class);
			h.check(bomb.HP < bomb.HT, "扫射可以误伤炸弹");
			WandOfBlastWave.throwChar(bomb, new Ballistica(bomb.pos, center+3, Ballistica.PROJECTILE), 1, false, false, Dungeon.hero);
		});
		advance(h, 1);
		h.check(h.get(() -> find(PrimedBomb.class).pos == center+2), "预热中也能被推开");
		h.world("移除炸弹", () -> find(PrimedBomb.class).banish());
		advance(h, 1);
		advance(h, 1);
		h.require(h.get(() -> pending(find(DwarfMech.class)).equals("SHELL")), "预警击退弹");
		int hp = h.get(() -> Dungeon.hero.HP);
		h.walkTo(center+1);
		h.walkTo(center+2);
		h.check(h.get(() -> Dungeon.hero.pos == center+2 && Dungeon.hero.HP == hp
				&& pending(find(DwarfMech.class)).equals("null")), "连走两步脱离击退弹");
		move(h, center);
		h.world("复测落点侧面的击退方向", () -> {
			DwarfMech mech = find(DwarfMech.class);
			Buff.detach(mech, DwarfMech.ShellCooldown.class);
			Buff.prolong(mech, DwarfMech.GunCooldown.class, 10);
		});
		advance(h, 1);
		h.require(h.get(() -> pending(find(DwarfMech.class)).equals("SHELL")), "第二枚击退弹瞄准原位");
		h.walkTo(center+1);
		advance(h, 1);
		h.check(h.get(() -> Dungeon.hero.pos > center+1 && Dungeon.hero.pos <= center+4
				&& Dungeon.hero.HP < hp), "从落点横向震开，未沿机甲方向斜飞");
	}
}
