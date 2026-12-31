package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.TestArenaLevel;
import com.shatteredpixel.shatteredpixeldungeon.effects.AtmosphericLight;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.Arrays;

import static rpdtest.scenarios.Arena.c;

public class LightEffects implements Scenario {

	public String describe() { return "真实火把、水池选点、墙角遮挡、显示设置和重载"; }

	private static final int LAMP = c(7, 9);
	private static final int CENTER = c(11, 9);

	public static class Room extends TestArenaLevel {
		@Override
		protected boolean build() {
			super.build();
			map[LAMP - 1] = map[LAMP + 1] = Terrain.WALL;
			map[LAMP] = Terrain.WALL_DECO;
			map[c(14, 9)] = Terrain.WALL_DECO;
			for (int y = 8; y <= 10; y++) {
				for (int x = 10; x <= 12; x++) map[c(x,y)] = Terrain.WATER;
			}
			map[c(10, 10)] = Terrain.ENTRANCE;
			return true;
		}

		@Override
		public Group addVisuals() {
			Group group = super.addVisuals();
			group.add(new PrisonLevel.Torch(LAMP));
			return group;
		}
	}

	private AtmosphericLight light() {
		return Reflect.get(Game.scene(), "lighting");
	}

	private int pools() { return Reflect.get(light(), "poolCount"); }
	private int torches() { return Reflect.get(light(), "torchCount"); }

	private boolean reaches(int cell, int dx, int dy) {
		return Reflect.call(light(), "reaches", new Class<?>[]{int.class, int.class, int.class}, cell, dx, dy);
	}

	private boolean lit(int dx, int dy) {
		return Reflect.call(light(), "torchReaches", new Class<?>[]{int.class, int.class, int.class}, LAMP, dx, dy);
	}

	private void change(H h, int value) {
		h.input("显示设置", () -> {
			WndSettings.last_index = 0;
			GameScene.show(new WndSettings());
		});
		h.frames(4);
		WndSettings win = h.findWindow(WndSettings.class);
		h.require(win != null, "显示设置已打开");
		h.input("调节环境光影", () -> {
			OptionSlider option = Reflect.get(Reflect.get(win, "display"), "optLight");
			h.check(option.top() >= 0 && option.bottom() <= Reflect.<Integer>get(win, "height"),
					"光影控件未超出显示页");
			option.setSelectedValue(value);
			Reflect.call(option, "onChange", new Class<?>[0]);
		});
		h.frames(3);
		if (value == 2) h.screenshot("settings");
		h.closeWindows();
		h.frames(3);
		h.check(h.get(() -> SPDSettings.ambientLight() == value), "显示设置即时生效 " + value);
	}

