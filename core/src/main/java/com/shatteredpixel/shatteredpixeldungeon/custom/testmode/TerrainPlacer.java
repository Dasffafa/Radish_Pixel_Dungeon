package com.shatteredpixel.shatteredpixeldungeon.custom.testmode;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.custom.messages.M;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.Arrays;

public class TerrainPlacer extends TestItem {
    {
        image = ItemSpriteSheet.PICKAXE;
        defaultAction = AC_PLACE;
    }

    public int chosen;
    private static final String AC_PLACE = "place";
    private static final String AC_SET = "set";

    @Override
    public ArrayList<String> actions(Hero hero) {
        ArrayList<String> actions = super.actions(hero);
        actions.add(AC_PLACE);
        actions.add(AC_SET);
        return actions;
    }

    @Override
    public void execute(Hero hero, String action) {
        super.execute(hero, action);
        if (action.equals(AC_PLACE)) {
            GameScene.selectCell(new CellSelector.Listener() {
                @Override
                public void onSelect(final Integer cell) {
                    if (cell != null && available(chosen)) {
                        // 地图最外一圈必须一直是墙：视野、寻路这些「看周围 8 格」的代码都默认没有角色会站在最外一圈上，
                        // 把它改成能走的地形再走上去就会数组越界
                        if (!Dungeon.level.insideMap(cell)) {
                            GLog.w(M.L(TrapPlacer.class, "invalid_tile"));
                        } else {
                            Level.set(cell,chosen);
                            GameScene.updateMap(cell);
                        }
                    }
                    curUser.next();
                }
                @Override
                public String prompt() {
                    return M.L(TerrainPlacer.class, "target", tileLabel(chosen));
                }
            });
        }

        if (action.equals(AC_SET)) {
            GameScene.show(new SettingsWindow());
        }
    }

    private boolean available(int terrain) {
        return terrain >= 0 && terrain < X.size() && X.get(terrain) >= 0;
    }

    private String tileLabel(int terrain) {
        switch (terrain) {
            case Terrain.SECRET_DOOR: return M.L(this, "secret");
            case Terrain.FURROWED_GRASS: return M.L(this, "furrowed");
            default: return Dungeon.level.tileName(terrain);
        }
    }

    @Override
    public String desc() {
        if (Dungeon.level == null) return super.desc();
        return super.desc() + "\n\n" + M.L(this, "current", tileLabel(chosen));
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put("chosen", chosen);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        int saved = bundle.getInt("chosen");
        chosen = available(saved) ? saved : Terrain.CHASM;
    }

    private class SettingsWindow extends Window {
        private final RenderedTextBlock selection = PixelScene.renderTextBlock(8);
        private int labelY;

        SettingsWindow() {
            int count = 0;
            for (int i = 0; i < X.size(); i++) {
                if (!available(i)) continue;
                final int terrain = i;
                IconButton button = new IconButton() {
                    @Override
                    public void onClick() {
                        chosen = terrain;
                        refreshSelection();
                    }
                };
                int size = DungeonTilemap.SIZE;
                if (terrain == Terrain.WATER) {
                    button.icon(new Image(Dungeon.level.waterTex(), 0, 0, size, size));
                } else {
                    int tile = X.get(terrain);
                    button.icon(new Image(Dungeon.level.tilesTex(), tile % 16 * size, tile / 16 * size, size, size));
                }
                button.setRect(count % 6 * 18 + 2, count / 6 * 18 + 2, 16, 16);
                add(button);
                count++;
            }
            labelY = ((count + 5) / 6) * 18 + 4;
            add(selection);
            refreshSelection();
        }

        private void refreshSelection() {
            selection.text(tileLabel(chosen), 106);
            selection.setPos((110 - selection.width()) / 2, labelY);
            resize(110, labelY + (int)selection.height() + 2);
        }
    }

    private final ArrayList<Integer> X = new ArrayList<>(Arrays.asList(DungeonTileSheet.CHASM,DungeonTileSheet.FLOOR,DungeonTileSheet.GRASS,DungeonTileSheet.EMPTY_WELL,
            DungeonTileSheet.FLAT_WALL,DungeonTileSheet.FLAT_DOOR,DungeonTileSheet.FLAT_DOOR_OPEN,DungeonTileSheet.ENTRANCE,DungeonTileSheet.EXIT,
            DungeonTileSheet.EMBERS,DungeonTileSheet.FLAT_DOOR_LOCKED,DungeonTileSheet.PEDESTAL,DungeonTileSheet.FLAT_WALL_DECO,DungeonTileSheet.FLAT_BARRICADE,
            DungeonTileSheet.FLOOR_SP,DungeonTileSheet.FLAT_HIGH_GRASS,DungeonTileSheet.FLAT_DOOR,-1,-1,-1,DungeonTileSheet.FLOOR_DECO,DungeonTileSheet.LOCKED_EXIT,
            DungeonTileSheet.UNLOCKED_EXIT,-1,DungeonTileSheet.WELL,DungeonTileSheet.FLAT_STATUE,DungeonTileSheet.FLAT_STATUE_SP,
            DungeonTileSheet.FLAT_BOOKSHELF,DungeonTileSheet.FLAT_ALCHEMY_POT,DungeonTileSheet.WATER,DungeonTileSheet.FLAT_FURROWED_GRASS,DungeonTileSheet.FLAT_DOOR_CRYSTAL));
}
