package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Lamp;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.FogOfWar;
import com.watabou.noosa.Game;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class LampSight implements Scenario {
	public String describe() { return "明灯的墙体遮挡、灵视、失明、魔法免疫与卸下后的迷雾"; }

	private int fogAt(int x, int y) {
		FogOfWar fog = Reflect.get(Game.scene(), "fog");
		return fog.texture.bitmap.getPixel(2*x, 2*y);
	}

	private void checkWall(H h, String step) {
		h.get(() -> {
			int seen = 0;
			for (int y = 1; y <= 19; y++) {
				for (int x = 9; x <= 19; x++) {
					if (Dungeon.level.heroFOV[Arena.c(x, y)]) seen++;
				}
			}
			h.check(seen == 0 && Dungeon.level.heroFOV[Arena.c(8, 10)], step + " 照到墙面，看不到墙后 " + seen);
			return null;
		});
	}

	public void run(H h) {
		Arena.start(h);
		h.placeHero(Arena.c(4, 10));
		h.fillTerrain(8, 1, 8, 19, Terrain.WALL);
		Hero hero = Dungeon.hero;
		Dagger lamp = h.give(new Dagger());
		int base = h.get(() -> Dungeon.level.viewDistance);
		h.world("给匕首附上明灯", () -> {
			lamp.level(6);
			lamp.enchant(new Lamp());
			lamp.identify();
			Dungeon.observe();
		});
		checkWall(h, "普通视野");
		h.use(lamp, Weapon.AC_EQUIP);
		h.waitReady();
		h.frames(10);
		h.check(h.get(() -> hero.belongings.equippedWeapon() == lamp && hero.viewDistance == base + 9), "明灯增加原有 3+等级 的视距");
		checkWall(h, "完整墙");
		h.screenshot("wall");
		for (int terrain : new int[]{Terrain.DOOR, Terrain.SECRET_DOOR, Terrain.LOCKED_DOOR, Terrain.WALL_DECO}) {
			h.fillTerrain(8, 10, 8, 10, terrain);
			h.world("重算闭门视野", Dungeon::observe);
			checkWall(h, "墙门 " + terrain);
		}
		Rat rat = Arena.dummy(h, Arena.c(10,10));
		h.world("单独获得灵视", () -> {
			Buff.affect(hero, MindVision.class, 8f);
			Dungeon.observe();
			h.check(Dungeon.level.heroFOV[rat.pos] && hero.mindVisionEnemies.contains(rat), "灵视仍感知墙后的目标");
			Buff.detach(hero, MindVision.class);
			Dungeon.observe();
		});
		checkWall(h, "灵视结束");
		h.fillTerrain(8, 10, 8, 10, Terrain.OPEN_DOOR);
		h.world("推开门", Dungeon::observe);
		h.frames(10);
		int far = Arena.c(17, 10);
		h.check(h.get(() -> Dungeon.level.heroFOV[far]), "开门能照到原范围外的地面");
		h.screenshot("open");
		Arena.dummy(h, far);
		h.rest(1);
		h.require(h.get(() -> hero.visibleEnemies() == 2), "近处和加成范围内各有一个敌人");
		int lit = h.get(() -> fogAt(17,10));
		h.world("失明", () -> Buff.affect(hero, Blindness.class, 10f));
		h.rest(1);
		h.check(h.get(() -> !Dungeon.level.heroFOV[Arena.c(7, 10)] && !Dungeon.level.heroFOV[far]), "失明时无明灯视野");
		h.world("恢复视觉", () -> {
			Buff.detach(hero, Blindness.class);
			h.check(Dungeon.level.heroFOV[far], "解除失明时不用再行动就能看到明灯范围");
		});
		h.rest(1);
		h.check(h.get(() -> Dungeon.level.heroFOV[far]), "复明后恢复");
		h.world("魔法免疫", () -> Buff.affect(hero, MagicImmune.class, 10f));
		h.rest(1);
		h.frames(5);
		h.check(h.get(() -> fogAt(17,10) != lit), "魔法免疫时明灯照亮的远处变暗");
		h.check(h.get(() -> hero.buff(MagicImmune.class) != null && hero.viewDistance == base && !Dungeon.level.heroFOV[far]),
				"魔法免疫期间禁用明灯");
		h.world("结束免疫", () -> Buff.detach(hero, MagicImmune.class));
		h.rest(1);
		h.check(h.get(() -> Dungeon.level.heroFOV[far]), "免疫结束恢复");
		h.use(lamp, Weapon.AC_UNEQUIP);
		h.waitReady();
		h.frames(14);
		h.check(h.get(() -> hero.viewDistance == base && !Dungeon.level.heroFOV[far] && Dungeon.level.visited[far]), "卸下只保留已探索状态");
		h.check(h.get(() -> hero.visibleEnemies() == 1 && hero.visibleEnemy(0) == rat), "卸下时敌人列表同步收缩");
		int after = h.get(() -> fogAt(17,10));
		h.world("强制重绘作对照", GameScene::updateFog);
		h.frames(12);
		int expected = h.get(() -> fogAt(17,10));
		h.check(after == expected && lit != expected, "卸下后原先的远处地面也及时变暗 " + lit + "/" + after + "/" + expected);
		h.use(lamp, Weapon.AC_EQUIP);
		h.waitReady();
		h.check(h.get(() -> hero.visibleEnemies() == 2), "换回时敌人列表立即恢复");
		h.world("模拟黑暗楼层与灯光", () -> {
			Dungeon.level.viewDistance = 2;
			Buff.affect(hero, Light.class, 18f);
			h.check(hero.viewDistance == Light.DISTANCE + 9 && Dungeon.level.heroFOV[far], "点灯的首次观察就计入明灯");
			YogDzewa yog = new YogDzewa();
			Reflect.set(yog, "phase", 3);
			yog.updateVisibility(Dungeon.level);
			h.check(hero.viewDistance == Light.DISTANCE + 9 && Dungeon.level.heroFOV[far], "有灯光时召唤拳头不丢失明灯");
		});
		h.rest(1);
		h.check(h.get(() -> hero.viewDistance == Light.DISTANCE + 9 && Dungeon.level.heroFOV[far]), "灯光与明灯按原规则叠加");
		int middle = Arena.c(14, 10);
		int steady = h.get(() -> fogAt(14, 10));
		h.world("熄灭灯光", () -> {
			Buff.detach(hero, Light.class);
			h.check(hero.viewDistance == 11 && Dungeon.level.heroFOV[middle] && !Dungeon.level.heroFOV[far],
					"熄灯的首次观察只去掉灯光加成");
		});
		h.frames(5);
		h.check(h.get(() -> fogAt(14, 10) == steady), "下一回合前，仍在明灯范围内的地面没有闪黑");
		h.rest(1);
		h.frames(5);
		h.check(h.get(() -> fogAt(17,10) == expected), "灯光消退后重新遮住明灯照不到的地面");
		h.check(h.get(() -> hero.viewDistance == 11 && !Dungeon.level.heroFOV[far]), "灯光消退后只保留明灯");
		h.world("只持有明灯时古神召唤拳头", () -> {
			YogDzewa yog = new YogDzewa();
			Reflect.set(yog, "phase", 4);
			yog.updateVisibility(Dungeon.level);
			h.check(hero.viewDistance == 10 && Dungeon.level.heroFOV[middle] && !Dungeon.level.heroFOV[middle+1],
					"基础视距降至一格，明灯加成始终保留");
		});
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.viewDistance == Dungeon.level.viewDistance + 9
				&& Dungeon.level.heroFOV[middle]), "读档时仍按主手明灯计算视野");
	}
}
