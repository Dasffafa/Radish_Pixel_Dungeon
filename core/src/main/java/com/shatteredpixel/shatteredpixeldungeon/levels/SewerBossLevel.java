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

package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.effects.SnDBGM;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.Bones;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.BigSnake_Zikk;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.builders.Builder;
import com.shatteredpixel.shatteredpixeldungeon.levels.builders.FigureEightBuilder;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.SewerPainter;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.RatKingRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.sewerboss.GooBossRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.sewerboss.SewerBossEntranceRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.sewerboss.SewerBossExitRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StandardRoom;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Arrays;

public class SewerBossLevel extends SewerLevel {

	{
		color1 = 0x48763c;
		color2 = 0x59994a;
	}
	
	public Mob sewerBoss() {
		// 经典档仍在房间绘制时消耗原来的随机数。
		if (Dungeon.layout == FloorLayout.CLASSIC && (Statistics.bigsnake_zikk || Random.Float() < 0.32f)) {
			Statistics.bigsnake_zikk = true;
			return new BigSnake_Zikk();
		}
		return new Goo();
	}

	public static class Serpent extends SewerBossLevel {
		@Override
		public Mob sewerBoss() {
			Statistics.bigsnake_zikk = true;
			return new BigSnake_Zikk();
		}
	}

	public static class Crocodile extends SewerBossLevel {
		private volatile CrocodileAmbush ambush;
		private int[] lair;

		// 柱廊房的外围也有水，只在中央巢穴内落脚才开战。
		public void preparePool(GooBossRoom.GooNest nest) {
			int[] cells = new int[nest.tileW * nest.tileH];
			int count = 0;
			for (int y = 0; y < nest.tileH; y++) {
				for (int x = 0; x < nest.tileW; x++) {
					if ((x == 0 || x == nest.tileW - 1) && (y == 0 || y == nest.tileH - 1)) continue;
					int cell = nest.tileX + x + (nest.tileY + y) * width();
					if (map[cell] == Terrain.WATER) cells[count++] = cell;
				}
			}
			lair = Arrays.copyOf(cells, count);
		}

		@Override
		public void occupyCell(Char ch) {
			super.occupyCell(ch);
			if (lair == null || this != Dungeon.level || ch != Dungeon.hero || ch.flying || !ch.isAlive()) return;
			boolean onNest = false;
			boolean dry = true;
			for (int cell : lair) {
				if (ch.pos == cell) onNest = true;
				if (water[cell]) dry = false;
			}
			// 全部抽干时仍允许从原池底触发，避免这一层再也拿不到钥匙。
			if ((water[ch.pos] && room(ch.pos) instanceof GooBossRoom) || (onNest && dry)) {
				lair = null;
				ambush = CrocodileAmbush.opening(ch.pos);
				ambush.crocodile.startAmbush(ch);
			}
		}

		public boolean waitingForSurface() {
			CrocodileAmbush dive = ambush;
			return dive != null && dive.isOpening();
		}

		public boolean warningActive() {
			CrocodileAmbush dive = ambush;
			return dive != null && dive.warningActive();
		}

		public boolean aboutToSurface() {
			CrocodileAmbush dive = ambush;
			return dive != null && dive.turns == 2;
		}

		public boolean consumeWarningInput() {
			CrocodileAmbush dive = ambush;
			return dive != null && dive.consumeInput();
		}

		@Override
		public Mob sewerBoss() {
			return new SewerCrocodile();
		}

		// 血条仍跟踪水下首领，地图占格、自动选敌和范围效果只看当前在场的生物。
		public synchronized boolean hasBoss(Mob boss) {
			return mobs.contains(boss) || ambush != null && ambush.crocodile == boss;
		}

		@Override
		public synchronized ArrayList<Item> getItemsToPreserveFromSealedResurrect() {
			ArrayList<Item> items = super.getItemsToPreserveFromSealedResurrect();
			if (ambush != null && !mobs.contains(ambush.crocodile)) {
				preserveMobItems(ambush.crocodile, items);
			}
			return items;
		}

