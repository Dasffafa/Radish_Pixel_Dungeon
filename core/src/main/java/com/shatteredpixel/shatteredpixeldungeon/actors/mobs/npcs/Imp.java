/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Golem;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PlateArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.UnstableSpellbook;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DwarfToken;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.journal.BossRoute;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.quest.AmbitiousImpRoom;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ImpSprite;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBossGuide;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndImp;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndQuest;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;
import java.util.ArrayList;
import java.util.Collection;

public class Imp extends NPC {

	{
		spriteClass = ImpSprite.class;

		properties.add(Property.IMMOVABLE);
	}

	private boolean seenBefore = false;

	@Override
	public Notes.Landmark landmark() {
		return Quest.isCompleted() && !Quest.pendingStatue ? null : Notes.Landmark.IMP;
	}

	@Override
	protected boolean act() {
		if (Dungeon.hero.buff(AscensionChallenge.class) != null){
			die(null);
			return true;
		}

		if (Quest.isCompleted() && !Quest.pendingStatue && Quest.reward != null){
			Dungeon.level.drop(Quest.reward, pos);
			throwItems();
			Quest.reward = null;
		}

		if (Quest.earnedShop()
				&& fieldOfView != null && !fieldOfView[Dungeon.hero.pos]){
			flee();
		} else if (!Quest.given && Dungeon.level.visited[pos]) {
			if (!seenBefore && Dungeon.level.heroFOV[pos]) {
				yell(Messages.get(this, "hey", Messages.titleCase(Dungeon.hero.name())));
				seenBefore = true;
			}
		} else {
			seenBefore = false;
		}

		return super.act();
	}

	@Override
	public int defenseSkill( Char enemy ) {
		return INFINITE_EVASION;
	}

	@Override
	public void damage( DamageInfo info ) {

	}

	@Override
	public boolean add( Buff buff ) {
		return false;
	}

	@Override
	public boolean reset() {
		return true;
	}

	@Override
	public boolean interact(Char c) {

		sprite.turnTo( pos, Dungeon.hero.pos );

		if (c != Dungeon.hero){
			return true;
		}

		if (Quest.pendingStatue) {
			Game.runOnRenderThread(() -> WndImp.chooseStatue(this));
			return true;
		}
		if (Quest.oldQuest) {
			if (Quest.given) {

				DwarfToken tokens = Dungeon.hero.belongings.getItem(DwarfToken.class);
				if (tokens != null && (tokens.quantity() >= 5 || (!Quest.alternative && tokens.quantity() >= 4))) {
					Game.runOnRenderThread(new Callback() {
						@Override
						public void call() {
							GameScene.show(new WndImp(Imp.this, tokens));
						}
					});
				} else {
					tell(Quest.alternative ?
							Messages.get(this, "monks_2", Messages.titleCase(Dungeon.hero.name()))
							: Messages.get(this, "golems_2", Messages.titleCase(Dungeon.hero.name())));
				}

			} else {
				tell(Messages.get(this, Quest.alternative ? "monks_1" : "golems_1"));
				Quest.given = true;
				Quest.completed = false;
			}
		} else {
			if (!Quest.given()){
				Game.runOnRenderThread(new Callback() {
					@Override
					public void call() {
						GameScene.show(new WndQuest(Imp.this, Messages.get(Imp.this, "quest_intro_1")) {
							@Override
							public void hide() {
								super.hide();

								Quest.given = true;
								Quest.completed = false;

								tell(Messages.get(Imp.this, "quest_intro_2"));
							}
						});
					}
				});
			} else if (!Quest.isCompleted()) {
				if (canGuide()) Game.runOnRenderThread(this::offerGuide);
				else tell(Messages.get(Imp.this, "quest_in_progress"));
			} else {
				if (Quest.score < 1000){
					tell(Messages.get(Imp.this, "quest_completed_bad"));
				} else if (Quest.score < 4000){
					tell(Messages.get(Imp.this, "quest_completed_good"));
				} else {
					tell(Messages.get(Imp.this, "quest_completed_great"));
				}
			}
		}

		return true;
	}

	public boolean canGuide() {
		return Quest.canReduceReward() && !BossRoute.options(20).isEmpty();
	}

	public void offerGuide() {
		WndBossGuide.offer(this, 20, null, Quest::reduceReward, () -> tell(Messages.get(this, "quest_in_progress")));
	}

	private void tell( String text ) {
		Game.runOnRenderThread(new Callback() {
			@Override
			public void call() {
				GameScene.show( new WndQuest( Imp.this, text ));
			}
		});
	}

	public void flee() {

		yell( Messages.get(this, "cya", Messages.titleCase(Dungeon.hero.name())) );

		destroy();
		sprite.die();
	}

	public static class Quest {

		private static boolean spawned;
		public static int entranceDepth;
		public static boolean pendingStatue;
		private static boolean impKilled;

		private static boolean oldQuest = false;
		private static boolean alternative;

