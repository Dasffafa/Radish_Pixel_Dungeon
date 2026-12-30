package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.CrocodileDive.*;
import static rpdtest.scenarios.CrocodileOpening.*;
import static rpdtest.scenarios.RegionBossSupport.*;

public class CrocodilePause implements Scenario {

	public String describe() { return "在出水、掘坑、泪水和伏击动画中暂停游戏，继续后完成原行动"; }

	private void pause(H h, SewerCrocodile boss, boolean swing) {
		boolean opening = h.get(() -> floor().waitingForSurface());
		h.timeScale(.2f);
		h.input("轮到鳄鱼", () -> Dungeon.hero.spendAndNext(1));
		h.require(h.waitUntil(() -> !hidden() && (swing
				? Reflect.get(boss.sprite, "curAnim") == Reflect.get(boss.sprite, "attack")
				: Reflect.<Integer>get(boss.sprite, "coveredRows") > 0), 400), "暂停在" + (swing ? "挥击" : "浮出水面"));
		h.frames(2);
		if (swing && h.get(() -> Reflect.<Integer>get(boss, "hole") >= 0)) {
			h.check(h.get(() -> Dungeon.level.map[Dungeon.hero.pos] == Terrain.OPEN_DOOR
					&& Reflect.<Integer>get(boss.sprite, "coveredRows") == 0), "有人站在门上，出水后挥击结束才造水");
			h.screenshot("swing");
		}
		h.get(() -> {
			if (opening) {
				h.require(Reflect.<Boolean>get(boss, "greeting"), "出水动画尚未结束");
				String track = Reflect.get(Music.INSTANCE, "lastPlayed");
				h.check(DungeonMusic.current() == DungeonMusic.Theme.CROCODILE
								&& DungeonMusic.Theme.CROCODILE.file(DungeonMusic.SECOND).equals(track),
						"第一次浮出水面期间已切换战斗曲，当前 " + track);
			}
			h.require(Reflect.getStatic(Actor.class, "current") == boss, "原行动尚未结束");
			Game.scene().onPause();
			InterlevelScene.mode = InterlevelScene.Mode.CONTINUE;
			Game.switchScene(InterlevelScene.class);
			return null;
		});
		h.waitReady();
		h.frames(6);
		h.require(h.get(() -> find(SewerCrocodile.class) != boss), "重建场景与首领");
		h.timeScale(4);
	}

	private void dig(H h, int step, boolean swing) {
		SewerCrocodile boss = h.get(() -> find(SewerCrocodile.class));
		int door = boss.pos + 3 * step;
		h.world("用远程攻击引诱鳄鱼掘开门", () -> {
			Level.set(boss.pos, Terrain.WATER);
			Level.set(door, Terrain.OPEN_DOOR);
			Level.set(Dungeon.hero.pos, Terrain.EMPTY);
			GameScene.updateMap();
			boss.time = Actor.now();
			hit(boss, 1);
		});
		h.frames(30);
		if (swing) move(h, door);
		advance(h, 1);
		h.require(h.get(CrocodileDive::hidden), "受远程攻击后有一个潜伏行动");
		pause(h, boss, swing);
		h.check(h.get(() -> Dungeon.level.water[door] && Actor.findChar(swing ? door - step : door) == find(SewerCrocodile.class)
				&& Dungeon.hero.HP == 1000 && !Dungeon.hero.rooted), "继续后只完成挖坑 " + (swing ? "挥击" : "上浮"));
		h.world("结束本次战斗", () -> hit(find(SewerCrocodile.class), 500));
	}

	public void run(H h) {
		dig(h, pool(h), false);
		dig(h, resetPool(h), true);
		resetPool(h);
		SewerCrocodile crying = h.get(() -> find(SewerCrocodile.class));
		int at = crying.pos;
		h.world("恐惧中受伤", () -> {
			Buff.affect(crying, Terror.class, 8).object = Dungeon.hero.id();
			crying.damage(DamageInfo.trueDamage(1));
			crying.time = Actor.now();
		});
		pause(h, crying, true);
		h.check(h.get(() -> Dungeon.level.water[at] && !Reflect.<Boolean>get(find(SewerCrocodile.class), "tears")),
				"读档后完成一次水爆");
		h.world("结束泪水战斗", () -> hit(find(SewerCrocodile.class), 500));

		int near = resetPool(h);
		SewerCrocodile melee = h.get(() -> find(SewerCrocodile.class));
		move(h, melee.pos + near);
		h.world("近战行动前受到重击", () -> {
			melee.time = Actor.now();
			melee.damage(DamageInfo.trueDamage(18));
		});
		pause(h, melee, true);
		h.check(h.get(() -> find(SewerCrocodile.class).buff(Terror.class) != null), "普通挥击暂停后按原计划结算恐惧");
		h.world("结束近战", () -> hit(find(SewerCrocodile.class), 500));

		h.world("指定鳄鱼曲目", () -> DungeonMusic.Theme.CROCODILE.choose(DungeonMusic.SECOND));
		enterPool(h);
		advance(h, 2);
		SewerCrocodile first = h.get(CrocodileOpening::ambusher);
		pause(h, first, false);
		h.check(h.get(() -> Dungeon.hero.rooted && Dungeon.hero.HP < 1000 && occurrences("notice") == 1
				&& !Reflect.<Boolean>get(find(SewerCrocodile.class), "ambushing")), "首次浮起中途读档，仍然吼叫和伏击");
	}
}
