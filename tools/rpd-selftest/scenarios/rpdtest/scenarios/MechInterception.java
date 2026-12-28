package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Random;
import java.util.Arrays;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class MechInterception implements Scenario {
	public String describe() { return "机甲出招优先级、挡枪顺序、逐发死亡、弹道封锁与追射中止"; }

	private static DwarfMech mech() { return find(DwarfMech.class); }

	private static MirrorImage mirror(int cell) {
		MirrorImage image = new MirrorImage();
		image.duplicate(Dungeon.hero);
		image.pos = cell;
		Reflect.set(image, "defenseSkill", 0);
		GameScene.add(image, 20);
		return image;
	}

	private static void ready() {
		Buff.detach(mech(), DwarfMech.GunCooldown.class);
		Buff.detach(mech(), DwarfMech.ShellCooldown.class);
		Buff.detach(mech(), DwarfMech.HookCooldown.class);
		mech().aggro(Dungeon.hero);
	}

	private static void aimPair(H h, int center, int other) {
		// 重抽只更新预警，不反复写入第一轮开火日志。
		DwarfMech boss = mech();
		int bursts = Reflect.get(boss, "bursts");
		Reflect.set(boss, "bursts", 2);
		Random.pushGenerator(1017L);
		try {
			for (int i = 0; i < 100; i++) {
				Reflect.call(boss, "aimGun", new Class[]{int.class}, center);
				int[] points = Reflect.get(boss, "points");
				if (points.length == 2 && points[0] == center && points[1] == other) return;
			}
			h.require(false, "未抽到指定的两个弹着点");
		} finally {
			Random.popGenerator();
			Reflect.set(boss, "bursts", bursts);
		}
	}

	@Override
	public void run(H h) {
		MechBattle.enter(h);
		int w = h.get(() -> Dungeon.level.width());
		int start = h.get(() -> mech().pos);
		int hero = start + 4*w;
		move(h, hero);
		h.world("四招同时就绪", () -> {
			ready();
			Reflect.set(Dungeon.hero, "defenseSkill", 0);
		});
		advance(h, 1);
		h.world("先投弹，再放一血镜像挡在射线上", () -> {
			h.check(pending(mech()).equals("null") && find(PrimedBomb.class).isActive(), "炸弹最优先");
			find(PrimedBomb.class).banish();
			mirror(start + w);
		});
		advance(h, 1);
		h.require(h.get(() -> pending(mech()).equals("SHELL")), "有单位挡路也能起手，击退弹优先于机枪和勾爪");
		h.world("隔着镜像开炮", () -> MechWeapons.shellAt(hero));
		int hp = h.get(() -> Dungeon.hero.HP);
		advance(h, 1);
		h.check(h.get(() -> Dungeon.hero.HP < hp && Actor.findChar(start+w) instanceof MirrorImage), "单位不能挡炮");
		move(h, hero);
		h.require(h.get(() -> pending(mech()).equals("GUN")), "炮弹落地同刻已经能瞄准机枪，勾爪排最后");
		h.world("固定中心和右下两个落点，以反序存储", () -> {
			aimPair(h, hero, hero + w + 1);
			int[] points = Reflect.get(mech(), "points");
			points[0] = hero + w + 1;
			points[1] = hero;
			mirror(hero + w);
		});
		h.frames(6);
		h.world("逐格核对十字并集", () -> {
			int[] area = ((int[]) Reflect.get(mech(), "area")).clone();
			Arrays.sort(area);
			int[] floor = {hero-w, hero-1, hero, hero+1, hero+w, hero+w+1, hero+w+2};
			h.check(Dungeon.level.solid[hero+2*w+1] && Arrays.equals(area, floor) && marks() == floor.length + 1,
					"镜像不改变预警形状，底部实心墙格显示但不参与伤害");
		});
		h.screenshot("intercept");
		int before = h.get(() -> Dungeon.hero.HP);
		advance(h, 1);
		h.world("先打正中，再打右下", () -> {
			h.check(Actor.findChar(start + w) == null && Actor.findChar(hero+w) == null && Dungeon.hero.HP == before,
					"第一发被一血镜像挡住且没有溅射，第二发穿过原格命中右下十字");
			h.check(mech().buffs(DwarfMech.Calibration.class).size() == 2, "两枚镜像各给一层校准");
			PrimedBomb bomb = new PrimedBomb();
			// 两发校准暴击足以击破35血炸弹。此处隔离爆炸，只验证活着的炸弹能否连续挡枪。
			bomb.HP = bomb.HT = 60;
			bomb.pos = start+w;
			GameScene.add(bomb, 1);
		});
		advance(h, 1);
		h.world("预热炸弹挡住整轮", () -> {
			PrimedBomb bomb = find(PrimedBomb.class);
			h.check(bomb.HP < bomb.HT && bomb.buff(DwarfMech.Shredded.class) == null && Dungeon.hero.HP == before
					&& mech().buffs(DwarfMech.Calibration.class).size() == 2, "击中预热炸弹不加校准、不减闪、无溅射");
			bomb.banish();
			Level.set(start+w, Terrain.STATUE);
			GameScene.updateMap(start+w);
			h.check((int) Reflect.call(mech(), "impact", new Class[]{int.class}, hero) == start+w, "曳光弹落在雕像本格");
		});
		advance(h, 1);
		h.world("地形隔断", () -> {
			h.check(Dungeon.hero.HP == before && pending(mech()).equals("null"), "最后一轮照射但被雕像拦截");
			ready();
			h.check((boolean) Reflect.call(mech(), "prepare", new Class[]{Char.class}, Dungeon.hero)
					&& pending(mech()).equals("SHELL") && mech().buff(DwarfMech.HookCooldown.class) == null,
					"雕像不阻挡抛射，炮弹优先且不消耗勾爪冷却");
			Reflect.call(mech(), "interruptSkill", new Class[0]);
			h.check(!(boolean) Reflect.call(mech(), "prepare", new Class[]{Char.class}, Dungeon.hero)
					&& pending(mech()).equals("null") && mech().buff(DwarfMech.HookCooldown.class) == null,
					"机枪和勾爪仍受雕像阻挡");
			Buff.detach(mech(), DwarfMech.ShellCooldown.class);
			Level.set(start+w, Terrain.EMPTY_SP);
			GameScene.updateMap(start+w);
		});
		advance(h, 1);
		h.require(h.get(() -> pending(mech()).equals("SHELL")), "移除障碍后炮弹重新可用");
		h.world("装填后封锁弹道", () -> {
			Reflect.call(mech(), "interruptSkill", new Class[0]);
			Reflect.set(mech(), "phase", 1);
		});
		advance(h, 1);
		h.require(h.get(() -> pending(mech()).equals("GUN")), "第一阶段后再次扫射");
		h.world("瞄准后放入障碍", () -> {
			Level.set(start+w, Terrain.STATUE);
			GameScene.updateMap(start+w);
		});
		advance(h, 1);
		h.check(h.get(() -> pending(mech()).equals("null") && marks() == 0
				&& mech().buff(DwarfMech.GunCooldown.class).cooldown() == 8f), "阻挡后不追射，按九回合冷却");
		heroOnPath(h, start, w);
	}

	private static void heroOnPath(H h, int start, int w) {
		int near = start + 2*w, far = start + 4*w;
		h.world("移走雕像，重新装填机枪", () -> {
			Level.set(start+w, Terrain.EMPTY_SP);
			GameScene.updateMap(start+w);
			Dungeon.hero.HP = Dungeon.hero.HT;
			mech().aggro(Dungeon.hero);
			Buff.detach(mech(), DwarfMech.GunCooldown.class);
		});
		move(h, far);
		advance(h, 1);
		h.require(h.get(() -> mech().pos == start && pending(mech()).equals("GUN")
				&& (int) Reflect.get(mech(), "aim") == far), "机枪瞄准远处的英雄");
		h.world("两发沿同一条直线射击", () -> aimPair(h, far, far+w));
		move(h, near);
		int hp = h.get(() -> Dungeon.hero.HP);
		h.world("走出两个十字，仍在弹道上", () -> {
			int[] area = Reflect.get(mech(), "area");
			h.require(Arrays.stream(area).noneMatch(cell -> cell == near), "英雄已离开预警区");
			h.check((int) Reflect.call(mech(), "impact", new Class[]{int.class}, far) == far, "曳光弹穿过英雄");
			mirror(far-w);
			mirror(far+w+1);
			h.check((int) Reflect.call(mech(), "impact", new Class[]{int.class}, far) == far-w, "由英雄身后的镜像挡枪");
		});
		advance(h, 1);
		h.world("第一发被挡，第二发正常溅射", () -> {
			h.check(Dungeon.hero.HP == hp && Dungeon.hero.buff(DwarfMech.Shredded.class) == null, "预警外的英雄不受伤也不减闪");
			h.check(Actor.findChar(far-w) == null && Actor.findChar(far+w+1) == null, "两发分别命中拦截和侧面的镜像");
			h.require(pending(mech()).equals("GUN") && (int) Reflect.get(mech(), "aim") == near, "继续追射英雄的新位置");
			aimPair(h, near, near+w);
			mirror(near+w+1);
		});
		advance(h, 1);
		h.world("英雄仍在两道十字内", () -> {
			DwarfMech.Shredded loss = Dungeon.hero.buff(DwarfMech.Shredded.class);
			h.check(Dungeon.hero.HP < hp && loss != null && "-4".equals(loss.iconTextDisplay()), "第二阶段正中和十字各减两点闪避");
			h.check(Actor.findChar(near+w+1) == null, "站在弹道上的英雄不会挡住身后的溅射");
		});
	}
}