		private static boolean given;
		private static boolean completed;
		public static Item reward;

		public static ArrayList<Item> rewardOptions = new ArrayList<>();
		public static int hazardFreebies;
		public static boolean mirrorUsed = false;
		private static int score;

		public static void reset() {
			spawned = false;
			entranceDepth = 0;
			impKilled = pendingStatue = oldQuest = alternative = false;
			rewardOptions.clear();
			given = false;
			completed = false;

			reward = null;
			hazardFreebies = 2;
			mirrorUsed = false;
			score = 0;
		}

		private static final String NODE        = "demon";

		private static final String SPAWNED     = "spawned";

		private static final String OLD_QUEST   = "old_quest";
		private static final String ALTERNATIVE = "alternative";
		private static final String REWARD      = "reward";

		private static final String GIVEN       = "given";
		private static final String COMPLETED   = "completed";

		private static final String HAZRD_FREEBIES = "hazard_freebies";
		private static final String SCORE       = "score";
		private static final String REWARD_OPTIONS = "reward_options";
		private static final String MIRROR_USED = "mirror_used";

		public static void storeInBundle( Bundle bundle ) {

			Bundle node = new Bundle();

			node.put( SPAWNED, spawned );

			if (spawned) {
				node.put( OLD_QUEST, oldQuest );
				node.put("entrance_depth", entranceDepth);
				node.put("pending_statue", pendingStatue);
				node.put("imp_killed", impKilled);
				node.put( ALTERNATIVE, alternative );

				node.put( GIVEN, given );
				node.put( COMPLETED, completed );
				node.put( REWARD, reward );

				node.put( HAZRD_FREEBIES, hazardFreebies );
				node.put( SCORE, score );
				node.put( REWARD_OPTIONS, rewardOptions );
				node.put( MIRROR_USED, mirrorUsed );
			}

			bundle.put( NODE, node );
		}

		public static void restoreFromBundle( Bundle bundle ) {

			reset();
			Bundle node = bundle.getBundle( NODE );
			if (node.isNull()) return;

			entranceDepth = node.getInt("entrance_depth");
			pendingStatue = node.getBoolean("pending_statue");
			impKilled = node.getBoolean("imp_killed");

			spawned = node.getBoolean( SPAWNED );
			if (spawned) {

				if (node.contains( OLD_QUEST )){
					oldQuest = node.getBoolean( OLD_QUEST );
				} else {
					oldQuest = true;
				}
				if (oldQuest){
					alternative	= node.getBoolean( ALTERNATIVE );
					score = 0;
					rewardOptions.clear();
					mirrorUsed = false;
				} else {
					alternative = false;
					hazardFreebies = node.getInt( HAZRD_FREEBIES );
					mirrorUsed = node.getBoolean( MIRROR_USED );
					score = node.getInt( SCORE );
					rewardOptions = new ArrayList<>((Collection<Item>) (Collection<?>) node.getCollection( REWARD_OPTIONS ));
				}

				reward = (Item)node.get( REWARD );

				given = node.getBoolean( GIVEN );
				completed = node.getBoolean( COMPLETED );
			}
		}

		// 只有已接委托才能进宝库。缺失任务记录时，只能用地图中唯一配对的返程楼梯恢复入口。
		public static void restoreVaultEntrance(Level level) throws Dungeon.IncompatibleSaveException {
			LevelTransition exit = null;
			for (LevelTransition t : level.transitions) {
				if (!t.linkId.startsWith("vault:main-")) continue;
				if (exit != null) throw new Dungeon.IncompatibleSaveException("Ambiguous vault entrance");
				exit = t;
			}
			if (!(level instanceof VaultLevel) || exit == null || exit.type != LevelTransition.Type.BRANCH_ENTRANCE
					|| exit.direction != LevelTransition.Direction.UP || !Branches.MAIN.equals(exit.destBranch)
					|| exit.destDepth < Dungeon.layout.at(17) || exit.destDepth >= Dungeon.layout.at(20)
					|| !("vault:main-" + exit.destDepth).equals(exit.linkId)
					|| !Dungeon.levelHasBeenGenerated(exit.destDepth, Branches.MAIN)
					|| (entranceDepth != 0 && entranceDepth != exit.destDepth) || oldQuest || (spawned && !given)) {
				throw new Dungeon.IncompatibleSaveException("Invalid vault entrance");
			}
			entranceDepth = exit.destDepth;
			spawned = given = true;
		}

