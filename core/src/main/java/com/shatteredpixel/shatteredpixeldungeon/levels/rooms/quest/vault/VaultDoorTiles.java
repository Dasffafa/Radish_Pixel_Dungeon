package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.quest.vault;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;

public abstract class VaultDoorTiles extends CustomTilemap {
	protected abstract boolean updateCell(int cell, int[] data);
	protected abstract void updateAll(int[] data);

	public static void refresh() {
		for (CustomTilemap tile : Dungeon.level.customTiles) refresh(tile);
		for (CustomTilemap tile : Dungeon.level.customWalls) refresh(tile);
	}

	private static void refresh(CustomTilemap tile) {
		if (tile instanceof VaultDoorTiles) {
			VaultDoorTiles door = (VaultDoorTiles) tile;
			if (door.vis == null) return;
			int[] data = new int[door.tileW * door.tileH];
			door.updateAll(data);
			door.vis.map(data, door.tileW);
		}
	}
}
