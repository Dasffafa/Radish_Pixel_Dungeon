package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.SkeletonKey;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;

import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.List;

import static rpdtest.scenarios.RegionBossSupport.*;

public class CrocodileDive implements Scenario {
	public String describe() { return "鳄鱼下潜不占格，读档后按鳄鱼自己的次序伏击并缠绕两回合"; }

	static boolean hidden() {
		return Reflect.get(Dungeon.level, "ambush") != null;
	}

	static void bubbles(H h, boolean expected, String stage) {
		h.frames(3);
		h.world(stage, () -> {
			Group layer = Reflect.get(Dungeon.level, "visuals");
			List<Gizmo> items = Reflect.get(layer, "members");
			int count = 0;
			for (Gizmo item : items) {
				if (item != null && item.getClass().getSimpleName().equals("DiveBubbles")) {
					count++;
					h.check(item.visible == expected, stage);
				}
			}
			h.check(count == 1, "仅当前楼层保留一组潜水气泡");
		});
	}

	static int pool(H h) {
		h.newGame(HeroClasses.WARRIOR, "SEWERROLL");
		return resetPool(h);
	}

	// 旧追猎场景单独布置陆上首领，中央水潭首次触发另用实走场景覆盖。
	static int arrangeBoss(H h) {
		int p = h.get(() -> {
			int[] cells = Reflect.get(Dungeon.level, "lair");
			return cells[cells.length / 2 - 1];
		});
		h.world("略过开场", () -> Reflect.set(Dungeon.level, "lair", null));
		h.spawn(new SewerCrocodile(), p);
		return p;
	}

	static int resetPool(H h) {
		h.setHeroHP(1000, 1000);
		h.gotoLevel(6, SewerBossLevel.Crocodile.class);
		int p = arrangeBoss(h);
		int step = h.get(() -> p % Dungeon.level.width() > 7 ? -1 : 1);
		h.world("鳄鱼在岸上，英雄在水中", () -> {
			int w = Dungeon.level.width();
			for (int x = 0; x <= 5; x++) for (int y = -1; y <= 1; y++) {
				Level.set(p + x * step + y * w, y == 0 && x > 0 && x <= 4 ? Terrain.WATER : Terrain.EMPTY);
			}
			GameScene.updateMap();
		});
		move(h, p + step * 4);
		h.world("准备追击", () -> {
			SewerCrocodile boss = find(SewerCrocodile.class);
			boss.notice();
			boss.aggro(Dungeon.hero);
			hit(boss, 12);
			Reflect.set(Dungeon.hero, "defenseSkill", 50000);
		});
		return step;
	}

	static void enter(H h, int step) {
		SewerCrocodile boss = h.get(() -> find(SewerCrocodile.class));
		int origin = boss.pos + step;
		advance(h, 1);
		h.world("进入水域", () -> {
			h.require(hidden(), "从岸上进入同一片水后下潜，实际落点 " + boss.pos + "，预计 " + origin);
			h.check(Actor.findChar(origin) == null && Dungeon.level.findMob(origin) == null && !boss.isActive(), "原位置可以通行");
			h.check(BossHealthBar.isAssigned(boss) && Actor.findById(boss.id()) == boss, "水下保留血条和原来的行动者");
			h.check(!Actor.chars().contains(boss) && !Dungeon.level.mobs.contains(boss), "无法再选为目标");
			h.check(Dungeon.level.locked && items(SkeletonKey.class) == 0, "没有误判为死亡");
			DungeonMusic.update();
			h.check(DungeonMusic.current() == DungeonMusic.Theme.CROCODILE, "潜水期间战斗主题不变");
			h.check(Dungeon.hero.HP == 1000 && Dungeon.hero.buff(Roots.class) == null, "下潜不伤人");
		});
		h.screenshot("dive");
	}

	public void run(H h) {
		int step = pool(h);
		enter(h, step);
		bubbles(h, true, "水下出现气泡");
		int cell = h.get(() -> BossHealthBar.getBoss(0).pos);
		h.world("失明遮住潜水格", () -> Buff.prolong(Dungeon.hero, Blindness.class, 5));
		h.require(h.get(() -> !Dungeon.level.heroFOV[cell]), "鳄鱼下潜点在失明视野外");
		bubbles(h, false, "视野外不显示气泡");
		h.world("恢复视野", () -> Buff.detach(Dungeon.hero, Blindness.class));
		bubbles(h, true, "重见水格后恢复气泡");
		advance(h, 1);
		h.saveAndReload();
		h.world("潜伏中读档", () -> {
			h.check(hidden() && Dungeon.level.locked && Dungeon.level.mobs.stream().noneMatch(SewerCrocodile.class::isInstance),
					"没有多刷一条鳄鱼");
			h.check(DungeonMusic.current() == DungeonMusic.Theme.CROCODILE, "潜伏中读档仍播放战斗曲目");
			h.check(BossHealthBar.isAssigned() && !Actor.chars().contains(BossHealthBar.getBoss(0)), "潜伏读档保留血条但不占格");
			Reflect.set(Dungeon.hero, "defenseSkill", 50000);
		});
		advance(h, 1);
		h.check(h.get(() -> hidden() && Dungeon.hero.HP == 1000), "下潜后的前两个行动只潜伏");
		bubbles(h, true, "重新载入后恢复气泡");
		h.screenshot("last-turn");
		advance(h, 1);
		h.world("伏击", () -> {
			h.require(!hidden(), "下潜后的第三次行动出水");
			SewerCrocodile boss = find(SewerCrocodile.class);
			h.check(boss.HP == 108 && BossHealthBar.isAssigned(boss), "受伤、血条和锁门保留");
			h.check(Dungeon.level.adjacent(boss.pos, Dungeon.hero.pos) && Dungeon.level.water[boss.pos], "相邻水格现身");
			h.check(Dungeon.hero.HP < 1000 && Dungeon.hero.rooted, "无视普通高闪避并缠绕");
			Roots roots = Dungeon.hero.buff(Roots.class);
			h.check(roots != null && roots.cooldown() == 1, "缠绕两回合");
			h.check(boss.attackSkill(Dungeon.hero) == 14, "下一击恢复正常命中");
		});
		bubbles(h, false, "出水后清掉气泡");
		h.screenshot("bite");
		advance(h, 1);
		h.check(h.get(() -> Dungeon.hero.rooted && !hidden()), "不在原地连潜");
		advance(h, 2);
		h.check(h.get(() -> !Dungeon.hero.rooted), "普通攻击不续缠绕");
		h.world("战后", () -> {
			hit(find(SewerCrocodile.class), 200);
			h.check(!Dungeon.level.locked && items(SkeletonKey.class) == 1, "正常结束战斗");
		});
	}
}
