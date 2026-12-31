package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;

// 支路机关。默认在选项成功结算后移除，关闭窗口或背包已满不消耗回合。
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

	// 持续生效的机关自行保留状态，耗时不受英雄攻速影响。
	public abstract static class Mechanism extends RoomDevice {
		{ actPriority = HERO_PRIO + 1; }

		@Override public boolean isInvulnerable(Class effect) { return true; }

		protected abstract float operate(Hero hero, int index);

		// 优先回到标记处，受阻时只在本房相邻地面找空格。不触发机关，也不挪走占位者。
		protected final int safeLanding(Hero hero, int mark) {
			if (!(Dungeon.level instanceof RegularLevel) || Dungeon.level.locked) return -1;
			RegularLevel level = (RegularLevel) Dungeon.level;
			if (!level.insideMap(mark)) return -1;
			Room room = level.room(pos);
			if (room == null || room != level.room(mark)) return -1;
			for (int i = -1; i < PathFinder.NEIGHBOURS8.length; i++) {
				int cell = i < 0 ? mark : mark + PathFinder.NEIGHBOURS8[i];
				if (!level.insideMap(cell) || !level.passable[cell] || level.avoid[cell] || level.solid[cell]
						|| level.pit[cell] || level.heaps.get(cell) != null || level.traps.get(cell) != null
						|| level.plants.get(cell) != null || Actor.findChar(cell) != null
						|| Char.hasProp(hero, Property.LARGE) && !level.openSpace[cell]
						|| !room.inside(level.cellToPoint(cell))) continue;
				boolean covered = false;
				for (Blob blob : level.blobs.values()) {
					if (blob.volume > 0 && blob.cur[cell] > 0) {
						covered = true;
						break;
					}
				}
				if (!covered && ScrollOfTeleportation.canReachLocation(hero, cell)) return cell;
			}
			return -1;
		}

		protected final void alarm(int cell) {
			for (Mob mob : Dungeon.level.mobs) {
				if (mob.alignment == Alignment.ENEMY && Dungeon.level.distance(cell, mob.pos) <= 8) mob.beckon(cell);
			}
			if (Dungeon.level.heroFOV[cell]) Sample.INSTANCE.play(Assets.Sounds.ALERT);
		}

		@Override
		protected final float select(Hero hero, int index) {
			float cost = operate(hero, index);
			if (cost > 0) hero.spendAndNextConstant(cost);
			return 0;
		}
	}

	public abstract static class DeviceSprite extends MobSprite {
		// 顺序对应 room_devices.png，从左到右，每行八个 16×16 的机关。
		protected enum Icon {
			SLUICE, FEEDER, WATER_VALVE, FLOOD_GATE, ROLL_BELL, LOST_PROPERTY, SEARCHLIGHT, ECHO_STONE,
			VEIN, ORE_CART, TURNOUT, VENT_WHEEL, LODESTONE, DISCONNECT, ARCHIVE, PRESS,
			SLAG, CLOCK, ALTAR, SIGN, TABLET, BRAZIER, CORD
		}

		protected DeviceSprite(Icon icon) {
			texture(Assets.Sprites.ROOM_DEVICES);
			idle = new Animation(1, false);
			idle.frames(new TextureFilm(texture, 16, 16), icon.ordinal());
			run = idle.clone();
			attack = idle.clone();
			die = idle.clone();
			play(idle);
		}
	}
}
