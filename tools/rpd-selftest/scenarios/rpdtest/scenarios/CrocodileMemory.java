package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.CrocodileDive.*;
import static rpdtest.scenarios.RegionBossSupport.*;

public class CrocodileMemory implements Scenario {
	public String describe() { return "鳄鱼主动视野、免费位移、失去目标和水岸占满"; }

	private int memory() {
		Object dive = Reflect.get(Dungeon.level, "ambush");
		return dive == null ? -1 : Reflect.get(dive, "lastSeen");
	}

	public void run(H h) {
		int step = pool(h);
		SewerCrocodile first = h.get(() -> find(SewerCrocodile.class));
		int start = first.pos;
		h.world("入水前看得见，入水时目标已隐身", () -> {
			first.fieldOfView = new boolean[Dungeon.level.length()];
			first.fieldOfView[Dungeon.hero.pos] = true;
			Dungeon.hero.invisible++;
			first.move(start + step, false);
			h.check(!hidden(), "主动入水必须看得见目标");
			if (!hidden()) {
				hit(first, 1);
				h.check(hidden(), "被动潜水仍可由视野外的远攻触发");
			}
			Dungeon.hero.invisible--;
		});
		int direction = resetPool(h);
		SewerCrocodile blind = h.get(() -> find(SewerCrocodile.class));
		int land = blind.pos;
		h.world("入水前旧视野可见，水中有墙遮挡", () -> {
			Level.set(land + 2*direction, Terrain.WALL);
			Level.set(land + 2*direction + Dungeon.level.width(), Terrain.WATER);
			blind.fieldOfView = new boolean[Dungeon.level.length()];
			blind.fieldOfView[Dungeon.hero.pos] = true;
			blind.move(land + direction, false);
			h.check(!hidden(), "主动潜水按入水后实际视野判断");
		});

		int dir = resetPool(h);
		int water = h.heroPos(), bank = water + dir;
		SewerCrocodile boss = h.get(() -> find(SewerCrocodile.class));
		h.world("进入同一片水域", () -> {
			boss.move(boss.pos + dir, false);
			boss.time = Actor.now() + 0.25f;
			h.require(hidden() && memory() == water, "下潜记住目标的初始水格");
			Buff.affect(Dungeon.hero, Swiftthistle.TimeBubble.class).reset();
		});
		float now = h.get(Actor::now);
		h.tap(bank);
		h.world("免费上岸", () -> {
			h.require(Actor.now() == now && Dungeon.hero.pos == bank, "实际移动且没有耗时");
			h.check(memory() == water, "零耗时落点不覆盖水中记忆");
			Buff.detach(Dungeon.hero, Swiftthistle.TimeBubble.class);
		});
		h.frames(6);
		h.waitReady();
		h.saveAndReload();
		h.check(h.get(() -> hidden() && memory() == water), "读档不补记免费位移");
		advance(h, 1);
		h.world("水中失去目标", () -> {
			SewerCrocodile after = find(SewerCrocodile.class);
			h.check(after != null && after.pos == water && !Dungeon.level.water[bank], "只出水，不挖岸边");
			h.check(after != null && after.state == after.WANDERING && after.getEnemy() == null, "清除追击状态");
			h.check(after != null && Reflect.get(after.sprite, "emo") != null, "显示丢失目标的问号");
			h.check(Dungeon.hero.HP == 1000 && !Dungeon.hero.rooted, "没有额外咬合");
		});
		h.screenshot("lost");
		paidStep(h, resetPool(h));
		remoteWater(h, resetPool(h));
		crowded(h, resetPool(h));
	}

	private void paidStep(H h, int step) {
		int bank = h.heroPos() + step;
		h.world("正常走路，鳄鱼暂未行动", () -> {
			SewerCrocodile boss = find(SewerCrocodile.class);
			boss.move(boss.pos + step, false);
			boss.time = Actor.now() + 1.25f;
		});
		h.tap(bank);
		h.check(h.get(() -> Dungeon.hero.pos == bank && hidden() && memory() == bank), "实际步行上岸后记住岸格");
		h.saveAndReload();
		h.check(h.get(() -> hidden() && memory() == bank), "读档保留正常走路的落点");
		advance(h, 1);
		h.check(h.get(() -> !hidden() && Dungeon.level.water[bank]), "读档后在上岸的位置挖坑");
	}

	private void remoteWater(H h, int step) {
		SewerCrocodile boss = h.get(() -> find(SewerCrocodile.class));
		int start = boss.pos, bank = start + 3*step;
		move(h, bank);
		h.world("岸边可落脚，坑旁唯一水格被占", () -> {
			for (int cell = 0; cell < Dungeon.level.length(); cell++) {
				if (Dungeon.level.water[cell]) Level.set(cell, Terrain.EMPTY);
			}
			for (int x = 0; x <= 2; x++) Level.set(start + x*step, Terrain.WATER);
			boss.time = Actor.now() + 0.25f;
			hit(boss, 1);
			h.require(hidden(), "下潜后仍有较远的空水格");
		});
		Arena.dummy(h, bank - step);
		advance(h, 2);
		h.check(h.get(() -> !hidden() && boss.pos == start + step && !Dungeon.level.water[bank]
				&& Dungeon.hero.HP == 1000), "先去较远的空水格出水，不从岸上挖坑");
	}

	private void crowded(H h, int step) {
		SewerCrocodile boss = h.get(() -> find(SewerCrocodile.class));
		int start = boss.pos, far = start + step, bank = start + 2*step;
		int w = h.get(() -> Dungeon.level.width());
		move(h, bank);
		h.world("水坑有英雄，另两格被占，其余岸边是墙", () -> {
			for (int x = -1; x <= 2; x++) for (int y = -1; y <= 1; y++) {
				int cell = start + x*step + y*w;
				Level.set(cell, cell == start || cell == far ? Terrain.WATER : cell == bank ? Terrain.EMPTY : Terrain.WALL);
			}
			GameScene.updateMap();
			boss.time = Actor.now() + 0.25f;
			hit(boss, 1);
			h.require(hidden(), "潜入水坑");
		});
		Arena.dummy(h, start);
		Arena.dummy(h, far);
		advance(h, 2);
		h.check(h.get(() -> hidden() && !Dungeon.level.water[bank]), "没有出水点时继续潜伏，不能越墙");
		if (!h.get(CrocodileDive::hidden)) return;
		h.saveAndReload();
		advance(h, 1);
		h.check(h.get(CrocodileDive::hidden), "满岸读档后仍等候");
		h.world("只腾出边缘一格", () -> {
			Level.set(start + w, Terrain.EMPTY);
			GameScene.updateMap(start + w);
		});
		advance(h, 1);
		h.check(h.get(() -> !hidden() && Actor.findChar(start + w) instanceof SewerCrocodile
				&& !Dungeon.level.water[bank] && Dungeon.hero.HP == 1000), "从空岸出水，不能隔空挖坑");
	}
}
