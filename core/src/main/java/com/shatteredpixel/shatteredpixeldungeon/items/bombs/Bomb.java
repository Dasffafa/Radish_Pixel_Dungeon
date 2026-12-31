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

package com.shatteredpixel.shatteredpixeldungeon.items.bombs;

import com.shatteredpixel.shatteredpixeldungeon.events.ItemUseEvent;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.custom.utils.RangeMap;
import com.shatteredpixel.shatteredpixeldungeon.levels.ConvictLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.RainbowParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.AlchemyMaterial;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.LawFragment;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.MetalShard;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;

public class Bomb extends Item {
	
	{
		image = ItemSpriteSheet.BOMB;

		defaultAction = AC_LIGHTTHROW;
		usesTargeting = true;

		stackable = true;
	}

	public Fuse fuse;

	private boolean lightingFuse;
	// 仅标记爆炸陷阱卡当场引爆的这颗炸弹，殉爆和普通陷阱不继承。
	public boolean fromJokerCard;
	// 预热炸弹仅在原地爆炸时创建载荷，不与堆里的普通炸弹共享保护。
	public boolean fromPrimedBomb;

	// 新环境随预热弹一起行动；已有环境保留原刻度，调用方只补结算这次的爆区。
	protected <T extends Blob> T seedEffect(int cell, int amount, Class<T> type) {
		Blob existing = Dungeon.level.blobs.get(type);
		boolean empty = existing == null || (existing.volume == 0 && !existing.isEvolving());
		T gas = Blob.seed(cell, amount, type);
		GameScene.add(gas);
		if (fromPrimedBomb && empty) gas.timeToNow();
		return gas;
	}
	private boolean ownBlast;
	private boolean thrownBlast;
	private float expiresAt;

	public static final String AC_LIGHTTHROW = "LIGHTTHROW";
	public static final String AC_ENHANCE = "ENHANCE";

	void setStrength(int strength) {
		level(strength);
		levelKnown = true;
	}

	void makeTemporary() {
		expiresAt = Statistics.duration + Actor.now() + 5f;
		stackable = false;
		bones = false;
	}

	public boolean temporary() {
		return expiresAt > 0;
	}

	public boolean expired() {
		return temporary() && Statistics.duration + Actor.now() >= expiresAt;
	}

	@Override
	public Item split(int amount) {
		Bomb copy = (Bomb) super.split(amount);
		if (copy != null) copy.lightingFuse = lightingFuse;
		return copy;
	}

	@Override
	public boolean isSimilar(Item item) {
		return super.isSimilar(item) && fuse == ((Bomb) item).fuse && level() == item.level()
				&& !temporary() && !((Bomb) item).temporary();
	}
	
