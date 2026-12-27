package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deminion;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Scenario;

public class FlowerLanding implements Scenario {
	@Override public String describe() { return "不可见格挡照常消耗，印刻者点火不抢回合，半途存档不漏掉落点"; }

	@Override public void run(H h) {
		Arena.start(h);
		Deminion caster = h.spawn(new Deminion(), Arena.c(15, 10));
		FireCrystalFlower flower = h.spawn(new FireCrystalFlower(), Arena.c(13, 12));
		Monk monk = h.spawn(new Monk(), Arena.c(13, 16));
		int target = h.heroPos();
		h.world("视野外武僧格挡来自花的反击", () -> {
			flower.state = flower.PASSIVE;
			monk.state = monk.PASSIVE;
			Buff.affect(monk, Monk.Focus.class);
			Buff.prolong(monk, Deminion.Sigil.class, 9f);
			monk.sprite.visible = false;
			flower.damage(DamageInfo.physical(1, Dungeon.hero, new Dart()));
			h.check(monk.HP == monk.HT && monk.buff(Monk.Focus.class) == null, "没有跳字也会耗掉专注");
			Buff.detach(monk, Deminion.Sigil.class);
			caster.aggro(Dungeon.hero);
			caster.state = caster.HUNTING;
			caster.time = Actor.now();
			Buff.prolong(Dungeon.hero, Deminion.Sigil.class, 9f);
			Level.set(target, Terrain.FURROWED_GRASS);
			h.require(!Dungeon.level.blobs.containsKey(Fire.class), "本层尚无火场");
		});
		int beforeGuide = h.get(() -> flower.HP);
		h.rest(1);
		h.world("印刻者行动过后，火场不能额外行动一次", () -> {
			int fire = Blob.volumeAt(target, Fire.class);
			h.check(flower.HP == beforeGuide - 1 && Dungeon.level.map[target] == Terrain.GRASS
					&& fire == 4 && Dungeon.hero.buff(Burning.class) == null,
					"印刻者借花点燃脚下的枯草，花剩余 " + flower.HP + "/" + beforeGuide + "，地面 " + Dungeon.level.map[target] + "/" + Terrain.GRASS + "，火量 " + fire + "，英雄燃烧 " + (Dungeon.hero.buff(Burning.class) != null));
			caster.state = caster.PASSIVE;
			Buff.detach(Dungeon.hero, Deminion.Sigil.class);
		});

		int next = Arena.c(12, 11);
		h.timeScale(0.1f);
		h.world("另一发射向高草，在飞行中保存", () -> {
			Level.set(next, Terrain.HIGH_GRASS);
			flower.sprite.visible = true;
			flower.damage(DamageInfo.physical(1, Dungeon.hero, new Dart()));
			h.check(Dungeon.level.map[next] == Terrain.HIGH_GRASS && Blob.volumeAt(next, Fire.class) == 0,
					"尚未落地");
		});
		h.saveAndReload();
		h.timeScale(5);
		for (int i = 0; i < 2; i++) {
			int fire = h.get(() -> Blob.volumeAt(next, Fire.class));
			h.check(h.get(() -> Dungeon.level.map[next] == Terrain.GRASS) && fire == 4 - i, "读取后仅点火一次，火量 " + fire);
			if (i == 0) {
				h.rest(1);
				int oldFire = h.get(() -> Blob.volumeAt(target, Fire.class));
				int newFire = h.get(() -> Blob.volumeAt(next, Fire.class));
				h.check(oldFire == 3 && newFire == 3, "旧火和补上的新火同时燃烧，火量 " + oldFire + "、" + newFire);
				h.saveAndReload();
			}
		}
	}
}
