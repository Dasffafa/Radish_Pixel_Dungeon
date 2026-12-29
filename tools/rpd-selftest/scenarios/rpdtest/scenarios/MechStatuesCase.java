package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.MechStatue;
import com.shatteredpixel.shatteredpixeldungeon.damage.*;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.WeaponFamily.Form;
import com.shatteredpixel.shatteredpixeldungeon.levels.*;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.plants.Firebloom;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoCell;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoMob;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.RectF;
import rpdtest.*;

import java.util.Arrays;

import static com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel.throne;
import static rpdtest.scenarios.RegionBossSupport.*;

public class MechStatuesCase implements Scenario {
	public String describe() { return "击退弹推雕像、物品延后一动、封路解除、耐久存读和开门"; }

	private static CityBossLevel.Mech room() { return (CityBossLevel.Mech) Dungeon.level; }

	private static int bodies() {
		return (int) room().mobs.stream().filter(MechStatue.class::isInstance).count();
	}

	private static boolean statue(int cell) {
		return room().statues.contains(cell) && room().solid[cell] && !room().passable[cell];
	}

	private static boolean wholeStatue(Image icon, boolean facesLeft) {
		TextureFilm tiles = new TextureFilm(room().tilesTex(), 16, 16);
		RectF expected = tiles.get(DungeonTileSheet.FLAT_STATUE), actual = icon.frame();
		return expected.left == actual.left && expected.right == actual.right
				&& expected.top == actual.top && expected.bottom == actual.bottom && icon.flipHorizontal == facesLeft;
	}

	private static void arrange(int... cells) {
		int[] positions = Reflect.get(room().statues, "positions");
		for (int pos : positions) if (pos >= 0) Level.set(pos, Terrain.EMPTY);
		for (int i = 0; i < positions.length; i++) {
			positions[i] = i < cells.length ? cells[i] : -1;
			if (positions[i] >= 0) Level.set(positions[i], Terrain.STATUE);
		}
		GameScene.updateMap();
	}

