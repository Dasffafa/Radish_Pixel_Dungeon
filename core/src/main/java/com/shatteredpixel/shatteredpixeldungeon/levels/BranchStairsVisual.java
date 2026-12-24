/*
 * Radish Pixel Dungeon
 * 副本上下楼梯和已有出入口的方向标记
 */

package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.tiles.custom.Carpet;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.watabou.noosa.Tilemap;
import com.watabou.utils.Bundle;

public class BranchStairsVisual extends CustomTilemap {

	private boolean up;
	private boolean frameOnly;

	// 根据建图或恢复后的过渡点重建，既能修复旧档的朝向，也能保留矿梯、宝库井口和传送阵。
	static void rebuild(Level level) {
		level.customTiles.removeIf(tile -> tile instanceof BranchStairsVisual);
		for (LevelTransition gate : level.transitions) {
			if (gate.type != LevelTransition.Type.BRANCH_ENTRANCE && gate.type != LevelTransition.Type.BRANCH_EXIT) continue;
			BranchStairsVisual stairs = new BranchStairsVisual(gate.type == LevelTransition.Type.BRANCH_ENTRANCE);
			stairs.pos(gate.cell(), level);
			for (CustomTilemap tile : level.customTiles) {
				if (tile instanceof Carpet || tile instanceof BranchStairsVisual) continue;
				if (tile.tileX + tile.tileW / 2 == stairs.tileX && tile.tileY + tile.tileH / 2 == stairs.tileY) {
					stairs.frameOnly = true;
					break;
				}
			}
			level.customTiles.add(stairs);
		}
	}

	//读档时 Bundle 靠反射调用无参构造函数来创建实例：没有它的话这块贴图读不回来，
	//每读一次这一层还会上报一次「无法实例化」的异常。朝向随后在 restoreFromBundle 里读回
	public BranchStairsVisual() {
		this( false );
	}

	public BranchStairsVisual( boolean up ) {
		this.up = up;
		texture = Assets.Environment.DUNGEON_STAIRS;
		tileW = tileH = 1;
	}

	private static final String UP = "up";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( UP, up );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		//旧存档里没有这个键（那时这块贴图根本读不回来），朝向由关卡读档后按过渡点重建时给出
		if (bundle.contains( UP )) up = bundle.getBoolean( UP );
	}

	@Override
	public Tilemap create() {
		Tilemap v = super.create();
		int frame = (frameOnly ? 2 : 0) + (up ? 0 : 1);
		v.map(new int[]{frame}, 1);
		return v;
	}
}