	public boolean explodesDestructively(){
		return true;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions( hero );
		if (temporary()) actions.clear();
		actions.add(AC_LIGHTTHROW);
		if (GrenadierBombs.canEnhance(hero, this)) actions.add(AC_ENHANCE);
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {

		if (expired() || (temporary() && !AC_LIGHTTHROW.equals(action))) return;
		if (AC_ENHANCE.equals(action) && GrenadierBombs.canEnhance(hero, this)) {
			GrenadierBombs.chooseReagent(hero, this);
			return;
		}
		if (action.equals(AC_LIGHTTHROW)) {
			lightingFuse = true;
			action = AC_THROW;
		} else
			lightingFuse = false;

		super.execute(hero, action);
	}

	@Override
	public void cast(Hero user, int dst) {
		if (lightingFuse && GrenadierBombs.active(user)) {
			int cell = throwPos(user, dst);
			int moved = GrenadierBombs.pushBeforeThrow(user, cell);
			if (moved != cell) dst = moved;
		}
		super.cast(user, dst);
	}

	@Override
	public float castDelay(Char user, int dst) {
		if (user instanceof Hero && ((Hero) user).pointsInTalent(Talent.URGENT_DEMOLITION) >= 3) return 0f;
		return super.castDelay(user, dst);
	}

	protected Fuse createFuse(){
		return new Fuse();
	}

	@Override
	protected void onThrow( int cell ) {
		boolean lit = lightingFuse;
		lightingFuse = false;
		if (lit && !Dungeon.level.pit[cell]) ItemUseEvent.consumed(curUser, this);
		if (!Dungeon.level.pit[cell] && lit && GrenadierBombs.active(curUser)) {
			onGrenadierThrow(curUser, cell);
			return;
		}
		if (!Dungeon.level.pit[ cell ] && lit) {
			Actor.addDelayed(fuse = createFuse().ignite(this), 2);
		}
		super.onThrow( cell );
	}

	@Override
	public boolean doPickUp(Hero hero, int pos) {
		if (expired()) return true;
		if (fuse != null) {
			GLog.w( Messages.get(this, "snuff_fuse") );
			fuse = null;
		}
		return super.doPickUp(hero, pos);
	}

	// 只标记本次直接结算，同格堆叠物引发的连锁效果不能继承投掷加成。
	protected void onGrenadierThrow(Hero hero, int cell) {
		detonate(hero, cell, true);
	}

	void detonate(Hero owner, int cell, boolean thrown) {
		ownBlast = true;
		thrownBlast = thrown;
		try {
			explode(cell);
			if (thrown && owner.isAlive()) GrenadierBombs.shockwave(owner, this, cell);
		} finally {
			ownBlast = false;
			thrownBlast = false;
		}
	}

	protected void hit(Char ch, int damage, DamageType type, Object source, boolean block) {
		if (!ch.isAlive()) return;
		Hero hero = Dungeon.hero;
		damage = GrenadierBombs.explosionDamage(hero, ch, damage, ownBlast, thrownBlast, level());
		int rolls = block ? 1 : 0;
		if (ch == hero && ownBlast && hero.pointsInTalent(Talent.EXPLOSION_PROOF) >= 3) rolls = 3;
		for (int i = 0; i < rolls; i++) damage -= ch.drRoll();
		if (damage <= 0) return;
		boolean enemy = ch.alignment == Char.Alignment.ENEMY;
		ch.damage(new DamageInfo(damage, type, ownBlast ? hero : null, ownBlast ? this : null, source));
		if (ownBlast && enemy && !ch.isAlive() && hero.isAlive()) GrenadierBombs.onKill(hero);
	}

	public void explode(int cell){
		//We're blowing up, so no need for a fuse anymore.
		this.fuse = null;

		Sample.INSTANCE.play( Assets.Sounds.BLAST );

		if (explodesDestructively()) {
			com.shatteredpixel.shatteredpixeldungeon.events.EventManager.emit(
					new com.shatteredpixel.shatteredpixeldungeon.events.ExplosionEvent(cell));

			ArrayList<Char> affected = new ArrayList<>();
			
			if (Dungeon.level.heroFOV[cell]) {
				CellEmitter.center(cell).burst(BlastParticle.FACTORY, 30);
			}
			
			boolean terrainAffected = false;
			boolean protect = thrownBlast && Dungeon.hero.pointsInTalent(Talent.EXPLOSION_PROOF) >= 2;
			int radius = 1 + Math.max(0, level());
			for (int c : RangeMap.centeredRect(cell, radius, radius)) {
				if (c >= 0 && c < Dungeon.level.length()) {
					if (Dungeon.level.heroFOV[c]) {
						CellEmitter.get(c).burst(SmokeParticle.FACTORY, 4);
					}
					
					terrainAffected |= ConvictLevel.blastWall(c);
					int terrain = Dungeon.level.map[c];
					boolean door = terrain == Terrain.DOOR || terrain == Terrain.OPEN_DOOR || terrain == Terrain.SECRET_DOOR;
					if (Dungeon.level.flamable[c] && !(protect && door)) {
						//特殊门不会被爆炸摧毁，避免刚被炸开的门又被同一次爆炸烧掉
						if (!com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoors.isIndestructible(c)) {
							Dungeon.level.destroy(c);
							GameScene.updateMap(c);
							terrainAffected = true;
						}
					}
					
					//destroys items / triggers bombs caught in the blast.
					Heap heap = Dungeon.level.heaps.get(c);
					if (!protect && heap != null)
						heap.explode();
					
					Char ch = Actor.findChar(c);
					if (ch != null) {
						affected.add(ch);
					}
				}
			}
			
			for (Char ch : affected){

				//if they have already been killed by another bomb
				if(!ch.isAlive()){
					continue;
				}

				int min = minRoll();
				int dmg = blastDamage(Char.combatRoll(min, 2 * min));
				// 机甲的预热炸弹保留原来的外围伤害。
				if (fromPrimedBomb && ch.pos != cell) dmg = Math.round(dmg * 0.67f);

				hit(ch, dmg, DamageType.PHYSICAL_NO_ARMOR, this, true);

				if (ch == Dungeon.hero && !ch.isAlive()) {
					if (this instanceof ConjuredBomb){
						Badges.validateDeathFromFriendlyMagic();
					}
					GLog.n(Messages.get(this, "ondeath"));
					Dungeon.fail(this);
				}
			}
			
			if (terrainAffected) {
				Dungeon.observe();
			}
		}
	}

	public void explodeMobs(int cell, int damage) {
		explodeMobs(cell, damage, null);
	}

	// 重炮沿用不伤英雄的规则。轮刃的溅射只波及持有者的敌人。
	public void explodeMobs(int cell, int damage, Char wielder) {
		//We're blowing up, so no need for a fuse anymore.
		this.fuse = null;

		if (explodesDestructively()) {
			com.shatteredpixel.shatteredpixeldungeon.events.EventManager.emit(
					new com.shatteredpixel.shatteredpixeldungeon.events.ExplosionEvent(cell));

			ArrayList<Char> affected = new ArrayList<>();

			if (Dungeon.level.heroFOV[cell]) {
				CellEmitter.center(cell).burst(RainbowParticle.BURST, 30);
			}

			boolean terrainAffected = false;
			for (int n : PathFinder.NEIGHBOURS8) {
				int c = cell + n;
				if (c >= 0 && c < Dungeon.level.length()) {
					if (Dungeon.level.heroFOV[c]) {
						CellEmitter.get(c).burst(RainbowParticle.BURST, 4);
					}

					Char ch = Actor.findChar(c);
					if (ch != null) {
						affected.add(ch);
					}
				}
			}
			for (Char ch : affected) {

				//if they have already been killed by another bomb
				if (!ch.isAlive() || (wielder != null && (ch == wielder || ch.alignment == wielder.alignment
						|| ch.alignment == Char.Alignment.NEUTRAL))) {
					continue;
				}

				int dmg = damage;

				//those not at the center of the blast take less damage
				if (ch.pos != cell) {
					dmg = Math.round(dmg * 0.67f);
				}

				dmg -= ch.drRoll();

				if (dmg > 0) {
					if (wielder == null) {
						if (ch != hero) ch.damage(new DamageInfo(dmg, DamageType.PHYSICAL_NO_ARMOR, null, null, this));
					} else {
						ch.damage(DamageInfo.of(dmg, DamageType.PHYSICAL_NO_ARMOR, wielder, this));
						if (ch == hero && !ch.isAlive()) Dungeon.fail(wielder.getClass());
					}
				}


			}

			if (terrainAffected) {
				Dungeon.observe();
			}
		}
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
	public Item random() {
		switch(Random.Int( 4 )){
			case 0:
				return new DoubleBomb();
			default:
				return this;
		}
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return fuse != null ? new ItemSprite.Glowing( 0xFF0000, 0.6f) : null;
	}

	@Override
	public int value() {
		return temporary() ? 0 : 20 * quantity;
	}
	
	private static int minRoll() {
		return 5 + Dungeon.scalingDepth();
	}

	private static int blastDamage(int roll) {
		return (int) (roll * 1.5f);
	}

	// 震爆符石没有炸弹的强化等级，也不享受爆破手的投弹加成。
	public static String blastDesc() {
		return blastDesc(0, false);
	}

	private static String blastDesc(int level, boolean thrown) {
		if (Dungeon.level == null) return "";
		int min = minRoll();
		return "\n\n" + Messages.get(Bomb.class, "damage",
				preview(min, level, thrown), preview(2 * min, level, thrown));
	}

	private static int preview(int roll, int level, boolean thrown) {
		return GrenadierBombs.explosionDamage(Dungeon.hero, null, blastDamage(roll), thrown, thrown, level);
	}

	@Override
	public String desc() {
		String text = super.desc();
		boolean grenade = GrenadierBombs.active(Dungeon.hero) && fuse == null;
		if (getClass() == Bomb.class || getClass() == DoubleBomb.class) {
			text += blastDesc(level(), grenade);
		}
		if (temporary()) return text + "\n\n" + Messages.get(Bomb.class, "temporary",
				Math.max(0, (int) Math.ceil(expiresAt - Statistics.duration - Actor.now())));
		if (grenade) return text + "\n\n" + Messages.get(Bomb.class, "grenadier", level());
		return text + "\n\n" + Messages.get(this, fuse == null ? "desc_fuse" : "desc_burning");
	}

	private static final String FUSE = "fuse";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put( FUSE, fuse );
		if (temporary()) bundle.put("expires_at", expiresAt);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains("expires_at")) {
			expiresAt = bundle.getFloat("expires_at");
			stackable = false;
			bones = false;
		}
		if (bundle.contains( FUSE ))
			Actor.add( fuse = ((Fuse)bundle.get(FUSE)).ignite(this) );
	}

