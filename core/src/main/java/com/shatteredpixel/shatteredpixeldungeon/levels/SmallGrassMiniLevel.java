package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.GoblinRider;
import com.shatteredpixel.shatteredpixeldungeon.effects.SnDBGM;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.BlessScrollRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MossEntranceRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MossExitRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SpecialRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.EntranceRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.ExitRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StandardRoom;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class SmallGrassMiniLevel extends SewerLevel {
    @Override
    public boolean activateTransition(Hero hero, LevelTransition transition) {
        if (Dungeon.depth != 2 || transition.type != LevelTransition.Type.BRANCH_EXIT
                || !Branches.MAIN.equals(transition.destBranch)) return super.activateTransition(hero, transition);

        Game.runOnRenderThread(() -> {
            if (Dungeon.level != this || Dungeon.hero != hero || Game.switchingScene()) return;
            GameScene.show(new WndOptions((String) null, Messages.get(this, "exit_warn"),
                    Messages.get(this, "exit_yes"), Messages.get(this, "exit_no")) {
                @Override
                protected void onSelect(int index) {
                    if (index == 0 && Dungeon.level == SmallGrassMiniLevel.this && Dungeon.hero == hero
                            && hero.isAlive() && !locked && transition.inside(hero.pos)) {
                        SmallGrassMiniLevel.super.activateTransition(hero, transition);
                    }
                }
            });
        });
        return false;
    }


    @Override
    public void playLevelMusic(){
        if (!SnDBGM.playLevelMusic()) Music.INSTANCE.playTracks(SEWER_TRACK_LIST, SEWER_TRACK_CHANCES, false);
    }

    @Override
    protected int standardRooms(boolean forceMax) {
        if (forceMax) return 2;
        return 2+ Random.chances(new float[]{1, 3, 1});
    }

    @Override
    protected int specialRooms(boolean forceMax) {
        if (forceMax) return 1;
        return 1+Random.chances(new float[]{1, 2});
    }

    public String tilesTex() {
        return Assets.Environment.TILES_MOSS;
    }

    public String waterTex() {
        return Assets.Environment.WATER_MOSS;
    }

    @Override
        protected ArrayList<Room> initRooms() {
            ArrayList<Room> initRooms = new ArrayList<>();

            // 苔藓分支第1层使用 MossEntranceRoom（从主线进入）
            // 第2层使用普通入口房间（从第1层进入）
            if (Dungeon.depth == 1) {
                initRooms.add(roomEntrance = new MossEntranceRoom());
            } else {
                initRooms.add(roomEntrance = EntranceRoom.createEntrance());
            }

            // 苔藓分支第2层使用 MossExitRoom（返回主线）
            if (Dungeon.depth == 2) {
                initRooms.add(roomExit = new MossExitRoom());
                // 第2层添加赐福卷轴房间
                initRooms.add(new BlessScrollRoom());
            } else {
                // 第1层正常生成出口
                initRooms.add(roomExit = ExitRoom.createExit());
            }

            // 标准房间
            int standards = standardRooms(false);
            for (int i = 0; i < standards; i++) {
                initRooms.add(StandardRoom.createRoom());
            }

            // 特殊房间
            int specials = specialRooms(false);
            SpecialRoom.initForFloor();
            for (int i = 0; i < specials; i++) {
                initRooms.add(SpecialRoom.createRoom());
            }

            return initRooms;
        }

    @Override
    protected void createMobs() {
        super.createMobs();

        // 苔藓分支第2层（跆拳洞穴）的小 Boss：哥布林骑手
        if (Dungeon.depth == 2) {
            for (Mob mob : mobs) if (mob instanceof GoblinRider) return;
            GoblinRider rider = new GoblinRider();
            int cell = riderCell(randomRespawnCell(rider), -1);
            if (cell != -1) {
                rider.pos = cell;
                mobs.add(rider);
            }
        }
    }

    // 建图时 Actor 还未登记本层的怪物，须直接核对本层的 mobs。
    private int riderCell(int preferred, int avoid) {
        int start = preferred < 0 ? 0 : preferred;
        for (int i = 0; i < length(); i++) {
            int cell = (start + i) % length();
            if (cell == avoid || !passable[cell] || solid[cell] || pit[cell]
                    || cell == entrance() || cell == exit() || findMob(cell) != null
                    || traps.get(cell) != null || plants.get(cell) != null) continue;
            Room r = room(cell);
            if (r instanceof StandardRoom && r != roomEntrance
                    && r.canPlaceCharacter(cellToPoint(cell), this)) return cell;
        }
        return -1;
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        // 只修复旧档中仍与别的怪物重叠的骑手，不改变其余怪物和随机序列。
        for (Mob rider : mobs) {
            if (!(rider instanceof GoblinRider)) continue;
            for (Mob other : mobs) {
                if (other != rider && other.pos == rider.pos) {
                    int cell = riderCell(rider.pos, Dungeon.hero == null ? -1 : Dungeon.hero.pos);
                    if (cell != -1) rider.pos = cell;
                    break;
                }
            }
        }
    }
}