		public static ArrayList<Room> spawn( ArrayList<Room> rooms ) {
			if (spawned && !oldQuest && !completed && entranceDepth == Dungeon.depth && Branches.MAIN.equals(Dungeon.branchId)) {
				rooms.add(new AmbitiousImpRoom());
			} else if (!spawned && Branches.MAIN.equals(Dungeon.branchId)
					&& Dungeon.depth >= Dungeon.layout.at(17) && Dungeon.depth < Dungeon.layout.at(20)
					&& Random.Int(Dungeon.layout.at(20) - Dungeon.depth) == 0) {

				entranceDepth = Dungeon.depth;
				rooms.add(new AmbitiousImpRoom());
				spawned = true;

				oldQuest = false;
				reward = null;
				score = 0;

				given = false;
				mirrorUsed = false;

				rewardOptions.clear();
				Item artif = Generator.randomArtifact();

				if (artif != null){
					((Artifact)artif.identify(false)).transferUpgrade(5);
				} else {
					artif = Generator.random(Generator.Category.RING);

					artif.level(Random.IntRange(2, 4));
				}
				rewardOptions.add(artif);

				Item ring;
				do {
					ring = Generator.random(Generator.Category.RING);
				} while (ring.getClass() == artif.getClass());

				ring.level(Random.IntRange(2, 4));
				rewardOptions.add(ring);

				if (Random.Int(2) == 0) {
					addReward(((Weapon)Generator.random(Generator.Category.WEP_T5)).enchant().identify(false), Random.IntRange(2, 4));
					addReward(((Weapon)Generator.random(Generator.Category.MIS_T4)).enchant().identify(false), Random.IntRange(3, 5));
				} else {
					addReward(((Weapon)Generator.random(Generator.Category.MIS_T5)).enchant().identify(false), Random.IntRange(2, 4));
					addReward(((Weapon)Generator.random(Generator.Category.WEP_T4)).enchant().identify(false), Random.IntRange(3, 5));
				}
				addReward(new PlateArmor().inscribe().identify(false), Random.IntRange(2, 4));
				Wand w = (Wand) Generator.random(Generator.Category.WAND);
				w.identify(false).level(Random.IntRange(2, 4));
				w.curCharges = w.maxCharges;
				rewardOptions.add(w);

				for (Item i : rewardOptions){
					i.cursed = false;
				}
			}

			return rooms;
		}

		private static boolean canReduceReward() {
			if (!spawned || oldQuest || !given || completed || entranceDepth != Dungeon.depth
					|| !Branches.MAIN.equals(Dungeon.branchId) || Dungeon.levelHasBeenGenerated(1, Branches.VAULT)
					|| rewardOptions.size() != 6) return false;
			for (Item item : rewardOptions) if (item == null || item.level() <= 0) return false;
			return true;
		}

		private static boolean reduceReward() {
			if (!canReduceReward()) return false;
			// 神器不是普通的等级数值。用同种神器从零重放升级，恢复相应的沙袋、容量和外观，不再抽取奖励。
			Item first = rewardOptions.get(0);
			if (first instanceof Artifact) {
				Random.pushGenerator(Dungeon.seedForDepth(1, Branches.VAULT));
				try {
					Item reduced = Reflection.newInstance(first.getClass());
					if (reduced == null) return false;
					reduced.identify(false).upgrade(first.level() - 1);
					if (reduced instanceof UnstableSpellbook) {
						((UnstableSpellbook) reduced).keepIndex((UnstableSpellbook) first);
					}
					rewardOptions.set(0, reduced);
				} finally {
					Random.popGenerator();
				}
			}
			for (Item item : rewardOptions) {
				if (!(item instanceof Artifact)) item.level(item.level() - 1);
			}
			return true;
		}

		private static void addReward(Item item, int level) {
			item.level(level);
			rewardOptions.add(item);
		}

		public static boolean given(){
			return given;
		}

		public static boolean isOld(){
			return oldQuest;
		}

		public static void process( Mob mob ) {
			if (spawned && oldQuest && given && !completed && Dungeon.depth != Dungeon.layout.at(20)) {
				if ((alternative && mob instanceof Monk) ||
					(!alternative && mob instanceof Golem)) {

					Dungeon.level.drop( new DwarfToken(), mob.pos ).sprite.drop();
				}
			}
		}

		public static void complete() {
			if (!oldQuest || completed) return;
			reward = null;
			completed = true;

			Statistics.questScores[3] = 4000;
			Notes.remove( Notes.Landmark.IMP );
		}

		public static boolean resolveStatue(boolean kill) {
			if (!pendingStatue || !completed || oldQuest || !Branches.MAIN.equals(Dungeon.branchId)
					|| entranceDepth != Dungeon.depth) return false;
			pendingStatue = false;
			impKilled = kill;
			if (kill) reward = null;
			Notes.remove(Notes.Landmark.IMP);
			return true;
		}

		public static void complete( int score ){
			if (!spawned || oldQuest || !given || completed) return;
			completed = true;
			pendingStatue = score == 4000;

			Imp.Quest.score = score;
			Statistics.questScores[3] += score;
			if (!pendingStatue) Notes.remove( Notes.Landmark.IMP );
		}

		public static boolean isCompleted() {
			return spawned && completed;
		}

		public static boolean earnedShop() {
			return completed && !impKilled && !pendingStatue && (oldQuest || score >= 1000);
		}
	}
}
