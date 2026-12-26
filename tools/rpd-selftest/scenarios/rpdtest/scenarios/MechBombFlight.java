package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Scene;
import com.watabou.utils.PointF;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static rpdtest.scenarios.RegionBossSupport.*;

public class MechBombFlight implements Scenario {
	public String describe() { return "机甲多弹同时抛出、逐枚落地、飞行中保存与引信"; }

	private static DwarfMech mech() { return find(DwarfMech.class); }

	private static List<CharSprite> flying() {
		List<Gizmo> effects = Reflect.get(Reflect.get(Game.scene(), "overFogEffects"), "members");
		List<CharSprite> result = new ArrayList<>();
		for (Gizmo item : effects) {
			if (item instanceof CharSprite && item.alive && ((CharSprite)item).ch instanceof PrimedBomb) {
				result.add((CharSprite)item);
			}
		}
		return result;
	}

	private static boolean lifted(CharSprite shot) {
		PointF start = shot.worldToCamera(mech().pos);
		PointF end = shot.worldToCamera(shot.ch.pos);
		if (start.x == end.x) return false;
		float t = (shot.x - start.x) / (end.x - start.x);
		float height = 2 * Dungeon.level.trueDistance(mech().pos, shot.ch.pos);
		return t > .15f && t < .85f && Math.abs(shot.y - (start.y + (end.y - start.y) * t
				- height * 4 * t * (1 - t))) < .01f;
	}

	private static boolean allLanded(Map<Integer, PrimedBomb.Payload> expected, int turns) {
		if (!flying().isEmpty() || Reflect.get(mech(), "volley") != null) return false;
		if (Dungeon.level.mobs.stream().filter(PrimedBomb.class::isInstance).count() != expected.size()) return false;
		for (int pos : expected.keySet()) {
			if (!(Actor.findChar(pos) instanceof PrimedBomb)) return false;
			PrimedBomb bomb = (PrimedBomb)Actor.findChar(pos);
			if (bomb.payload() != expected.get(pos) || bomb.remaining() != turns
					|| bomb.buffs(PrimedBomb.Fuse.class).size() != 1 || bomb.sprite == null) return false;
		}
		return true;
	}

