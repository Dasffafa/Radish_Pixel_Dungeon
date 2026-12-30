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
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;
import static rpdtest.scenarios.RegionBossSupport.*;

public class MechTactics implements Scenario {
	public String describe() { return "投弹边界、机枪误伤、炸弹推移与毒气免疫"; }

	public void run(H h) {
		MechBattle.enter(h);
		int center = h.heroPos();
		for (int edge : new int[]{-5, 5}) {
			move(h, h.get(() -> CityBossLevel.throne + edge * Dungeon.level.width()));
			h.world("投向入口门内和出口门内", () -> {
				CityBossLevel.Mech level = (CityBossLevel.Mech) Dungeon.level;
				DwarfMech mech = find(DwarfMech.class);
				int cell = Dungeon.hero.pos;
				for (int i=0; i<12; i++) {
					List<Integer> targets = Reflect.call(mech, "bombTargets", new Class[]{int.class}, cell);
					h.check(targets.size() == 1 && level.insideArena(targets.get(0))
							&& level.distance(cell, targets.get(0)) <= 2, "投弹限制在门内 " + targets);
				}
			});
		}
		move(h, center);
		h.world("启用机枪", () -> {
			DwarfMech mech = find(DwarfMech.class);
			Buff.prolong(mech, DwarfMech.BombCooldown.class, 20);
			Buff.detach(mech, DwarfMech.GunCooldown.class);
		});
		advance(h, 1);
		h.require(h.get(() -> pending(find(DwarfMech.class)).equals("GUN")), "锁定十字");
		h.world("炸弹进入十字", () -> {
			MechWeapons.overlap(h, center);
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
		// 在第二轮扫射能击毁炸弹之前，先核对冲击波的落点。
		advance(h, 0.5f);
		h.check(h.get(() -> find(PrimedBomb.class).pos == center+2), "预热中也能被推开");
		h.world("移除炸弹", () -> find(PrimedBomb.class).banish());
		advance(h, 1.5f);
		h.world("提前转好炮弹", () -> Buff.detach(find(DwarfMech.class), DwarfMech.ShellCooldown.class));
		advance(h, 1);
		h.require(h.get(() -> pending(find(DwarfMech.class)).equals("SHELL")), "预警击退弹");
		int hp = h.get(() -> Dungeon.hero.HP);
		h.world("落点在英雄左边", () -> MechWeapons.shellAt(center-1));
		h.walkTo(center+1);
		h.check(h.get(() -> Dungeon.hero.pos == center+1 && Dungeon.hero.HP == hp
				&& pending(find(DwarfMech.class)).equals("null")), "向反方向一步脱离击退弹");
		move(h, center);
		h.world("复测落点侧面的击退方向", () -> {
			DwarfMech mech = find(DwarfMech.class);
			Buff.detach(mech, DwarfMech.ShellCooldown.class);
			Buff.prolong(mech, DwarfMech.GunCooldown.class, 10);
		});
		advance(h, 1);
		h.require(h.get(() -> pending(find(DwarfMech.class)).equals("SHELL")), "第二枚击退弹");
		h.world("瞄准脚下", () -> MechWeapons.shellAt(center));
		h.require(h.tryTap(center+1), "只走一步，避免击退后自动走回原格");
		h.check(h.get(() -> Dungeon.hero.pos > center+1 && Dungeon.hero.pos <= center+4
				&& Dungeon.hero.HP < hp), "从落点横向震开，未沿机甲方向斜飞");

		move(h, center-6);
		h.world("瞄准地图最左列", () -> {
			DwarfMech mech = find(DwarfMech.class);
			Buff.detach(mech, DwarfMech.ShellCooldown.class);
			Buff.prolong(mech, DwarfMech.HookCooldown.class, 10);
			mech.aggro(Dungeon.hero);
		});
		advance(h, 1);
		h.require(h.get(() -> pending(find(DwarfMech.class)).equals("SHELL")), "边墙旁击退弹蓄力");
		h.world("落点为外墙", () -> MechWeapons.shellAt(center-7));
		h.frames(5);
		int before = h.get(() -> Dungeon.hero.HP);
		h.check(h.get(() -> marks() == 3), "最外列的击退弹仍标记地图内三格");
		h.screenshot("edge");
		advance(h, 1);
		h.check(h.get(() -> Dungeon.hero.pos == center-3 && Dungeon.hero.HP < before), "边墙爆炸向场内击退三格");
	}
}