		public synchronized boolean beginDive(SewerCrocodile boss, Char prey, boolean reactive) {
			if (ambush != null || !mobs.contains(boss)) return false;
			ambush = CrocodileAmbush.begin(this, boss, prey, reactive);
			if (ambush == null) return false;
			mobs.remove(boss);
			return true;
		}

		public boolean advanceDive(SewerCrocodile boss, Char prey, boolean force) {
			CrocodileAmbush dive = ambush;
			return dive != null && dive.crocodile == boss && dive.advance(this, prey, force);
		}

		public synchronized void endDive(SewerCrocodile boss, boolean alive) {
			if (ambush != null && ambush.crocodile == boss) {
				boolean reveal = alive && ambush.isOpening();
				if (alive) mobs.add(boss);
				ambush = null;
				if (reveal) {
					// 首次伏击可能直接击倒英雄，不能等玩家下一次可操作时才切曲。
					Game.runOnRenderThread(() -> {
						if (Dungeon.level == this && locked && Game.scene() instanceof GameScene) DungeonMusic.update();
					});
				}
			}
		}

		public boolean dangerousWater(int cell) {
			CrocodileAmbush dive = ambush;
			return dive != null && dive.inWater(this, cell);
		}

		@Override
		public Actor addRespawner() {
			if (ambush != null) ambush.crocodile.resumeDive(ambush.isOpening());
			return null;
		}

		@Override
		public Group addVisuals() {
			super.addVisuals();
			visuals.add(new DiveBubbles());
			return visuals;
		}

		// 只标出潜伏所在的水格。开场第一步仍然静默，出水落点由伏击结算决定。
		private class DiveBubbles extends Group {
			private final Speck[] bubbles = new Speck[3];
			private float phase;

			DiveBubbles() {
				visible = false;
				for (int i = 0; i < bubbles.length; i++) {
					bubbles[i] = new Speck().image(Speck.BUBBLE);
					add(bubbles[i]);
				}
			}

			@Override
			public void update() {
				CrocodileAmbush dive = ambush;
				int cell = dive == null ? -1 : dive.crocodile.pos;
				visible = cell >= 0 && cell < length() && water[cell] && heroFOV[cell]
						&& (!dive.isOpening() || dive.warningActive());
				if (!visible) return;

				if (!Emitter.freezeEmitters) phase = (phase + Game.elapsed) % 1f;
				float x = (cell % width() + 0.5f) * DungeonTilemap.SIZE;
				float y = (cell / width() + 0.5f) * DungeonTilemap.SIZE;
				for (int i = 0; i < bubbles.length; i++) {
					Speck bubble = bubbles[i];
					float t = (phase + i / (float) bubbles.length) % 1f;
					bubble.scale.set(0.55f + 0.4f * t);
					bubble.x = x - bubble.origin.x + (i - 1) * 4;
					bubble.y = y - bubble.origin.y + 5 - t * 10;
					bubble.alpha(Math.min(1f, 6 * Math.min(t, 1 - t)));
				}
			}
		}

		@Override
		public Group addWallVisuals() {
			// 此时场景的生物图层已经建好，水下状态结算需要可用的精灵。
			if (ambush != null) {
				GameScene.addSprite(ambush.crocodile);
				ambush.crocodile.sprite.visible = false;
			}
			return super.addWallVisuals();
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			if (lair != null) bundle.put("lair", lair);
			if (ambush != null) bundle.put("ambush", ambush);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			// 旧版本已放置过本体，缺字段的楼层不重开战斗。
			lair = bundle.contains("lair") ? bundle.getIntArray("lair") : null;
			ambush = (CrocodileAmbush) bundle.get("ambush");
		}
	}

	@Override
	public void playLevelMusic() {
        if (SnDBGM.playLevelMusic()) return;
		boolean waiting = this instanceof Crocodile && ((Crocodile) this).waitingForSurface();
		if (locked && !waiting) {
			Music.INSTANCE.play(Assets.Music.SEWERS_BOSS, true);
			return;
		}

		boolean bossAlive = waiting || (this instanceof Crocodile && ((Crocodile) this).lair != null);
		for (Mob m : mobs){
			if (m instanceof Goo || m instanceof BigSnake_Zikk || m instanceof SewerCrocodile) {
				bossAlive = true;
				break;
			}
		}

		if (bossAlive){
			Music.INSTANCE.end();
		} else {
			Music.INSTANCE.playTracks(SewerLevel.SEWER_TRACK_LIST, SewerLevel.SEWER_TRACK_CHANCES, false);
		}

	}