	public void run(H h) {
		Arena.start(h);
		h.gotoLevel(3, Room.class);
		h.placeHero(c(10, 12));
		h.world("观察", Dungeon::observe);
		h.frames(6);
		float time = h.now();
		boolean[] fov = h.get(() -> Dungeon.level.heroFOV.clone());
		int[] map = h.get(() -> Dungeon.level.map.clone());
		change(h, 0);
		h.check(h.get(() -> torches() == 0), "关闭后无需收集光源");
		change(h, 1);
		h.check(h.get(() -> torches() == 1 && pools() == 1 && Reflect.<int[]>get(light(), "pools")[0] == CENTER),
				"只识别一盏真火把和一片水面");
		change(h, 2);
		h.check(h.now() == time && h.get(() -> Arrays.equals(fov, Dungeon.level.heroFOV)
				&& Arrays.equals(map, Dungeon.level.map)), "三档切换不推进回合或改变地图和视野");
		h.placeHero(CENTER);
		h.world("水面倒影", Dungeon::observe);
		h.frames(8);
		h.check(h.get(() -> Reflect.<Integer>get(light(), "reflectionCount") == 1), "水上收集英雄倒影");
		h.screenshot("reflection");
		h.world("隐身", () -> Dungeon.hero.invisible++);
		h.frames(4);
		h.check(h.get(() -> Reflect.<Integer>get(light(), "reflectionCount") == 0), "隐身时水面不泄露角色");
		h.world("解除隐身", () -> Dungeon.hero.invisible--);
		h.placeHero(c(10, 12));
		h.world("回到岸上", Dungeon::observe);
		h.frames(5);
		h.check(h.get(() -> Reflect.<Integer>get(light(), "reflectionCount") == 0), "离水后清理倒影");
		Mimic mimic = h.spawn(new Mimic(), CENTER);
		h.frames(5);
		h.check(h.get(() -> !mimic.sprite.canReflect() && Reflect.<Integer>get(light(), "reflectionCount") == 0),
				"伪装宝箱不产生额外倒影");
		h.world("宝箱怪现形", () -> mimic.alignment = Char.Alignment.ENEMY);
		h.frames(5);
		h.check(h.get(() -> Reflect.<Integer>get(light(), "reflectionCount") == 1), "现形后的宝箱怪可投影");
		h.world("移除宝箱怪", mimic::banish);
		h.world("预警", () -> GameScene.effect(new TargetedCell(CENTER, 0xDD2222)));
		h.frames(5);
		h.screenshot("target");
		h.check(h.get(() -> reaches(CENTER, 2, 0) && reaches(CENTER, 1, 1)), "同室水面透光");
		h.check(h.get(() -> lit(-1, 1) && lit(1, 1) && lit(1, 2) && !lit(1, 0)),
				"壁灯向下展开，不被两侧墙面夹成方块");
		h.setTerrain(c(7, 10), Terrain.DOOR);
		h.frames(3);
		h.check(h.get(() -> !lit(0, 1) && !lit(1, 2)), "火把下方被挡时不照到门后");
		h.setTerrain(c(7, 10), Terrain.EMPTY);
		h.frames(3);
		h.setTerrain(CENTER + 1, Terrain.DOOR);
		h.frames(3);
		h.check(h.get(() -> !reaches(CENTER, 2, 0) && !reaches(CENTER, 1, 1)), "关门挡光，暗角不漏光");
		h.setTerrain(CENTER + 1, Terrain.OPEN_DOOR);
		h.frames(3);
		h.check(h.get(() -> reaches(CENTER, 2, 0)), "开门后光路恢复");
		h.setTerrain(CENTER + 1, Terrain.WALL);
		h.frames(3);
		h.check(h.get(() -> !reaches(CENTER, 2, 0)), "新墙挡光");
		h.setTerrain(CENTER + 1, Terrain.CHASM);
		h.frames(3);
		h.check(h.get(() -> !reaches(CENTER, 1, 0) && !reaches(CENTER, 1, 1)), "深渊与相邻直角不漏光");
		h.setTerrain(CENTER + 1, Terrain.WATER);
		h.world("检查视野限制", () -> {
			boolean old = Dungeon.level.heroFOV[CENTER + 1];
			try {
				Dungeon.level.heroFOV[CENTER + 1] = false;
				h.check(!reaches(CENTER, 2, 0), "不可见格不能被穿透");
			} finally {
				Dungeon.level.heroFOV[CENTER + 1] = old;
			}
		});
		h.fillTerrain(10, 8, 12, 10, Terrain.EMPTY);
		h.frames(4);
		h.check(h.get(() -> pools() == 0), "蒸干水面后去掉光束");
		h.fillTerrain(10, 8, 12, 10, Terrain.WATER);
		h.frames(4);
		h.check(h.get(() -> pools() == 1), "新水面补回光源");
		h.fillTerrain(6, 10, 9, 10, Terrain.WALL);
		h.frames(5);
		h.check(h.get(() -> !Dungeon.level.heroFOV[LAMP] && torches() == 0), "不可见的火把不发光");
		h.saveAndReload();
		h.frames(5);
		h.check(h.get(() -> pools() == 1 && SPDSettings.ambientLight() == 2), "重载保留档位并重建光源");

		h.placeHero(c(7, 12));
		h.fillTerrain(6, 8, 8, 10, Terrain.WATER);
		h.fillTerrain(9, 1, 9, 19, Terrain.WALL);
		h.world("分隔两片水面", Dungeon::observe);
		h.frames(5);
		h.check(h.get(() -> Dungeon.level.heroFOV[LAMP] && !Dungeon.level.heroFOV[CENTER]
				&& pools() == 1 && Reflect.<int[]>get(light(), "pools")[0] == LAMP),
				"墙后得分更高的水池不影响眼前斜光");
		h.fillTerrain(10, 8, 12, 10, Terrain.EMPTY);
		h.frames(4);
		h.check(h.get(() -> pools() == 1 && Reflect.<int[]>get(light(), "pools")[0] == LAMP),
				"视野外水池蒸干不改变眼前光影");
		h.fillTerrain(9, 1, 9, 19, Terrain.EMPTY);
		h.fillTerrain(10, 8, 12, 10, Terrain.WATER);
		h.world("分开的水池同时可见", Dungeon::observe);
		h.frames(4);
		h.check(h.get(() -> Dungeon.level.heroFOV[CENTER] && pools() == 2),
				"两块可见水面中间隔着地面时分别照亮");
		doorway(h);
	}

