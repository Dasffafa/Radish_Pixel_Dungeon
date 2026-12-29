package com.shatteredpixel.shatteredpixeldungeon.items.quest;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.KingAltars;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.TargetHealthIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

public class RatKingsGift extends Item {

	private static final String AC_CAST = "CAST";
	private int uses = 3;

	{
		image = ItemSpriteSheet.RAT_KINGS_GIFT;
		unique = true;
		defaultAction = AC_CAST;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> result = new ArrayList<>();
		result.add(AC_CAST);
		return result;
	}

	private boolean available(Hero hero) {
		return uses > 0 && hero == Dungeon.hero && hero.isAlive() && hero.belongings.backpack.contains(this)
				&& Dungeon.level.getClass() == CityBossLevel.class && Dungeon.level.locked
				&& Dungeon.level.blobs.containsKey(KingAltars.class);
	}

	@Override
	public void execute(Hero hero, String action) {
		if (!AC_CAST.equals(action) || !executeItemAction(hero, action)) return;
		if (!available(hero)) {
			GLog.w(Messages.get(this, "inactive"));
			return;
		}
		GameScene.show(new WndOptions(new ItemSprite(this), name(), Messages.get(this, "choose", uses),
				Messages.get(this, "pair"), Messages.get(this, "friend")) {
			@Override
			protected void onSelect(int index) {
				if ((index == 0 || index == 1) && available(hero)) {
					GameScene.selectCell(new Selection(hero, index == 1));
				}
			}
		});
	}

	private class Selection extends CellSelector.Listener {
		private final Hero hero;
		private final boolean friendly;
		private Mob first;
		private TargetedCell marker;
		private boolean done;
		private boolean warned;

		Selection(Hero hero, boolean friendly) {
			this.hero = hero;
			this.friendly = friendly;
		}

		private Mob target(int cell) {
			Char ch = Actor.findChar(cell);
			return ch instanceof Mob && KingAltars.canRatify((Mob) ch) ? (Mob) ch : null;
		}

		@Override
		public String prompt() {
			return Messages.get(RatKingsGift.this, friendly ? "ally" : first == null ? "first" : "second");
		}

		@Override
		public boolean preview(int cell) {
			if (done || !available(hero)) return false;
			Mob choice = target(cell);
			if (choice == null || choice == first) {
				if (!warned) GLog.w(Messages.get(RatKingsGift.this, "invalid"));
				warned = true;
				return true;
			}
			warned = false;
			if (friendly || first != null) return false;
			first = choice;
			marker = new TargetedCell(cell, 0xFFDC58) {
				@Override
				public void update() {
					if (done) killAndErase();
					else visible = first.sprite != null && first.sprite.visible;
				}
			};
			GameScene.effect(marker);
			return true;
		}

		@Override
		public void onSelect(Integer cell) {
			if (done) return;
			done = true;
			if (marker != null) marker.killAndErase();
			if (cell == null || !available(hero)) return;
			Mob last = target(cell);
			// 第二次选择确认前不改动任何目标，也不预扣使用次数。
			boolean changed = friendly ? KingAltars.befriend(last) : KingAltars.ratifyPair(first, last);
			if (!changed) return;

			if (--uses == 0) detachAll(hero.belongings.backpack);
			updateQuickslot();
			TargetHealthIndicator.instance.target(null);
			Sample.INSTANCE.play(Assets.Sounds.PUFF);
			Invisibility.dispel(hero);
			hero.sprite.operate(cell);
			hero.spendAndNext(1f);
		}
	}

	public static void finishBattle() {
		for (RatKingsGift gift : Dungeon.hero.belongings.getAllItems(RatKingsGift.class)) {
			gift.detachAll(Dungeon.hero.belongings.backpack);
		}
	}

	@Override
	public boolean keptThroughLostInventory() {
		// 复活重建王座厅后仍可用余下的次数，战斗结束时也要能从遗失背包中收回。
		return true;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public String status() {
		return Integer.toString(uses);
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", uses);
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("uses", uses);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains("uses")) uses = bundle.getInt("uses");
	}
}