	public void run(H h) {
		MechBattle.enter(h);
		int w = h.get(() -> room().width());
		h.input("左右两边的可移动雕像都显示完整图案", () -> {
			for (int dx : new int[]{-4, -3, 3, 4}) {
				h.check(wholeStatue(WndInfoCell.cellImage(throne + dx), dx > 0), "雕像检视朝向 " + dx);
			}
			MechStatue target = new MechStatue();
			target.pos = throne + 3;
			h.check(wholeStatue(target.sprite(), true), "右侧封路雕像攻打预览保持朝左");
			GameScene.show(new WndInfoCell(throne + 3));
		});
		h.frames(8);
		h.screenshot("right-statue");
		h.closeWindows();
		int first = throne - 3, to = first + w;
		int blocked = first - 2 + w;
		move(h, blocked);
		h.world("控制下一发炮弹，固定落点", () -> {
			DwarfMech mech = find(DwarfMech.class);
			Actor.delayChar(mech, 80);
			h.check(statue(first) && statue(first - 1) && statue(throne + 3) && statue(throne + 4), "只有场内四座雕像参与击退");
			int foyer = throne + 9*w - 2;
			h.check(room().map[foyer] == Terrain.STATUE && !room().statues.contains(foyer), "前厅雕像不参与");
			room().drop(new Gold(29), to);
			room().plant(new Firebloom.Seed(), to);
			Level.set(to, Terrain.HIGH_GRASS);
			GameScene.add(Blob.seed(to, 10, SmokeScreen.class));
			h.require(room().plants.get(to) != null && room().heaps.get(to) != null, "目的格有草、植物与物品");
			MechWeapons.shellAt(first - w);
			int[] area = Reflect.get(mech, "area");
			h.check(Arrays.stream(area).anyMatch(c -> c == first) && Arrays.stream(area).anyMatch(c -> c == first - 1),
					"预警包含两座雕像");
		});
		h.screenshot("aim");
		h.saveAndReload();
		advance(h, 1);
		h.check(h.get(() -> statue(first) && !statue(to)), "英雄仍能响应炮弹预警");
		advance(h, 1);
		h.require(h.get(() -> statue(to) && room().map[first] == Terrain.EMPTY_DECO && room().passable[first]),
				"读档后雕像平移一格，原位留下碎石");
		h.check(h.get(() -> statue(first - 1) && Dungeon.hero.pos == blocked), "另一座被英雄挡住，位置不变");
		h.check(h.get(() -> room().plants.get(to) == null && room().blobs.get(SmokeScreen.class).cur[to] == 0
				&& !room().flamable[to]), "清除植物、草和烟雾");
		h.check(h.get(() -> bodies() == 0 && room().heaps.get(to) != null && Dungeon.hero.buff(MechStatues.Eject.class) != null),
				"未封路时没有额外怪物，物品等英雄行动");
		h.screenshot("landed");
		h.saveAndReload();
		h.check(h.get(() -> statue(to) && room().map[first] == Terrain.EMPTY_DECO && room().heaps.get(to) != null),
				"重载没有提前弹出或重置雕像和碎石");
		h.rest(1);
		h.check(h.get(() -> room().heaps.get(to) == null && items(Gold.class) == 29 && Dungeon.hero.buff(MechStatues.Eject.class) == null),
				"行动一次，物品全部弹出且数量不变");
		h.screenshot("eject");
		h.input("检视可移动雕像", () -> {
			h.check(wholeStatue(WndInfoCell.cellImage(to), false), "移动和重载后仍显示完整雕像");
			GameScene.show(new WndInfoCell(to));
		});
		h.frames(8);
		h.screenshot("description");
		h.closeWindows();
		h.world("测试边界与相邻的两座雕像", () -> {
			int edge = throne + 6;
			arrange(edge, throne + 3, throne + 4, throne - 4);
			room().statues.push(edge - 1, new int[]{edge});
			room().statues.push(throne + 2, new int[]{throne + 3});
			room().statues.pull(edge, edge + 1);
			room().statues.pull(throne + 3, throne + 4);
			room().statues.pull(edge, Dungeon.hero.pos);
			h.check(statue(edge) && statue(throne + 3) && statue(throne + 4), "墙和另一座雕像都不能被挤开");
		});

		int corner = throne - 6 - 4*w, stone = corner + 1;
		move(h, stone + 2);
		h.world("在实际墙角保留最后一条通道", () -> {
			arrange(stone - w, stone + w, corner + w, stone + 1);
			h.require(room().passable[corner] && room().passable[stone] && room().solid[corner - w], "墙角尺寸和斜向通路");
			room().statues.push(stone + 2, new int[]{stone + 1});
			h.require(bodies() == 4 && statue(stone), "四座一起变为目标，仍是实墙");
		});
		advance(h, 1);
		move(h, stone + 1);
		h.world("雕像战斗属性和免疫", () -> {
			MechStatue body = (MechStatue) Actor.findChar(stone);
			h.check(wholeStatue(body.sprite(), false), "阻塞时可攻击的雕像仍显示完整图案");
			Ballistica bolt = new Ballistica(Dungeon.hero.pos, stone, Ballistica.MAGIC_BOLT);
			h.require(bolt.collisionPos == stone, "诅咒法杖能瞄准封路雕像");
			h.check(!new CursedWand.SheepPolymorph().valid(null, Dungeon.hero, bolt, false),
					"封路雕像不能因变羊而失去攻击目标");
			h.check(body.HP == 800 && body.HT == 800 && body.speed() == 0 && body.damageRoll() == 0
					&& body.attackSkill(Dungeon.hero) == 0 && body.defenseSkill(Dungeon.hero) == 0 && body.EXP == 0
					&& Char.hasProp(body, Char.Property.IMMOVABLE), "雕像生命、静止属性和零攻击");
			h.check(WeaponMatchup.of(body).factor(Form.PIERCE) == .75f && WeaponMatchup.of(body).factor(Form.STRIKE) == 1.25f,
					"抗穿刺弱打击");
			Buff.affect(body, Haste.class, 2);
			Buff.affect(body, Blindness.class, 3);
			body.damage(DamageInfo.of(100, DamageType.TOXIC, null, new ToxicGas()));
			h.check(body.HP == 800 && body.buffs().isEmpty(), "正负状态和毒气均无效");
			for (int i = 0; i < Dungeon.hero.visibleEnemies(); i++) {
				h.check(!(Dungeon.hero.visibleEnemy(i) instanceof MechStatue), "不计入可见敌人");
			}
			hit(body, 100);
			h.check(body.HP == 700 && statue(stone), "正常受到直接伤害，仍不可通行");
		});
		h.screenshot("sealed");
		h.input("检视封路雕像", () -> GameScene.show(new WndInfoMob((MechStatue) Actor.findChar(stone))));
		h.frames(8);
		h.screenshot("sealed-stats");
		h.closeWindows();
		h.saveAndReload();
		h.require(h.get(() -> bodies() == 4 && Actor.findChar(stone).HP == 700 && statue(stone)),
				"重载后四个目标与地形、生命对应");
		h.world("重开通道", () -> room().statues.push(corner, new int[]{stone}));
		h.check(h.get(() -> statue(stone)), "英雄所在格阻挡雕像");
		move(h, stone + 2);
		h.world("恢复地形", () -> room().statues.push(corner, new int[]{stone}));
		advance(h, 1);
		h.require(h.get(() -> bodies() == 0 && statue(stone + 1) && Actor.findChar(stone + 1) == null),
				"通路恢复，全部目标消失，仍是相同地形");
		h.saveAndReload();
		h.world("再次封路", () -> room().statues.push(stone + 2, new int[]{stone + 1}));
		advance(h, 1);
		h.require(h.get(() -> bodies() == 4 && Actor.findChar(stone).HP == 700), "隐藏的生命能跨存档保留");
		move(h, stone + 1);
		h.world("留一击生命", () -> hit(Actor.findChar(stone), 699));
		for (int n = 0; n < 35 && h.get(() -> bodies() > 0); n++) h.attack(stone);
		h.require(h.get(() -> bodies() == 0 && room().passable[stone] && room().map[stone] == Terrain.EMPTY_DECO),
				"英雄点击攻击击碎雕像，解除封锁");
		int top = throne - 6*w, bottom = throne + 6*w;
		h.world("两扇门旁各一座，第三座离门两格", () -> {
			arrange(top + w - 1, bottom - w, bottom - 2*w);
			room().unseal();
			h.check(room().map[top] == Terrain.DOOR && room().map[bottom] == Terrain.DOOR
					&& room().passable[top+w-1] && room().passable[bottom-w] && statue(bottom-2*w),
					"开门只破坏门边雕像");
		});
		h.saveAndReload();
		h.check(h.get(() -> statue(bottom-2*w) && room().passable[top+w-1] && room().passable[bottom-w]), "重载后门旁仍然畅通");
	}
}