	//used to track the death from friendly magic badge, if an explosion was conjured by magic
	public static class ConjuredBomb extends Bomb{};

	// 只提前触发已经点燃的引信，不把整堆物品当作爆炸目标。
	public static void detonateLit(int cell) {
		Heap heap = Dungeon.level.heaps.get(cell);
		if (heap == null) return;
		for (Item item : heap.items.toArray(new Item[0])) {
			if (item instanceof Bomb && heap.items.contains(item)) {
				Fuse fuse = ((Bomb) item).fuse;
				if (fuse != null) fuse.detonateNow(heap);
			}
		}
	}

	public static class Fuse extends Actor{

		{
			actPriority = BLOB_PRIO+1; //after hero, before other actors
		}

		protected Bomb bomb;

		public Fuse ignite(Bomb bomb){
			this.bomb = bomb;
			return this;
		}

		@Override
		protected boolean act() {

			//something caused our bomb to explode early, or be defused. Do nothing.
			if (bomb.fuse != this){
				Actor.remove( this );
				return true;
			}

			//look for our bomb, remove it from its heap, and blow it up.
			for (Heap heap : Dungeon.level.heaps.valueList()) {
				if (heap.items.contains(bomb)) {

					trigger(heap);
					return true;
				}
			}

			//can't find our bomb, something must have removed it, do nothing.
			bomb.fuse = null;
			Actor.remove( this );
			return true;
		}

