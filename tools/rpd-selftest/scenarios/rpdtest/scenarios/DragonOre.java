package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import rpdtest.H;
import rpdtest.Scenario;

import java.util.Arrays;

import static rpdtest.scenarios.RegionBossSupport.*;

public class DragonOre implements Scenario {
	public String describe() { return "龙窟侧墙和墙顶显示真实矿脉，普通墙与矿墙分别实挖"; }

	private static int carried() {
		DarkGold ore = Dungeon.hero.belongings.getItem(DarkGold.class);
		return ore == null ? 0 : ore.quantity();
	}

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "DRAGONSKL");
		h.give(new Pickaxe());
		h.gotoLevel(18, DragonBossLevel.class);
		int floor = Terrain.EMPTY, rock = Terrain.WALL, ore = Terrain.WALL_DECO;
		h.world("矿脉数量与拼接", () -> {
			long count = Arrays.stream(Dungeon.level.map).filter(t -> t == ore).count();
			h.check(count >= 21 && count <= 23, "自然生成的矿脉共 " + count + " 处");
			h.check(DungeonTileSheet.stitchInternalWallTile(ore, floor, floor, rock, rock, rock)
					== DungeonTileSheet.WALL_INTERNAL_DECO + 3, "矿墙右侧能看到金纹");
			h.check(DungeonTileSheet.stitchWallOverhangTile(floor, rock, ore, floor)
					== DungeonTileSheet.WALL_OVERHANG_DECO + 2, "从矿墙上方能看到金纹");
			h.check(DungeonTileSheet.stitchInternalWallTile(rock, floor, floor, rock, rock, rock)
					== DungeonTileSheet.WALLS_INTERNAL + 3
					&& DungeonTileSheet.stitchWallOverhangTile(floor, rock, rock, floor)
					== DungeonTileSheet.WALL_OVERHANG + 2, "普通墙不带金纹");
			h.check(Dungeon.level.tileDesc(ore).contains(Messages.get(CavesLevel.class, "wall_deco_desc"))
					&& Dungeon.level.tileDesc(ore).contains(Messages.get(MiningLevel.class, "gold_extra_desc"))
					&& !Dungeon.level.tileDesc(rock).equals(Dungeon.level.tileDesc(ore)), "矿墙与普通墙可通过放大镜区分");
		});
		int c = h.get(() -> find(CaveDragon.class).pos - 4);
		int w = h.get(() -> Dungeon.level.width());
		h.fillTerrain(c%w-2, c/w-3, c%w+2, c/w+3, floor);
		move(h, c);
		h.setTerrain(c-1-w, rock);
		h.setTerrain(c-1, ore);
		h.setTerrain(c-1+w, rock);
		h.setTerrain(c+1-w, rock);
		h.setTerrain(c+1, rock);
		h.setTerrain(c+1+w, rock);
		h.setTerrain(c+w, ore);
		h.setTerrain(c+2*w, rock);
		h.saveAndReload();
		h.frames(45);
		h.screenshot("ore-edges");
		int before = h.get(DragonOre::carried);
		h.tryTap(c+1);
		h.check(h.get(() -> Dungeon.level.passable[c+1] && carried() == before), "右侧普通墙挖通，没有暗金");
		h.tryTap(c-1);
		h.check(h.get(() -> Dungeon.level.passable[c-1] && carried() == before+1), "左侧矿墙挖出一块暗金");
		h.tryTap(c+w);
		h.check(h.get(() -> Dungeon.level.passable[c+w] && carried() == before+2), "下方矿墙再挖出一块暗金");
		h.frames(50);
		h.screenshot("ore-mined");
	}
}
