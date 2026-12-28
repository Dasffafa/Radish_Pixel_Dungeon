package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.dicemage.spells.LightBeamSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.events.HitCheckEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Scenario;

public class FlowerRange implements Scenario {
	@Override public String describe() { return "火晶花回击受墙体、射程与水面影响"; }

	private static void aim(HitCheckEvent event) {
		if (event.getAttacker() instanceof FireCrystalFlower) event.forceHit();
	}

	static void withAccurateShots(Runnable test) {
		EventManager.registerSubscriber(HitCheckEvent.class, FlowerRange.class, "aim", 0);
		try {
			test.run();
		} finally {
			EventManager.unregister(FlowerRange.class);
		}
	}

	private void check(H h, FireCrystalFlower flower, boolean shot, boolean burning, String name) {
		Hero hero = Dungeon.hero;
		Buff.detach(hero, Burning.class);
		int before = hero.HP;
		flower.damage(DamageInfo.physical(1, hero, new Dart()));
		int loss = before - hero.HP;
		boolean wading = Dungeon.level.water[hero.pos] && !hero.flying;
		h.check((shot ? loss >= (wading ? 2 : 4) && loss <= (wading ? 4 : 8) : loss == 0)
				&& (hero.buff(Burning.class) != null) == burning, name + " 受伤 " + loss);
	}

	@Override public void run(H h) {
		FlowerRange.withAccurateShots(() -> exercise(h));
	}

	private void exercise(H h) {
		Arena.start(h);
		FireCrystalFlower flower = h.spawn(new FireCrystalFlower(), Arena.c(18, 10));
		h.world("八格边界与水面", () -> {
			Hero hero = Dungeon.hero;
			check(h, flower, true, true, "射程内");
			Buff.affect(flower, Paralysis.class, 5f);
			h.require(flower.paralysed > 0, "麻痹已生效");
			check(h, flower, false, false, "麻痹时不反击");
			Buff.detach(flower, Paralysis.class);
			check(h, flower, true, true, "麻痹解除后恢复反击");
			Buff.affect(flower, Challenge.SpectatorFreeze.class, 4f);
			int hp = flower.HP;
			check(h, flower, false, false, "决斗旁观时不反击");
			h.check(hp == flower.HP, "旁观状态下没有受到伤害");
			Buff.detach(flower, Challenge.SpectatorFreeze.class);
			Buff.detach(hero, Burning.class);
			hp = hero.HP;
			flower.damage(DamageInfo.magical(1, new Object()));
			h.check(hero.HP == hp && hero.buff(Burning.class) == null, "无主伤害不会归到英雄头上");
			flower.damage(DamageInfo.magical(1, new LightBeamSpell()));
			h.check(hp - hero.HP >= 4 && hp - hero.HP <= 8 && hero.buff(Burning.class) != null, "骰子法师的光束会招致反击");
			int cell = Arena.c(13, 10);
			Level.set(cell, Terrain.WALL);
			check(h, flower, false, false, "墙后不受伤");
			Level.set(cell, Terrain.HIGH_GRASS);
			Level.set(hero.pos, Terrain.FURROWED_GRASS);
			check(h, flower, false, false, "首株高草挡住火球");
			h.check(Dungeon.level.map[cell] == Terrain.HIGH_GRASS && Blob.volumeAt(cell, Fire.class) == 0,
					"第一枚火球还在飞行时高草不变");
		});
		h.require(h.waitUntil(() -> Dungeon.level.map[Arena.c(13, 10)] == Terrain.GRASS, 100),
				"第一枚火球抵达高草");
		h.world("高草落地效果与同格枯草", () -> {
			Hero hero = Dungeon.hero;
			int cell = Arena.c(13, 10);
			h.check(Blob.volumeAt(cell + 1, Fire.class) == 1, "第一发撞墙，墙前一格燃烧一回合");
			h.check(Dungeon.level.map[cell] == Terrain.GRASS && Blob.volumeAt(cell, Fire.class) == 4
					&& Dungeon.level.map[hero.pos] == Terrain.FURROWED_GRASS, "仅破坏第一株高草并点燃四回合");
			check(h, flower, false, false, "目标和枯草同格时只打草");
			h.check(Dungeon.level.map[hero.pos] == Terrain.FURROWED_GRASS && Blob.volumeAt(hero.pos, Fire.class) == 0,
					"第二枚火球抵达前保留枯草");
		});
		h.require(h.waitUntil(() -> Dungeon.level.map[Dungeon.hero.pos] == Terrain.GRASS, 100),
				"第二枚火球抵达枯草");
		h.world("枯草落地效果与水面", () -> {
			Hero hero = Dungeon.hero;
			int cell = Arena.c(13, 10);
			h.check(Dungeon.level.map[hero.pos] == Terrain.GRASS && Blob.volumeAt(hero.pos, Fire.class) == 4,
					"枯草倒伏并点燃四回合");
			Level.set(cell, Terrain.EMPTY);
			Level.set(hero.pos, Terrain.WATER);
			check(h, flower, true, false, "站水中仍受火球直伤但不会被点燃");
			hero.flying = true;
			check(h, flower, true, true, "飞过水面无法避火");
			hero.flying = false;
			Level.set(hero.pos, Terrain.ENTRANCE);
		});
		for (int distance : new int[]{6, 7, 8}) {
			h.placeHero(Arena.c(18 - distance, 10));
			h.world("反击边界", () -> check(h, flower, true, true, distance + " 格仍有反击"));
		}
		h.placeHero(Arena.c(9, 10));
		int edge = Arena.c(10, 10);
		h.timeScale(0.1f);
		h.world("九格外仍反击", () -> {
			Dungeon.level.blobs.get(Fire.class).fullyClear();
			flower.sprite.visible = true;
			check(h, flower, false, false, "超出八格射程不会命中英雄");
			h.check(Blob.volumeAt(edge, Fire.class) == 0, "飞行中不提前点火");
		});
		h.saveAndReload();
		h.timeScale(4);
		h.check(h.get(() -> Blob.volumeAt(edge, Fire.class) == 1), "读档只补上一次第八格的落点");
		h.rest(1);
		h.check(h.get(() -> Blob.volumeAt(edge, Fire.class) == 0), "普通地面一回合后熄灭");
		FireCrystalFlower loaded = h.get(() -> (FireCrystalFlower) Actor.findChar(flower.pos));
		h.world("第八格是水", () -> {
			Level.set(edge, Terrain.WATER);
			loaded.sprite.visible = Dungeon.level.heroFOV[edge] = false;
			check(h, loaded, false, false, "射程外不穿水");
			h.check(Blob.volumeAt(edge, Fire.class) == 0, "水中落点即时熄灭");
		});
		h.placeHero(Arena.c(10, 10));
		Arena.dummy(h, Arena.c(14, 10));
		h.world("生物截断弹道", () -> check(h, loaded, false, false, "穿不过沿途怪物"));
	}
}