	@Override
	protected ArrayList<Room> initRooms() {
		ArrayList<Room> initRooms = new ArrayList<>();
		
		initRooms.add( roomEntrance = new SewerBossEntranceRoom() );
		initRooms.add( roomExit = new SewerBossExitRoom() );
		
		int standards = standardRooms(true);
		for (int i = 0; i < standards; i++) {
			StandardRoom s = StandardRoom.createRoom();
			//force to normal size
			s.setSizeCat(0, 0);
			initRooms.add(s);
		}
		
		GooBossRoom gooRoom = GooBossRoom.randomGooRoom();
		initRooms.add(gooRoom);
		((FigureEightBuilder)builder).setLandmarkRoom(gooRoom);
		initRooms.add(new RatKingRoom());
		return initRooms;
	}
	
	@Override
	protected int standardRooms(boolean forceMax) {
		if (forceMax) return 3;
		//2 to 3, average 2.5
		return 2+Random.chances(new float[]{1, 1});
	}
	
	protected Builder builder(){
		return new FigureEightBuilder()
				.setLoopShape( 2 , Random.Float(0.3f, 0.8f), 0f)
				.setPathLength(1f, new float[]{1})
				.setTunnelLength(new float[]{1, 2}, new float[]{1});
	}
	
	@Override
	protected Painter painter() {
		return new SewerPainter()
				.setWater(0.50f, 5)
				.setGrass(0.20f, 4)
				.setTraps(nTraps(), trapClasses(), trapChances());
	}
	
	protected int nTraps() {
		return 0;
	}

	@Override
	protected void createMobs() {
	}
	
	public Actor addRespawner() {
		return null;
	}
	
	@Override
	protected void createItems() {
		Random.pushGenerator(Random.Long());
			ArrayList<Item> bonesItems = Bones.get();
			if (bonesItems != null) {
				int pos;
				do {
					pos = pointToCell(roomEntrance.random());
				} while (pos == entrance() || solid[pos]);
				for (Item i : bonesItems) {
					drop(i, pos).setHauntedIfCursed().type = Heap.Type.REMAINS;
				}
			}
		Random.popGenerator();
	}

	@Override
	public int randomRespawnCell( Char ch ) {
		ArrayList<Integer> candidates = new ArrayList<>();
		for (Point p : roomEntrance.getPoints()){
			int cell = pointToCell(p);
			if (passable[cell]
					&& roomEntrance.inside(p)
					&& Actor.findChar(cell) == null
					&& (!Char.hasProp(ch, Char.Property.LARGE) || openSpace[cell])){
				candidates.add(cell);
			}
		}

		if (candidates.isEmpty()){
			return -1;
		} else {
			return Random.element(candidates);
		}
	}

	
	public void seal() {
		if (!locked) {

			super.seal();

			Statistics.qualifiedForBossChallengeBadge = true;

			set( entrance(), Terrain.WATER );
			GameScene.updateMap( entrance() );
			GameScene.ripple( entrance() );

			if (this instanceof Crocodile && ((Crocodile) this).waitingForSurface()) return;
			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					DungeonMusic.refresh();
				}
			});
		}
	}
	
	public void unseal() {
		if (locked) {

			super.unseal();

			set( entrance(), Terrain.ENTRANCE );
			GameScene.updateMap( entrance() );

			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					DungeonMusic.fadeOriginal(5f, new Callback() {
						@Override
						public void call() {
							Music.INSTANCE.end();
						}
					});
				}
			});
		}
	}
	
	@Override
	public Group addVisuals() {
		super.addVisuals();
		if (map[exit()-1] != Terrain.WALL_DECO) visuals.add(new PrisonLevel.Torch(exit()-1));
		if (map[exit()+1] != Terrain.WALL_DECO) visuals.add(new PrisonLevel.Torch(exit()+1));
		return visuals;
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		roomExit = roomEntrance;
	}
}
