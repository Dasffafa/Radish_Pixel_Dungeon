package com.shatteredpixel.shatteredpixeldungeon.items.quest;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import java.util.ArrayList;

public class BookshelfBlock extends Item {

	private static final String AC_PLACE = "PLACE";

	{
		image = ItemSpriteSheet.BOOKSHELF_BLOCK;
		stackable = true;
		unique = true;
	}

	@Override
	public String defaultAction() {
		return Dungeon.level instanceof TrollGodLevel && Dungeon.level.map[Dungeon.level.exit()] != Terrain.EXIT
				? AC_PLACE : null;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> result = super.actions(hero);
		result.remove(AC_THROW);
		if (defaultAction() != null) result.add(AC_PLACE);
		return result;
	}

	private boolean canPlace(Hero hero, TrollGodLevel arena) {
		return arena == Dungeon.level && hero == Dungeon.hero && hero.isAlive()
				&& hero.belongings.backpack.contains(this) && quantity() > 0
				&& defaultAction() != null;
	}

	@Override
	public void execute(Hero hero, String action) {
		if (!executeItemAction(hero, action) || !AC_PLACE.equals(action)) return;
		if (!(Dungeon.level instanceof TrollGodLevel)) return;
		TrollGodLevel arena = (TrollGodLevel) Dungeon.level;
		if (!canPlace(hero, arena)) return;
		GameScene.selectCell(new CellSelector.Listener() {
			@Override public String prompt() {
				return Messages.get(BookshelfBlock.this, "prompt", quantity());
			}

			@Override public boolean preview(int cell) {
				if (!canPlace(hero, arena) || cell == hero.pos) return false;
				if (arena.placeShelf(cell)) {
					detach(hero.belongings.backpack);
					updateQuickslot();
				} else {
					GLog.w(Messages.get(BookshelfBlock.this, "cannot"));
				}
				// 连续摆放不花回合，点英雄或返回即退出。
				return canPlace(hero, arena);
			}

			@Override public void onSelect(Integer cell) {
			}
		});
	}

	@Override public boolean isUpgradable() { return false; }
	@Override public boolean isIdentified() { return true; }
}
