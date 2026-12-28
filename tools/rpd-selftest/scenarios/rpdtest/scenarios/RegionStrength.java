package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Ghoul;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Guard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Torturer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Swarm;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoMob;

import java.util.ArrayList;
import java.util.Collections;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class RegionStrength implements Scenario {
	public String describe() {
		return "监狱起自然生成的普通敌人获得一次强化，首领、支线、旧档与召唤物不叠加";
	}

	private Mob spawnAt(int depth, Class<? extends Mob> type) {
		Dungeon.depth = depth;
		PrisonLevel level = new PrisonLevel();
		Reflect.set(level, "mobsToSpawn", new ArrayList<>(Collections.singletonList(type)));
		Mob mob = level.createMob();
		mob.state = mob.PASSIVE;
		return mob;
	}

	public void run(H h) {
		Arena.start(h);
		Mob[] group = new Mob[5];
		h.world("按出怪表取数，不按当前英雄的位置动态改变已经生成的怪物", () -> {
			int depth = Dungeon.depth;
			String branch = Dungeon.branchId;
			try {
				Dungeon.branchId = Branches.MAIN;
				h.check(spawnAt(5, Guard.class).spawnPower() == 1, "下水道末层不加成");
				h.check(spawnAt(12, Guard.class).spawnPower() == 1, "首领层不加成");
				h.check(spawnAt(7, Goo.class).spawnPower() == 1, "首领本身不加成");
				group[0] = spawnAt(7, Guard.class);
				group[1] = spawnAt(11, Torturer.class);
				group[2] = spawnAt(22, Ghoul.class);
				group[3] = spawnAt(7, Swarm.class);
				group[4] = spawnAt(7, Skeleton.class);
				h.check(spawnAt(29, Guard.class).spawnPower() == 1.125f, "末区普通敌人");
				Dungeon.branchId = Branches.VAULT;
				h.check(spawnAt(7, Guard.class).spawnPower() == 1, "宝库不加成");
				Dungeon.branchId = Branches.MAIN;
				Dungeon.layout = FloorLayout.CLASSIC;
				h.check(spawnAt(7, Guard.class).spawnPower() == 1, "旧五层布局不加成");
			} finally {
				Dungeon.depth = depth;
				Dungeon.branchId = branch;
				Dungeon.layout = FloorLayout.EXPANDED;
			}
		});
		for (int i = 0; i < group.length; i++) h.spawn(group[i], Arena.c(12, 8 + i));
		Guard old = h.spawn(new Guard(), Arena.c(14, 8));
		h.world("生命、伤害与分裂", () -> {
			h.check(group[0].HT == 45 && group[0].HP == 45, "守卫生命 40 到 45");
			h.check(group[4].HT == 28, "不为凑整把骷髅强化到 30");
			h.check(old.HT == 40 && old.spawnPower() == 1, "直接生成的同类保持原值");
			h.check(AttackBundle.rollBaseDamage(group[1]).damage == 5.625f, "固定伤害只乘一次，暴击前保留小数");
			Swarm clone = Reflect.call(group[3], "split", new Class<?>[0]);
			h.check(clone.spawnPower() == 1.125f, "蝇群分裂保留来源");
			Reflect.call(group[2], "act", new Class<?>[0]);
			boolean paired = false;
			for (Mob mob : Dungeon.level.mobs) if (mob instanceof Ghoul && mob != group[2]) {
				paired = mob.HT == 50 && mob.spawnPower() == 1.125f;
			}
			h.check(paired, "食尸鬼配对的一只继承相同强度");
			group[0].HP -= 10;
			GameScene.show(new WndInfoMob(group[0]));
		});
		h.frames(6);
		h.screenshot("guard");
		h.closeWindows();
		h.saveAndReload();
		h.world("读档保留两种同类", () -> {
			Mob saved = (Mob) Actor.findChar(Arena.c(12, 8));
			Mob plain = (Mob) Actor.findChar(Arena.c(14, 8));
			h.check(saved.HP == 35 && saved.HT == 45 && saved.spawnPower() == 1.125f, "血量不重算，攻击不丢失");
			h.check(plain.HT == 40 && plain.spawnPower() == 1, "没有标记的怪不补强化");
		});
	}
}
