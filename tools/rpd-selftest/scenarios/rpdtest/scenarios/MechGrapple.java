package rpdtest.scenarios;

import com.badlogic.gdx.audio.Sound;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb;
import com.shatteredpixel.shatteredpixeldungeon.effects.Chains;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Signal;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class MechGrapple implements Scenario {
	public String describe() { return "勾爪起手路径、读档、追踪、动画时序、闪避与抓墙"; }

	private static DwarfMech mech() { return find(DwarfMech.class); }

	private static List<Gizmo> aboveFog() {
		return Reflect.get(Reflect.get(Game.scene(), "overFogEffects"), "members");
	}

	private static int statueImages() {
		int images = 0;
		for (Gizmo effect : aboveFog()) {
			if (!(effect instanceof Image) || !effect.alive || !effect.visible) continue;
			Image part = (Image) effect;
			if (part.texture.width == 16 && part.texture.height == 16) {
				if ((part.texture.bitmap.getPixel(0, 15) & 255) != 0
						|| (part.texture.bitmap.getPixel(7, 5) & 255) == 0) return -1;
			}
			images++;
		}
		return images;
	}

	private static boolean chain() {
		List<Gizmo> effects = aboveFog();
		for (Gizmo e : effects) if (e instanceof Chains && e.alive) return true;
		return false;
	}

	private static void ready(H h, int pos, int evasion) {
		move(h, pos);
		h.world("准备勾爪", () -> {
			Buff.detach(Dungeon.hero, Invisibility.class);
			Buff.detach(Dungeon.hero, DwarfMech.Shredded.class);
			for (Buff b : mech().buffs(DwarfMech.Calibration.class)) b.detach();
			Reflect.set(Dungeon.hero, "defenseSkill", evasion);
			mech().aggro(Dungeon.hero);
			Buff.detach(mech(), DwarfMech.HookCooldown.class);
			Buff.prolong(mech(), DwarfMech.BombCooldown.class, 20f);
			Buff.prolong(mech(), DwarfMech.GunCooldown.class, 20f);
			Buff.prolong(mech(), DwarfMech.ShellCooldown.class, 20f);
		});
	}

	private static void aim(H h, int pos, int evasion) {
		ready(h, pos, evasion);
		telegraph(h, pos);
	}

	private static void telegraph(H h, int pos) {
		advance(h, 1);
		h.require(h.get(() -> pending(mech()).equals("HOOK") && (int) Reflect.get(mech(), "aim") == pos
				&& Dungeon.hero.pos == pos && !chain()), "先准备一回合，尚未拉动");
	}

	@Override
	public void run(H h) {
		MechBattle.enter(h);
		h.timeScale(1f);
		int start = h.get(() -> mech().pos);
		int w = h.get(() -> Dungeon.level.width());
		int old = start + 4*w;
		ready(h, old, 0);
		h.world("预热炸弹挡住勾爪", () -> {
			PrimedBomb bomb = new PrimedBomb();
			bomb.pos = start + 2*w;
			GameScene.add(bomb, 1);
			h.check(!(boolean) Reflect.call(mech(), "prepare", new Class[]{Char.class}, Dungeon.hero)
					&& pending(mech()).equals("null") && mech().buff(DwarfMech.HookCooldown.class) == null,
					"隔着炸弹不会准备勾爪，也不进入冷却");
			bomb.banish();
		});
		telegraph(h, old);
		h.saveAndReload();
		h.frames(45);
		h.check(h.get(() -> pending(mech()).equals("HOOK") && (int) Reflect.get(mech(), "aim") == old
				&& mech().buff(DwarfMech.HookCooldown.class).cooldown() == 9f), "重载保留瞄准和冷却");
		move(h, old+1);
		int hp = h.get(() -> Dungeon.hero.HP);
		h.input("横移一格后结算", () -> Dungeon.hero.spendAndNext(1));
		h.check(h.waitUntil(MechGrapple::chain, 80) && h.get(() -> Dungeon.hero.pos == old+1
				&& Dungeon.hero.buff(DwarfMech.Shredded.class) == null), "铁链尚在伸出时不会先命中、减闪或位移");
		h.check(h.get(() -> {
			for (Gizmo effect : aboveFog()) if (effect instanceof Chains && effect.alive) {
				com.watabou.utils.PointF from = Reflect.get(effect, "from");
				return Math.abs(from.y - mech().sprite.center().y) < 4
						&& Math.abs(from.x - mech().sprite.center().x) > 3;
			}
			return false;
		}), "勾爪从手部伸出");
		h.frames(17);
		h.screenshot("chain");
		h.waitReady();
		h.check(h.get(() -> !chain() && Dungeon.hero.pos == start+w && Dungeon.hero.HP == hp
				&& mech().buffs(DwarfMech.Calibration.class).size() == 1
				&& Dungeon.hero.buff(DwarfMech.Shredded.class).iconTextDisplay().equals("-1")),
				"跟踪可见玩家，拉至身前，单次校准减闪且不造成直接伤害");
		h.screenshot("pulled");

		aim(h, old, 0);
		h.world("预警后原地隐身", () -> Buff.prolong(Dungeon.hero, Invisibility.class, 5f));
		advance(h, 1);
		h.check(h.get(() -> Dungeon.hero.pos == start+w && Dungeon.hero.invisible > 0),
				"勾爪命中原位置的隐身英雄，只拉近不破隐");

		h.world("闪光弹致盲", () -> Buff.prolong(Dungeon.hero, Blindness.class, 4f));
		List<String> warnings = new ArrayList<>();
		Signal.Listener<String> listener = line -> {
			if (line.equals(GLog.WARNING + Messages.get(DwarfMech.class, "warn_hook"))) warnings.add(line);
			return false;
		};
		h.get(() -> { GLog.update.add(listener); return null; });
		try {
			aim(h, old, Char.INFINITE_EVASION);
			h.check(h.get(() -> !Dungeon.level.heroFOV[start] && warnings.size() == 1 && marks() == 0),
					"英雄致盲时仍收到一次勾爪预警，不显示错误地面标记");
		} finally {
			h.get(() -> { GLog.update.remove(listener); return null; });
		}
		advance(h, 1);
		h.check(h.get(() -> Dungeon.hero.pos == old && mech().pos == start && mech().buff(DwarfMech.Calibration.class) == null
				&& Dungeon.hero.buff(DwarfMech.Shredded.class) == null), "绝对闪避后双方位置和状态均不变");
		h.screenshot("evaded");
		h.world("清除致盲", () -> Buff.detach(Dungeon.hero, Blindness.class));

		aim(h, old, 0);
		h.world("英雄隐身，原瞄准点后方放炸弹", () -> {
			Buff.prolong(Dungeon.hero, Invisibility.class, 3f);
			PrimedBomb bomb = new PrimedBomb();
			bomb.pos = old+w;
			GameScene.add(bomb, 1);
		});
		move(h, old+3);
		advance(h, 1);
		h.check(h.get(() -> Dungeon.hero.pos == old+3 && find(PrimedBomb.class).pos == start+w
				&& mech().buff(DwarfMech.Calibration.class) == null && find(PrimedBomb.class).buff(DwarfMech.Shredded.class) == null),
				"失去视野后越过上次所在格，勾回炸弹但不获校准和减闪");
		h.world("移除挡路的炸弹", () -> find(PrimedBomb.class).banish());

		aim(h, old, 0);
		h.world("隐身避开原射线", () -> Buff.prolong(Dungeon.hero, Invisibility.class, 3f));
		move(h, old+3);
		advance(h, 1);
		h.check(h.get(() -> Dungeon.hero.invisible > 0 && Dungeon.hero.pos == old+3 && mech().pos == old+w
				&& Dungeon.level.solid[old+2*w] && pending(mech()).equals("null")), "勾中大门后把机甲拉到墙前，不能穿墙");
		h.screenshot("door");

		MechBattle.reenter(h);
		aim(h, old, 0);
		int target = old - w;
		h.world("预警后让雕像拦住射线", () -> {
			CityBossLevel.Mech room = (CityBossLevel.Mech) Dungeon.level;
			int[] positions = Reflect.get(room.statues, "positions");
			Level.set(positions[0], Terrain.EMPTY_DECO, room);
			positions[0] = target;
			Level.set(target, Terrain.STATUE, room);
			GameScene.updateMap();
		});
		advance(h, 1);
		h.frames(18);
		h.check(h.get(() -> mech().pos == start && Dungeon.hero.pos == old
				&& ((CityBossLevel.Mech) Dungeon.level).statues.contains(start + w)
				&& Dungeon.level.map[target] == Terrain.EMPTY_DECO && pending(mech()).equals("null")),
				"勾爪拉回沿途的雕像，机甲和玩家留在原地");
		h.screenshot("hook-statue");
		h.saveAndReload();
		h.check(h.get(() -> ((CityBossLevel.Mech) Dungeon.level).statues.contains(start + w)
				&& Dungeon.level.solid[start + w] && Dungeon.level.passable[target]), "勾回的雕像跨档保持位置和通行性");

		blindPull(h, start, w, old);
	}

	private static void blindPull(H h, int start, int w, int old) {
		MechBattle.reenter(h);
		int hidden = start + 2*w;
		aim(h, old, 0);
		h.world("勾爪出手前致盲，雕像挡在英雄两格外", () -> {
			CityBossLevel.Mech room = (CityBossLevel.Mech) Dungeon.level;
			int[] positions = Reflect.get(room.statues, "positions");
			Level.set(positions[0], Terrain.EMPTY_DECO, room);
			positions[0] = hidden;
			Level.set(hidden, Terrain.STATUE, room);
			GameScene.updateMap();
			Buff.prolong(Dungeon.hero, Blindness.class, 6f);
			Dungeon.observe();
		});
		h.frames(30);
		h.require(h.get(() -> !Dungeon.level.heroFOV[start] && !Dungeon.level.heroFOV[hidden]
				&& !Dungeon.level.heroFOV[start + w] && !mech().sprite.visible && !chain()),
				"预警期本体、雕像起点与终点全在视野外");
		HashMap<Object, Sound> original = h.get(() -> Reflect.get(Sample.INSTANCE, "ids"));
		boolean enabled = h.get(() -> Reflect.get(Sample.INSTANCE, "enabled"));
		AtomicInteger plays = new AtomicInteger();
		h.world("只记录锁链音效", () -> {
			HashMap<Object, Sound> sounds = new HashMap<>(original);
			sounds.put(Assets.Sounds.CHAINS, (Sound) Proxy.newProxyInstance(Sound.class.getClassLoader(),
					new Class<?>[]{Sound.class}, (obj, method, args) -> {
						if (method.getName().equals("play")) plays.incrementAndGet();
						return method.getReturnType() == long.class ? 1L : null;
					}));
			Reflect.set(Sample.INSTANCE, "ids", sounds);
			Reflect.set(Sample.INSTANCE, "enabled", true);
		});
		try {
			h.timeScale(.25f);
			h.input("雾外伸出勾爪", () -> Dungeon.hero.spendAndNext(1));
			h.check(h.waitUntil(MechGrapple::chain, 110) && h.get(() -> !mech().sprite.visible
					&& !Dungeon.hero.ready && Dungeon.level.map[hidden] == Terrain.STATUE), "只显示链条，命中前不拉动");
			h.frames(21);
			h.screenshot("blind-chain");
			h.check(h.waitUntil(() -> !chain() && statueImages() == 2, 150)
					&& h.get(() -> !mech().sprite.visible && !Dungeon.level.heroFOV[hidden] && !Dungeon.level.heroFOV[start+w]),
					"雾上的雕像完整且没有地砖，本体和两端仍在雾里");
			h.frames(7);
			h.screenshot("blind-statue");
			h.waitReady();
			h.check(h.get(() -> !chain() && statueImages() == 0 && !mech().sprite.visible && !Dungeon.level.heroFOV[start+w]
					&& ((CityBossLevel.Mech) Dungeon.level).statues.contains(start + w)
					&& Dungeon.level.map[hidden] == Terrain.EMPTY_DECO && pending(mech()).equals("null")
					&& Dungeon.hero.pos == old && mech().pos == start), "命中只移动一次，动画结束即撤下，视野保持不变");
			h.check(plays.get() == 1, "雾外勾爪音效恰好一次");
		} finally {
			h.timeScale(1f);
			h.get(() -> {
				Reflect.set(Sample.INSTANCE, "ids", original);
				Reflect.set(Sample.INSTANCE, "enabled", enabled);
				return null;
			});
		}
		h.screenshot("blind-after");
	}
}