	public static class SewerPool extends TestArenaLevel {
		@Override public String tilesTex() { return Assets.Environment.TILES_SEWERS; }
		@Override public String waterTex() { return Assets.Environment.WATER_SEWERS; }
	}

	private void doorway(H h) {
		// 从左上角的门口看见部分水面，再走入池中。池子本身始终没有变化。
		h.gotoLevel(4, SewerPool.class);
		h.fillTerrain(7, 1, 7, 19, Terrain.WALL);
		h.placeHero(c(6, 8));
		h.world("门外观察", Dungeon::observe);
		h.frames(4);
		h.fillTerrain(8, 8, 12, 12, Terrain.WATER);
		h.frames(4);
		h.check(h.get(() -> pools() == 0), "门外看不到池子，也看不到斜光");
		h.setTerrain(c(7, 8), Terrain.OPEN_DOOR);
		h.walkTo(c(7, 8));
		h.frames(6);
		h.require(h.get(() -> pools() == 1), "站在门口看见一束斜光");
		int source = h.get(() -> Reflect.<int[]>get(light(), "pools")[0]);
		h.screenshot("pool-door");
		h.walkTo(c(8, 8));
		h.frames(6);
		h.screenshot("pool-step");
		int inside = h.get(() -> Reflect.<int[]>get(light(), "pools")[0]);
		h.note("水面光源格，门口 " + source + "，入水 " + inside);
		h.check(h.get(() -> Dungeon.level.heroFOV[source] && pools() == 1 && inside == source),
				"走进同一片水面，原光源仍在原格");
		h.walkTo(c(7, 8));
		h.frames(6);
		h.check(h.get(() -> pools() == 1 && Reflect.<int[]>get(light(), "pools")[0] == source),
				"退回门口，水面斜光不跳动");
		// 在池内重新生成水面，测试从视野较大的位置向门口移动。
		h.walkTo(c(8, 8));
		h.fillTerrain(12, 8, 12, 12, Terrain.EMPTY);
		h.frames(4);
		h.check(h.get(() -> Dungeon.level.water[source] && pools() == 1
				&& Reflect.<int[]>get(light(), "pools")[0] != source),
				"右岸退水后旧点虽仍有水，也按新地形重选中心");
		h.fillTerrain(8, 8, 12, 12, Terrain.EMPTY);
		h.frames(4);
		h.fillTerrain(8, 8, 12, 12, Terrain.WATER);
		h.frames(4);
		h.require(h.get(() -> pools() == 1), "池内恢复水面，斜光重新出现");
		int other = h.get(() -> Reflect.<int[]>get(light(), "pools")[0]);
		h.walkTo(c(7, 8));
		h.frames(6);
		h.note("从池内到门口 " + other + "，原格可见 " + h.get(() -> Dungeon.level.heroFOV[other])
				+ "，现为 " + h.get(() -> Reflect.<int[]>get(light(), "pools")[0]));
		h.check(h.get(() -> Dungeon.level.heroFOV[other] && pools() == 1 && Reflect.<int[]>get(light(), "pools")[0] == other),
				"由池内走到门口，仍看得见的水面光源不换格");
		h.require(h.get(() -> !Dungeon.level.heroFOV[c(8, 12)]), "门边看不到池子的左下角");
		h.setTerrain(c(8, 12), Terrain.EMPTY);
		h.frames(4);
		h.check(h.get(() -> pools() == 1 && Reflect.<int[]>get(light(), "pools")[0] == other),
				"雾中水面变化不影响眼前的光");
		h.walkTo(c(8, 8));
		h.setTerrain(other, Terrain.EMPTY);
		h.frames(4);
		h.check(h.get(() -> pools() == 1 && Reflect.<int[]>get(light(), "pools")[0] != other),
				"光源格蒸干后更换位置");
		h.walkTo(c(6, 8));
		h.setTerrain(c(7, 8), Terrain.DOOR);
		h.world("离开水池并关门", Dungeon::observe);
		h.frames(4);
		h.check(h.get(() -> !Dungeon.level.heroFOV[source] && pools() == 0), "关门后不残留斜光");
	}
}