		protected void detonateNow(Heap heap) {
			trigger(heap);
		}

		protected void trigger(Heap heap){
			heap.remove(bomb);
			bomb.explode(heap.pos);
			Actor.remove(this);
		}

		public boolean freeze(){
			bomb.fuse = null;
			Actor.remove(this);
			return true;
		}
	}


	public static class DoubleBomb extends Bomb{

		{
			image = ItemSpriteSheet.DBL_BOMB;
			stackable = false;
		}

		@Override
		public boolean doPickUp(Hero hero, int pos) {
			Bomb bomb = new Bomb();
			bomb.quantity(2);
			if (bomb.doPickUp(hero, pos)) {
				//isaaaaac.... (don't bother doing this when not in english)
				if (SPDSettings.language() == Languages.ENGLISH)
					hero.sprite.showStatus(CharSprite.NEUTRAL, "1+1 free!");
				return true;
			}
			return false;
		}
	}
	
	public static class EnhanceBomb extends Recipe {

		private final Class<? extends Bomb> fragmentOutput;

		public EnhanceBomb() {
			this(null);
		}

		public EnhanceBomb(Class<? extends Bomb> fragmentOutput) {
			this.fragmentOutput = fragmentOutput;
		}

		private Class<? extends Bomb> outputFor(Item item) {
			if (fragmentOutput == null) {
				return item instanceof AlchemyMaterial ? AlchemyMaterial.BOMBS.get(item.getClass()) : validIngredients.get(item.getClass());
			}
			return item instanceof LawFragment ? fragmentOutput : null;
		}
		