	@Override
	public void run(H h) {
		MechBattle.enter(h);
		int from = h.get(() -> mech().pos);
		int w = h.get(() -> Dungeon.level.width());
		move(h, from + 4 * w);
		int[] cells = {from + w, from + 4 * w - 2, from + 5 * w + 3};
		Map<Integer, PrimedBomb.Payload> expected = new HashMap<>();
		h.world("固定一近两远三个可见落点", () -> {
			Reflect.set(mech(), "phase", 2);
			mech().HP = 480;
			mech().time = Actor.now() + 1;
			h.require(Reflect.call(mech(), "placeBombs", new Class[]{int.class}, Dungeon.hero.pos), "投弹就绪");
			List<PrimedBomb> bombs = Reflect.get(Reflect.get(mech(), "volley"), "airborne");
			h.require(bombs.size() == 3, "第三阶段选取三个落点");
			for (int i = 0; i < cells.length; i++) {
				int cell = cells[i];
				h.require(Dungeon.level.passable[cell] && Dungeon.level.heroFOV[cell] && Actor.findChar(cell) == null,
						"落点可见，无人占位 " + cell);
				bombs.get(i).pos = cell;
				expected.put(cell, bombs.get(i).payload());
			}
		});
		h.timeScale(.3f);
		h.input("让三枚炸弹飞出", () -> Dungeon.hero.spendAndNext(1));
		h.checkFatal(h.waitUntil(() -> flying().size() == 3 && !Dungeon.hero.ready && flying().stream().allMatch(s ->
				s.ch.sprite == null && Actor.findChar(s.ch.pos) == null && !Dungeon.level.mobs.contains(s.ch)
				&& s.ch.buff(PrimedBomb.Fuse.class) == null), 120), "空中只有精灵，不占格也未点燃引信");
		h.checkFatal(h.waitUntil(() -> flying().size() == 2 && flying().stream().allMatch(MechBombFlight::lifted)
				&& Actor.findChar(cells[0]) instanceof PrimedBomb && !Dungeon.hero.ready, 140),
				"近弹已落，远弹沿英勇之跃的弧线飞行，尚未交回行动");
		h.screenshot("flying");
		boolean saved = h.get(() -> {
			if (flying().size() != 2) return false;
			Game.scene().onPause();
			return true;
		});
		h.require(saved, "第一枚落地后在暂停入口存档");
		h.waitReady();
		h.check(h.get(() -> allLanded(expected, 4)), "恢复后仅有三枚炸弹，引信尚未走动");
		h.screenshot("landed");
		Level previous = h.get(() -> Dungeon.level);
		h.world("读回刚才只落了一枚的存档", () -> {
			InterlevelScene.mode = InterlevelScene.Mode.CONTINUE;
			Game.switchScene(InterlevelScene.class);
		});
		h.check(h.waitUntil(() -> Game.scene() instanceof GameScene && Dungeon.level != previous
				&& flying().size() == 2 && Actor.findChar(cells[0]) instanceof PrimedBomb, 360),
				"重载时只剩两枚仍在飞行");
		h.waitReady();
		h.closeWindows();
		h.checkFatal(h.get(() -> allLanded(expected, 4)), "不重复放置已落地的炸弹，位置和炉色保持一致");
		h.check(h.get(() -> mech().buff(DwarfMech.BombCooldown.class).cooldown() == 19f), "投弹冷却只经过一回合");
		h.timeScale(1f);
		advance(h, 1);
		h.check(h.get(() -> allLanded(expected, 3)), "下一回合三根引信各自减少一次");

		MechBattle.reenter(h);
		expected.clear();
		move(h, from + 5 * w);
		// 五格外游荡中的机甲不一定立即发现英雄。本段只验证已经锁定目标后的场景重建。
		h.world("机甲锁定英雄", () -> mech().aggro(Dungeon.hero));
		h.timeScale(.2f);
		h.input("投弹途中重建当前场景", () -> Dungeon.hero.spendAndNext(1));
		h.checkFatal(h.waitUntil(() -> flying().size() == 1, 120), "场景重建前有一枚炸弹飞行");
		Scene original = h.get(() -> {
			PrimedBomb bomb = (PrimedBomb)flying().get(0).ch;
			expected.put(bomb.pos, bomb.payload());
			Scene active = Game.scene();
			Game.resetScene();
			return active;
		});
		h.checkFatal(h.waitUntil(() -> Game.scene() != original && Game.scene() instanceof GameScene
				&& flying().size() == 1 && !Dungeon.hero.ready, 240), "重建后只重播一次投弹，英雄仍在等待");
		h.waitReady();
		h.check(h.get(() -> allLanded(expected, 4)), "只落一枚炸弹且引信未走动");
		h.timeScale(1f);

		MechBattle.reenter(h);
		expected.clear();
		move(h, from + 5*w);
		h.frames(40);
		h.timeScale(.25f);
		h.world("一枚在视野外，另一枚的落点被占用", () -> {
			Buff.prolong(Dungeon.hero, Blindness.class, 6f);
			Dungeon.observe();
			h.require(!Dungeon.level.heroFOV[cells[1]] && !Dungeon.level.heroFOV[from], "起点和落点都不在视野内");
			Reflect.set(mech(), "phase", 1);
			mech().time = Actor.now() + 1;
			h.require(Reflect.call(mech(), "placeBombs", new Class[]{int.class}, Dungeon.hero.pos), "两枚炸弹就绪");
			List<PrimedBomb> bombs = Reflect.get(Reflect.get(mech(), "volley"), "airborne");
			bombs.get(0).pos = cells[1];
			bombs.get(1).pos = Dungeon.hero.pos;
			expected.put(cells[1], bombs.get(0).payload());
		});
		h.input("挡住一个落点", () -> Dungeon.hero.spendAndNext(1));
		h.check(h.waitUntil(() -> flying().size() == 2 && Actor.findChar(cells[1]) == null
				&& !Dungeon.level.heroFOV[cells[1]] && flying().stream().anyMatch(s ->
				s.visible && s.ch.pos == cells[1] && lifted(s)), 180), "起点和落点都不可见时，仍在迷雾上方显示飞行轨迹");
		h.frames(13);
		h.screenshot("blind-flight");
		h.waitReady();
		h.check(h.get(() -> allLanded(expected, 4) && Actor.findChar(Dungeon.hero.pos) == Dungeon.hero),
				"放弃被占用的落点，仍能交还行动");
		h.timeScale(1f);
		h.check(h.get(() -> !Dungeon.level.heroFOV[cells[1]]
				&& !Actor.findChar(cells[1]).sprite.visible), "落地后视野外的炸弹不再可见");
		h.screenshot("blind-landed");
		h.world("恢复视野", () -> {
			Buff.detach(Dungeon.hero, Blindness.class);
			Dungeon.observe();
		});
		h.frames(8);
		h.check(h.get(() -> Dungeon.level.heroFOV[cells[1]]
				&& Actor.findChar(cells[1]).sprite.visible), "看见落点后炸弹正常出现");
	}
}
