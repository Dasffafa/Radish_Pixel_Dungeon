package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.gltextures.AtlasFrame;
import com.watabou.gltextures.RuntimeAtlasRegistry;
import com.watabou.noosa.Game;

// 支路中的一次性机关。只有选项成功结算后才移除，关闭窗口或背包已满不消耗回合。
public abstract class RoomDevice extends NPC {

	{
		properties.add(Property.IMMOVABLE);
		properties.add(Property.INORGANIC);
	}

	protected abstract String[] choices();
	protected abstract float select(Hero hero, int index);

	protected final float take(Hero hero, Item item) {
		if (item.doPickUpInstantly(hero, pos)) return TICK;
		GLog.n(Messages.get(Hero.class, "you_cant_have", item.name()));
		return 0;
	}

	protected final boolean available(Hero hero) {
		return hero == Dungeon.hero && hero.isAlive() && Dungeon.level.mobs.contains(this) && canInteract(hero);
	}

	@Override
	public boolean interact(Char c) {
		if (c instanceof Hero) {
			Hero hero = (Hero)c;
			Game.runOnRenderThread(() -> {
				if (!available(hero)) return;
				String[] labels = choices();
				GameScene.show(new WndOptions(sprite(), Messages.titleCase(name()), description(), labels) {
					@Override
					protected void onSelect(int index) {
						if (index < 0 || index >= labels.length - 1 || !available(hero)) return;
						float cost = RoomDevice.this.select(hero, index);
						if (cost > 0) finish(hero, cost);
					}
				});
			});
		}
		return false;
	}

	protected final void finish(Hero hero, float cost) {
		destroy();
		sprite.killAndErase();
		hero.spendAndNext(cost);
	}

	@Override public boolean add(Buff buff) { return false; }
	@Override public boolean reset() { return true; }
	@Override public int defenseSkill(Char enemy) { return INFINITE_EVASION; }

	public abstract static class DeviceSprite extends MobSprite {
		protected DeviceSprite(String image) {
			AtlasFrame gate = RuntimeAtlasRegistry.get(ItemSpriteSheet.ATLAS).frame(image);
			texture = gate.texture;
			idle = new Animation(1, false);
			idle.frames(gate.uv);
			run = idle.clone();
			attack = idle.clone();
			die = idle.clone();
			play(idle);
		}
	}
}
