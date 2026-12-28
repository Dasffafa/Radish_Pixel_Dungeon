/*
 * 苔藓分支在主线的出口房间，只能作为落点，不能从这里返回苔藓。
 *
 * InterlevelScene 需要靠 transition 的 linkId 定位落点，因此保留 transition，
 * 只把地形改成普通地面并标记 sealed。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialStairs;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.watabou.noosa.Tilemap;
import com.watabou.utils.Point;

public class MossExitRoomInMain extends SpecialRoom {

    @Override
    public int minWidth() {
        return 5;
    }

    @Override
    public int minHeight() {
        return 5;
    }

    @Override
    public int maxWidth() {
        return 7;
    }

    @Override
    public int maxHeight() {
        return 7;
    }

    @Override
    public boolean canMerge(Level level, Room other, Point point, int mergeTerrain) {
        return false;
    }

    @Override
    public void paint(Level level) {
        Painter.fill(level, this, Terrain.WALL);
        Painter.fill(level, this, 1, Terrain.EMPTY);

        for (Room.Door door : connected.values()) {
            door.set(Room.Door.Type.REGULAR);
        }

        Point center = center();
        int entranceCell = level.pointToCell(center);

        LevelTransition gate = LevelTransition.branchUp(level, entranceCell,
                Dungeon.mossRoute.exitLink, Branches.MOSS, 2);
        level.transitions.add(gate);
        com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialStairs.add(level, gate).oneWay();
        // 出口由独立贴图绘制，下面保留可通行地面，避免铺草、铺水或埋陷阱。
        Painter.set(level, entranceCell, Terrain.CUSTOM_DECO_EMPTY);

        OneWayPortalVisual vis = new OneWayPortalVisual();
        vis.pos(center.x, center.y);
        level.customTiles.add(vis);
    }

    public static class OneWayPortalVisual extends CustomTilemap {

        {
            texture = Assets.Environment.TILES_MOSS;
            tileW = tileH = 1;
        }

        final int TEX_WIDTH = 256;

        @Override
        public Tilemap create() {
            Tilemap v = super.create();
            v.map(mapSimpleImage(0, 1, TEX_WIDTH), 1);
            return v;
        }

        @Override
        public String name(int tileX, int tileY) {
            return Messages.get(this, "name");
        }

        @Override
        public String desc(int tileX, int tileY) {
            return Messages.get(this, "desc");
        }
    }

    @Override
    public void onLevelLoad(Level level) {
        super.onLevelLoad(level);

        for (LevelTransition transition : level.transitions) {
            if (inside(transition.center())) {
                transition.linkId = Dungeon.mossRoute.exitLink;
                transition.direction = LevelTransition.Direction.UP;
                transition.destBranch = Branches.MOSS;
                transition.destDepth = 2;
                transition.type = LevelTransition.Type.BRANCH_ENTRANCE;
                SpecialStairs.add(level, transition).oneWay();
                // 旧档可能先按高草构建视野和通行表，改地形时同步更新这些标记。
                // 正常楼梯读档时保留蛛网等地表效果重新建立的标记。
                int cell = transition.cell();
                if (level.map[cell] != Terrain.CUSTOM_DECO_EMPTY || level.traps.get(cell) != null) {
                    Level.set(cell, Terrain.CUSTOM_DECO_EMPTY, level);
                }
                return;
            }
        }
    }

    @Override
    public boolean connect(Room room) {
        if (room.isExit()) return false;
        return super.connect(room);
    }
}