		public static final LinkedHashMap<Class<?extends Item>, Class<?extends Bomb>> validIngredients = new LinkedHashMap<>();
		static {
			validIngredients.put(PotionOfFrost.class,           FrostBomb.class);
			validIngredients.put(ScrollOfMirrorImage.class,     WoollyBomb.class);
			
			validIngredients.put(PotionOfLiquidFlame.class,     Firebomb.class);
			validIngredients.put(ScrollOfRage.class,            Noisemaker.class);
			
			validIngredients.put(PotionOfInvisibility.class,    Flashbang.class);
			validIngredients.put(ScrollOfRecharging.class,      ShockBomb.class);
			
			validIngredients.put(PotionOfHealing.class,         RegrowthBomb.class);
			validIngredients.put(ScrollOfRemoveCurse.class,     HolyBomb.class);
			
			validIngredients.put(GooBlob.class,                 ArcaneBomb.class);
			validIngredients.put(MetalShard.class,              ShrapnelBomb.class);
		}
		
		private static final HashMap<Class<?extends Bomb>, Integer> bombCosts = new HashMap<>();
		static {
			bombCosts.put(FrostBomb.class,      0);
			bombCosts.put(WoollyBomb.class,     0);
			
			bombCosts.put(Firebomb.class,       1);
			bombCosts.put(Noisemaker.class,     1);
			
			bombCosts.put(Flashbang.class,      2);
			bombCosts.put(ShockBomb.class,      2);

			bombCosts.put(RegrowthBomb.class,   3);
			bombCosts.put(HolyBomb.class,       3);
			
			bombCosts.put(ArcaneBomb.class,     6);
			bombCosts.put(ShrapnelBomb.class,   6);
		}
		
		@Override
		public boolean testIngredients(ArrayList<Item> ingredients) {
			boolean bomb = false;
			boolean ingredient = false;
			
			for (Item i : ingredients){
				if (!i.isIdentified() || i.quantity() <= 0) return false;
				if (i.getClass().equals(Bomb.class) && !((Bomb) i).temporary()){
					bomb = true;
				} else if (outputFor(i) != null){
					ingredient = true;
				}
			}
			
			return bomb && ingredient;
		}
		
		@Override
		public int cost(ArrayList<Item> ingredients) {
			for (Item i : ingredients){
				if (outputFor(i) != null){
					return (bombCosts.get(outputFor(i)));
				}
			}
			return 0;
		}
		
		@Override
		public Item brew(ArrayList<Item> ingredients) {
			if (!testIngredients(ingredients)) return null;
			Item result = sampleOutput(ingredients);
			if (result == null) return null;
			for (Item i : ingredients) i.quantity(i.quantity()-1);
			return result;
		}
		
		@Override
		public Item sampleOutput(ArrayList<Item> ingredients) {
			for (Item i : ingredients){
				if (outputFor(i) != null){
					Bomb result = Reflection.newInstance(outputFor(i));
					int level = hero != null && hero.pointsInTalent(Talent.ADDED_POWDER) >= 3 ? 1 : 0;
					for (Item input : ingredients) {
						if (input instanceof Bomb) level = Math.max(level, input.level());
					}
					if (level > 0) result.setStrength(level);
					return result;
				}
			}
			return null;
		}
	}
}
