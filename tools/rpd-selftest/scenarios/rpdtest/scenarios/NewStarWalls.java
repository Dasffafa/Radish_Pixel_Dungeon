package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfNewStar;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ConeAOE;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.concurrent.atomic.AtomicInteger;

public class NewStarWalls implements Scenario {
	public String describe() { return "新星的墙壁、门、盟友中心和封闭空间回合"; }

	@Override
	public void run(H h) {
		Arena.start(h);
		WandOfNewStar wand = h.give(new WandOfNewStar());
		h.world("空场与调整前逐格比对", () -> {
			WandOfNewStar sample = new WandOfNewStar();
			for (int level : new int[]{0, 2, 3, 5, 6, 12}) {
				sample.level(level);
				ConeAOE actual = Reflect.call(sample, "starArea", new Class<?>[]{Char.class}, Dungeon.hero);
				ConeAOE previous = new ConeAOE(actual.coreRay, 2 + level / 3, 360, Ballistica.STOP_TARGET);
				h.check(!actual.cells.isEmpty() && actual.cells.equals(previous.cells), "+" + level + " 无墙时覆盖格相同 " + actual.cells.size());
				h.check(sample.min(level) == level + 2 && sample.max(level) == 4 * level + 5, "+" + level + " 基础伤害区间不变");
			}
		});
		Rat behind = Arena.dummy(h, Arena.c(12, 10));
		Rat near = Arena.dummy(h, Arena.c(9, 10));
		Rat far = Arena.dummy(h, Arena.c(8, 10));
		Rat ally = Arena.dummy(h, Arena.c(12, 11));
		h.world("敌我分组", () -> ally.alignment = Char.Alignment.ALLY);
		h.fillTerrain(11, 7, 11, 13, Terrain.WALL);
		h.world("施法者作圆心，隔墙敌我均不受影响", () -> {
			Item.curUser = Dungeon.hero;
			wand.onZap(new Ballistica(Dungeon.hero.pos, near.pos, Ballistica.PROJECTILE));
			h.check(behind.HP == behind.HT && ally.buff(Barrier.class) == null, "墙后敌人不扣血，盟友不加盾");
			h.check(near.HP < near.HT && far.HP < far.HT, "同侧敌人不能替后方敌人挡住新星");
			h.check(Dungeon.hero.buff(Barrier.class) == null, "保留原有圆心规则");
		});
		h.setTerrain(Arena.c(11, 10), Terrain.DOOR);
		h.world("关闭的门", () -> {
			behind.HP = behind.HT;
			wand.onZap(new Ballistica(Dungeon.hero.pos, near.pos, Ballistica.PROJECTILE));
			h.check(behind.HP == behind.HT, "关闭的门挡住新星");
		});
		h.setTerrain(Arena.c(11, 10), Terrain.OPEN_DOOR);
		h.world("打开的门", () -> {
			behind.HP = behind.HT;
			wand.onZap(new Ballistica(Dungeon.hero.pos, near.pos, Ballistica.PROJECTILE));
			h.check(behind.HP < behind.HT, "开门后可以命中");
		});
		h.world("以盟友为圆心", () -> {
			near.alignment = Char.Alignment.ALLY;
			far.HP = far.HT;
			wand.onZap(new Ballistica(Dungeon.hero.pos, near.pos, Ballistica.PROJECTILE));
			h.check(far.HP < far.HT && Dungeon.hero.shielding() > 0, "盟友中心能命中同侧敌人并保护英雄");
			h.check(near.buff(Barrier.class) == null, "施法中心仍不吃自身护盾");
		});
		h.world("动画测试前移走相邻角色", () -> {
			near.pos = Arena.c(4, 4);
			near.sprite.place(near.pos);
		});
		for (int x = 9; x <= 11; x++) for (int y = 9; y <= 11; y++) {
			if (x != 10 || y != 10) h.setTerrain(Arena.c(x, y), Terrain.WALL);
		}
		AtomicInteger called = new AtomicInteger();
		h.world("完全被墙围住", () -> wand.fx(new Ballistica(Dungeon.hero.pos, far.pos,
				Ballistica.PROJECTILE), called::incrementAndGet));
		h.frames(35);
		h.check(called.get() == 1, "无可用方向时施法完成一次 " + called.get());
		h.setTerrain(Arena.c(9, 10), Terrain.EMPTY);
		int hp = far.HP;
		int charges = wand.curCharges;
		h.zap(wand, far.pos);
		h.waitReady();
		h.check(wand.curCharges == charges - 1 && far.HP < hp, "狭道实放后单次扣费并交还回合");
	}
}
