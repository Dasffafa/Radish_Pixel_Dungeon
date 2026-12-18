package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.effects.SceneDetails;
import com.shatteredpixel.shatteredpixeldungeon.effects.ShieldHalo;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Annoying;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Kinetic;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Shuriken;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class SceneDetailsTest implements Scenario {
	public String describe() { return "临渊瀑布、环境生物、护盾和投掷物复用"; }

	public void run(H h) {
		Arena.start(h);
		h.fillTerrain(7, 11, 12, 11, Terrain.WATER);
		h.fillTerrain(7, 12, 12, 13, Terrain.CHASM);
		h.fillTerrain(7, 8, 12, 8, Terrain.WALL);
		SceneDetails fx = h.get(GameScene::details);
		MissileSprite missile = new MissileSprite();
		int[] landings = {0};
		h.world("入场", () -> {
			Reflect.call(fx, "scan", new Class<?>[0]);
			h.check((int)Reflect.get(fx, "count") == 6, "六格临渊水流");
			h.check((int)Reflect.get(fx, "frog") >= 0 && (int)Reflect.get(fx, "beetle") >= 0, "水边和墙边装饰");
			int frog = Reflect.get(fx, "frog"), beetle = Reflect.get(fx, "beetle");
			Dungeon.level.heroFOV[frog] = Dungeon.level.heroFOV[beetle] = false;
			Reflect.call(fx, "scan", new Class<?>[0]);
			h.check((int)Reflect.get(fx, "frog") == -1 && (int)Reflect.get(fx, "beetle") == -1, "原位置不可见时不立即迁移");
			Dungeon.level.heroFOV[frog] = Dungeon.level.heroFOV[beetle] = true;
			Reflect.call(fx, "scan", new Class<?>[0]);
			h.check((int)Reflect.get(fx, "frog") == -1 && (int)Reflect.get(fx, "beetle") == -1, "视野快速恢复不闪现");
			Reflect.set(fx, "frogWait", 0f);
			Reflect.set(fx, "beetleWait", 0f);
			Reflect.call(fx, "scan", new Class<?>[0]);
			h.check((int)Reflect.get(fx, "frog") == frog && (int)Reflect.get(fx, "beetle") == beetle, "恢复原栖息地");
			h.check(Dungeon.level.mobs.isEmpty(), "没有新增怪物");
			Buff.affect(Dungeon.hero, Barrier.class).setShield(10);
			Reflect.set(fx, "dripIn", 0.31f);
			Dungeon.hero.sprite.parent.add(missile);
			Shuriken star = new Shuriken();
			star.enchant(new Kinetic());
			missile.reset(Dungeon.hero.sprite, Arena.c(16, 10), star, () -> landings[0]++, 0.22f);
			h.check(Reflect.get(missile, "trail") != null, "附魔有拖尾");
		});
		h.frames(12);
		h.screenshot("falls-and-trail");
		h.frames(160);
		h.world("复用投掷物", () -> {
			h.check(landings[0] == 1 && !missile.alive, "只命中一次");
			h.check((float)Reflect.get(fx, "dripIn") > 0, "水滴计时重置");
			ShieldHalo halo = Reflect.get(Dungeon.hero.sprite, "shield");
			h.check(halo.visible && halo.width() == halo.height() && Dungeon.hero.shielding() == 10,
					"圆形护盾持续显示且不消耗护盾值");
			int middle = halo.texture.width / 2;
			int rim = halo.texture.getPixel(0, middle) >>> 24;
			h.check(rim > (halo.texture.getPixel(middle, middle) >>> 24)
					&& (halo.texture.getPixel(0, 0) >>> 24) == 0, "圆罩边缘比中心亮且四角透明");
			Shuriken star = new Shuriken();
			star.enchant(new Annoying());
			star.cursedKnown = false;
			missile.reset(Arena.c(7, 9), Arena.c(13, 9), star, () -> landings[0]++);
			h.check(Reflect.get(missile, "trail") == null, "复用时不泄露未知诅咒");
			for (int x=7; x<=12; x++) Dungeon.level.heroFOV[Arena.c(x, 11)] = false;
			Reflect.call(fx, "scan", new Class<?>[0]);
			h.check((int)Reflect.get(fx, "count") == 0 && (int)Reflect.get(fx, "frog") == -1
					&& (int)Reflect.get(fx, "pool") == -1, "隐藏的水不生成水流、青蛙或滴水");
		});
		h.frames(80);
		h.check(h.get(() -> landings[0] == 2), "第二次仅命中一次");
		h.fillTerrain(7, 11, 12, 11, Terrain.EMPTY);
		h.fillTerrain(8, 12, 11, 12, Terrain.WATER);
		h.world("侧向落水", () -> {
			for (int y = 11; y <= 13; y++) {
				for (int x = 7; x <= 12; x++) Dungeon.level.heroFOV[Arena.c(x, y)] = true;
			}
			Reflect.call(fx, "scan", new Class<?>[0]);
			h.check((int)Reflect.get(fx, "count") == 6, "正面四格与两侧各一格");
		});
		h.fillTerrain(8, 12, 11, 12, Terrain.EMPTY);
		h.fillTerrain(8, 13, 11, 13, Terrain.WATER);
		h.world("上方深渊", () -> {
			for (int y = 12; y <= 13; y++) {
				for (int x = 7; x <= 12; x++) Dungeon.level.heroFOV[Arena.c(x, y)] = true;
			}
			Reflect.call(fx, "scan", new Class<?>[0]);
			h.check((int)Reflect.get(fx, "count") == 2, "水不向上倒流");
		});
		h.fillTerrain(8, 13, 11, 13, Terrain.EMPTY);
		h.frames(80);
		h.check(h.get(() -> (int)Reflect.get(fx, "count") == 0), "地形改变后撤销");
	}
}
