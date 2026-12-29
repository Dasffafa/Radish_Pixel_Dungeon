/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2024 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoors;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialStair;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialStairs;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTerrainTilemap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Image;

public class WndInfoCell extends Window {
	
	private static final float GAP	= 2;
	
	private static final int WIDTH = 120;

	// 同一格可能同时有传送门和分支楼梯的黄边。贴图集合无序，装饰层不能盖掉可调查的内容。
	private static class CellVisual {
		Image image;
		String name;
		String desc;

		CellVisual(int cell) {
			int x = cell % Dungeon.level.width();
			int y = cell / Dungeon.level.width();
			for (CustomTilemap tile : Dungeon.level.customTiles) {
				int tx = x - tile.tileX, ty = y - tile.tileY;
				if (tx < 0 || tx >= tile.tileW || ty < 0 || ty >= tile.tileH) continue;
				Image icon = tile.image(tx, ty);
				if (icon == null) continue;
				if (image == null) image = icon;
				String title = tile.name(tx, ty);
				String text = tile.desc(tx, ty);
				if (title != null || text != null) {
					image = icon;
					name = title;
					desc = text;
					break;
				}
			}
		}
	}

	private static Image terrainImage(int cell) {
		if (Dungeon.level.water[cell]) {
			Image water = new Image(Dungeon.level.waterTex());
			water.frame(0, 0, DungeonTilemap.SIZE, DungeonTilemap.SIZE);
			return water;
		}
		int tile = Dungeon.level.pit[cell] ? Terrain.CHASM : Dungeon.level.map[cell];
		return DungeonTerrainTilemap.tile(cell, tile);
	}

	public static Image cellImage(int cell) {
		Image image = new CellVisual(cell).image;
		return image != null ? image : terrainImage(cell);
	}

	private static String terrainName(int cell) {
		int tile = Dungeon.level.map[cell];
		Trap trap = Dungeon.level.traps.get(cell);
		if (trap instanceof Trap.Vent && trap.visible) return trap.name();
		// 危险感知只揭示陷阱，不改变底层地形。标题和检视列表按同一个可见状态判断。
		if (tile == Terrain.TRAP || tile == Terrain.SECRET_TRAP) {
			tile = trap != null && trap.visible ? Terrain.TRAP : Terrain.EMPTY;
		}
		return Dungeon.level.tileName(tile);
	}

	static String terrainDesc(int cell) {
		if (Dungeon.level instanceof CityBossLevel.Mech && ((CityBossLevel.Mech) Dungeon.level).statues.contains(cell)) {
			return Messages.get(CityBossLevel.Mech.class, "statue_desc");
		}
		Trap trap = Dungeon.level.traps.get(cell);
		if (trap instanceof Trap.Vent && trap.visible) return trap.desc();
		return Dungeon.level.tileDesc(Dungeon.level.map[cell]);
	}

	public static String cellName(int cell) {
		String name = new CellVisual(cell).name;
		return name != null ? name : terrainName(cell);
	}

	public WndInfoCell(int cell) {
		CellVisual visual = new CellVisual(cell);
		IconTitle titlebar = new IconTitle();
		titlebar.icon(visual.image != null ? visual.image : terrainImage(cell));
		String cellLabel = visual.name != null ? visual.name : terrainName(cell);

		LevelTransition trans = Dungeon.level.getTransition(cell);
		SpecialStair stair = SpecialStairs.of(Dungeon.level, trans);
		if (stair != null) {
			cellLabel = Messages.get(SpecialStairs.class, "short", cellLabel);
		}
		titlebar.label(cellLabel);

		String desc = visual.desc != null ? visual.desc : terrainDesc(cell);
		if (Dungeon.level instanceof SewerBossLevel.Crocodile
				&& ((SewerBossLevel.Crocodile) Dungeon.level).dangerousWater(cell)) {
			if (!desc.isEmpty()) desc += "\n\n";
			desc += Messages.get(SewerCrocodile.class, "water");
		}
		if (stair != null) {
			String blocked = SpecialStairs.blockMessage(stair);
			if (blocked != null) {
				if (!desc.isEmpty()) desc += "\n\n";
				desc += blocked;
			}
		}

		//特殊门：检视时给出当前状态与真实解锁条件
		String doorInfo = SpecialDoors.examineMessage(
				SpecialDoors.get(Dungeon.level, cell), Dungeon.level, cell);
		if (doorInfo != null) {
			if (desc.length() > 0) {
				desc += "\n\n";
			}
			desc += doorInfo;
		}

		titlebar.setRect(0, 0, WIDTH, 0);
		add(titlebar);

		RenderedTextBlock info = PixelScene.renderTextBlock(6);
		add(info);

		if (Dungeon.level.heroFOV[cell]) {
			for (Blob blob : Dungeon.level.blobs.values()) {
				if (blob.volume > 0 && blob.cur[cell] > 0 && blob.tileDesc() != null) {
					if (desc.length() > 0) {
						desc += "\n\n";
					}
					desc += blob.tileDesc();
				}
			}
		}
		
		info.text( desc.length() == 0 ? Messages.get(this, "nothing") : desc );
		info.maxWidth(WIDTH);
		info.setPos(titlebar.left(), titlebar.bottom() + 2*GAP);
		
		resize( WIDTH, (int)info.bottom()+2 );
	}
}
