package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModType;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModEffects;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.damage.WeaponMatchup;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.moonlight.ToyBackpack;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.talents.moonlight.SharpeningEdgeTalent;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.FlashCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.ItemArmorAttachable;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.*;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Corrosion;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.*;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.curses.ITempLevelCurse;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModState;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Muramasa;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfKing;
import com.shatteredpixel.shatteredpixeldungeon.items.toys.ClumsyShoes;
import com.shatteredpixel.shatteredpixeldungeon.items.toys.TieredToy;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.GoldRadish;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ParchmentScrap;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CircleSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.*;

import java.util.ArrayList;
import java.util.Arrays;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

public class Armor extends EquipableItem {

	public static final String AC_SHARPENING_EDGE = "SHARPENING_EDGE";
	public static final String AC_ATTACH = "ATTACH";
	public static final String AC_TOY = "TOY";
	protected Buff buff;

	// 只有职业护甲的原甲效果对象持有该引用。等级、配件和刻印始终读穿戴的那一件。
	ClassArmor wornAs;

	public static Armor baseOf(Armor armor) {
		return armor instanceof ClassArmor ? ((ClassArmor) armor).originalArmor() : armor;
	}

	protected final Armor equipment() {
		return wornAs == null ? this : wornAs;
	}

	protected void storeEffect(Bundle bundle) {}
	protected void restoreEffect(Bundle bundle) {}
	protected void onLevelChanged(int delta) {}
	protected int bonusLevel() { return 0; }
	protected static final String AC_DETACH       = "DETACH";

	// 玩具背包相关字段
	public int toyCharge = 0; // 玩具背包充能
	protected ArrayList<ItemArmorAttachable> attachedToys = new ArrayList<>();
	boolean crackedByCrystal;

	private static final Class<? extends ItemArmorAttachable>[][] TOY_CLASSES_BY_TIER = new Class[][]{
		{
			com.shatteredpixel.shatteredpixeldungeon.items.toys.Scar.class,
			com.shatteredpixel.shatteredpixeldungeon.items.toys.IronHeart.class,
			com.shatteredpixel.shatteredpixeldungeon.items.toys.Arrow.class,
			com.shatteredpixel.shatteredpixeldungeon.items.toys.BarkskinToy.class,
			com.shatteredpixel.shatteredpixeldungeon.items.toys.Cloak.class,
			ClumsyShoes.class,
			com.shatteredpixel.shatteredpixeldungeon.items.toys.Poem.class,
			com.shatteredpixel.shatteredpixeldungeon.items.toys.Mercury.class,
			com.shatteredpixel.shatteredpixeldungeon.items.toys.Tincture.class,
			com.shatteredpixel.shatteredpixeldungeon.items.toys.Polearm.class,
			com.shatteredpixel.shatteredpixeldungeon.items.toys.Whetstone.class,
			com.shatteredpixel.shatteredpixeldungeon.items.toys.MagicWand.class,
			com.shatteredpixel.shatteredpixeldungeon.items.toys.ShieldToy.class,
		},
		{TieredToy.Buckler.class, TieredToy.TwinDaggers.class, TieredToy.BlessedWater.class, TieredToy.Spinach.class, TieredToy.Terrarium.class},
		{TieredToy.Harpoon.class, TieredToy.EnchantedShield.class, TieredToy.IronPendant.class, TieredToy.Shortsword.class, TieredToy.BloodChalice.class},
		{TieredToy.CrackedPlate.class, TieredToy.LifeBolt.class, TieredToy.SplittingArrows.class, TieredToy.HissingRing.class, TieredToy.Antivenom.class},
		{TieredToy.Ambrosia.class, TieredToy.Nunchaku.class, TieredToy.Sponge.class, TieredToy.MiniCrossbow.class, TieredToy.Doomblade.class, TieredToy.BagOfHolding.class},
		{TieredToy.BlindingBolt.class, TieredToy.Hourglass.class, TieredToy.GhostShield.class, TieredToy.ToothNecklace.class, TieredToy.Determination.class}
	};

	public enum Augment {
		EVASION (2f , -1f),
		DEFENSE (-2f, 1f),
		NONE	(0f   ,  0f);

		private float evasionFactor;
		private float defenceFactor;

		Augment(float eva, float df){
			evasionFactor = eva;
			defenceFactor = df;
		}

		public int evasionFactor(int level){
			return Math.round((2 + level) * evasionFactor);
		}

		public int defenseFactor(int level){
			return Math.round((2 + level) * defenceFactor);
		}
	}

	public Augment augment = Augment.NONE;

	public Glyph glyph;

	/** 持甲者上下文，供刻印在承伤结算时读取。 */
	public Char wearer;
	//public boolean curseInfusionBonus = false;

	public boolean glyphHardened = false;

	public boolean masteryPotionBonus = false;

	//工程师的改装部件；没有改装时为 null
	public ModState mods;

	public int tier;

	private final ArmorIdentification identification = new ArmorIdentification();

	public Armor( int tier ) {
		this.tier = tier;
	}

	private static final String GLYPH			= "glyph";
	private static final String GLYPH_HARDENED	= "glyph_hardened";
	private static final String CURSE_INFUSION_BONUS = "curse_infusion_bonus";
	private static final String MASTERY_POTION_BONUS = "mastery_potion_bonus";
	private static final String AUGMENT			= "augment";
	private static final String TOY_CHARGE      = "toy_charge";
	private static final String ATTACHED_TOYS   = "attached_toys";
	private static final String CRACKED_BY_CRYSTAL = "cracked_by_crystal";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		identification.store(bundle);
		bundle.put( GLYPH, glyph );
		bundle.put( GLYPH_HARDENED, glyphHardened );
		bundle.put( CURSE_INFUSION_BONUS, curseInfusionBonus );
		bundle.put( MASTERY_POTION_BONUS, masteryPotionBonus );
		bundle.put( AUGMENT, augment);
		bundle.put( TOY_CHARGE, toyCharge);
		Bundle toyBundle = new Bundle();
		for (int i = 0; i < attachedToys.size(); i++) {
			toyBundle.put("toy_" + i, attachedToys.get(i));
		}
		toyBundle.put("toy_count", attachedToys.size());
		bundle.put(ATTACHED_TOYS, toyBundle);
		if (heldBySeal()) bundle.put(CRACKED_BY_CRYSTAL, true);
		if (mods != null) mods.storeInBundle( bundle );
		storeEffect(bundle);
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
		identification.restore(bundle);
		inscribe((Glyph) bundle.get(GLYPH));
		glyphHardened = bundle.getBoolean(GLYPH_HARDENED);
		curseInfusionBonus = bundle.getBoolean( CURSE_INFUSION_BONUS );
		masteryPotionBonus = bundle.getBoolean( MASTERY_POTION_BONUS );

		augment = bundle.getEnum(AUGMENT, Augment.class);

		// 恢复玩具背包数据
		if (bundle.contains(TOY_CHARGE)) {
			toyCharge = bundle.getInt(TOY_CHARGE);
		}
		attachedToys = new ArrayList<>();
		if (bundle.contains(ATTACHED_TOYS)) {
			Bundle toyBundle = bundle.getBundle(ATTACHED_TOYS);
			if (toyBundle.contains("toy_count")) {
				int count = toyBundle.getInt("toy_count");
				for (int i = 0; i < count; i++) {
					ItemArmorAttachable toy = (ItemArmorAttachable) toyBundle.get("toy_" + i);
					if (toy != null) {
						attachedToys.add(toy);
						toy.attachToArmor(this);
					}
				}
			}
		}
		crackedByCrystal = bundle.getBoolean(CRACKED_BY_CRYSTAL);
		mods = ModState.restoreFromBundle( bundle );
		restoreEffect(bundle);
	}

	@Override
	public void reset() {
		super.reset();
		identification.reset();
		// armor can be kept in bones between runs, attachments cannot.
		toyCharge = 0;
		crackedByCrystal = false;
		attachedToys.clear();
		mods = null;
	}

	public boolean readyToIdentify(){
		return !isIdentified() && identification.ready();
	}

	public void completeIdentificationProgress(){
		identification.complete();
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);

		// 有附着物时显示卸下选项
		boolean hasAttachments = !attachedToys.isEmpty();
		if (hasAttachments) {
			actions.add(AC_DETACH);
		}

		// 砥砺锋芒天赋：只有月华英雄且有天赋时显示
		if (SharpeningEdgeTalent.canUse(hero, this)) {
			actions.add(AC_SHARPENING_EDGE);
		}

		// 玩具背包护甲技能：只有选择了玩具背包护甲技能时显示
		if (hero.armorAbility instanceof ToyBackpack) {
			actions.add(AC_TOY); // 查看玩具背包
			if (this instanceof ClassArmor
					&& ((ClassArmor)this).charge >= hero.armorAbility.chargeUse(hero)) {
				actions.add(AC_ATTACH); // 生成新玩具
			}
		}
		return actions;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (action.equals(AC_SHARPENING_EDGE)) {
			return Messages.get(Armor.class, "ac_" + action);
		}
		if (action.equals(AC_TOY) || action.equals(AC_ATTACH)) {
			return Messages.get(Armor.class, "ac_" + action);
		}
		return super.actionName(action, hero);
	}

	@Override
	public void execute(Hero hero, String action) {

		super.execute(hero, action);

		if (action.equals(AC_SHARPENING_EDGE)) {
			SharpeningEdgeTalent.showTargetSelectionWindow(hero, this);

		} else if (action.equals(AC_DETACH)) {
			// 打开窗口选择要卸下的物品
			GameScene.show(new WndDetachItems(hero, this));

		} else if (action.equals(AC_ATTACH)) {
			if (this instanceof ClassArmor
					&& hero.armorAbility instanceof ToyBackpack
					&& ((ClassArmor)this).charge >= hero.armorAbility.chargeUse(hero)) {
				((ToyBackpack) hero.armorAbility).requestGeneration((ClassArmor) this, hero);
			}

		} else if (action.equals(AC_TOY)) {
			// 查看玩具背包信息
			GameScene.show(new WndToyBackpackInfo(this));
		}
	}

	@Override
	public boolean doEquip( Hero hero ) {

		// func 4 Muramasa mania
		// DoggingDog on 20250419
		if(Dungeon.hero.buff(Muramasa.MuramasaMania.class)!=null && Dungeon.hero!=null){
			GLog.n(Messages.get(Muramasa.MuramasaMania.class,"mania"));
			return false;
		}
		//


		detach(hero.belongings.backpack);

		if (hero.belongings.armor == null || hero.belongings.armor.doUnequip( hero, true, false )) {

			hero.belongings.armor = this;

			cursedKnown = true;
			if (cursed) {
				equipCursed( hero );
				GLog.n( Messages.get(Armor.class, "equip_cursed") );
			}

			((HeroSprite)hero.sprite).updateArmor();
			activate(hero);
			Talent.onItemEquipped(hero, this);
			hero.spendAndNext( timeToEquip( hero ) );
			return true;

		} else {

			collect( hero.belongings.backpack );
			return false;

		}
	}

	@Override
	public void activate(Char ch) {
		bindWearer(ch);
		refreshArmorBuff(ch);
		// BrokenSeal 的 WarriorShield 通过 applyEffect() 自动应用
		if (ch instanceof Hero) {
			for (ItemArmorAttachable toy : attachedToys) {
				toy.applyEffect((Hero)ch);
			}
		}
	}

	// 穿戴中的职业甲转移时只更换原甲被动，避免再次激活挂件和职业充能。
	protected final void refreshArmorBuff(Char ch) {
		if (buff != null) buff.detach();
		buff = buff();
		if (buff != null) buff.attachTo(ch);
	}

	/** 绑定持甲者：承伤枚举与装备激活时调用，供刻印读取上下文。 */
	public void bindWearer(Char ch) {
		wearer = ch;
		if (glyph != null) glyph.armor = this;
		BrokenSeal s = checkSeal();
		if (s != null && s.getGlyph() != null) s.getGlyph().armor = this;
	}

	public void affixSeal(BrokenSeal seal){
		attachToy(seal);
	}

	public boolean heldBySeal() {
		return crackedByCrystal && trueLevel() == 0 && checkSeal() != null && checkSeal().level() > 0;
	}

	public boolean crackFromCrystal() {
		BrokenSeal seal = checkSeal();
		if (trueLevel() != 0 || seal == null || seal.level() <= 0) return false;
		crackedByCrystal = true;
		// 临时扩容结束时不能自动摘掉支撑护甲的纹章。
		if (attachedToys.indexOf(seal) >= 2) {
			attachedToys.remove(seal);
			attachedToys.add(0, seal);
		}
		return true;
	}

	public BrokenSeal checkSeal(){
		return getToy(BrokenSeal.class);
	}

	// ========== 玩具背包方法 ==========

	/**
	 * 生成随机玩具
	 */
	public ItemArmorAttachable generateRandomToy() {
		int talent = Dungeon.hero == null ? 0 : Dungeon.hero.pointsInTalent(Talent.BETTER_ITEM);
		return generateRandomToy( Random.IntRange(1 + talent, 2 + talent) );
	}

	public ItemArmorAttachable generateRandomToy( int tier ) {
		try {
			if (tier < 1 || tier > TOY_CLASSES_BY_TIER.length) return null;
			Class<? extends ItemArmorAttachable> cls = Random.oneOf(TOY_CLASSES_BY_TIER[tier - 1]);
			ItemArmorAttachable toy = cls.getDeclaredConstructor().newInstance();
			if (toy != null) {
				toy.identify();
			}
			return toy;
		} catch (Exception e) {
			return null;
		}
	}

	public static int toyTierCount() {
		return TOY_CLASSES_BY_TIER.length;
	}

	public static Class<? extends ItemArmorAttachable>[] toyClassesForTier(int tier) {
		if (tier < 1 || tier > TOY_CLASSES_BY_TIER.length) {
			throw new IllegalArgumentException("Invalid toy tier: " + tier);
		}
		return TOY_CLASSES_BY_TIER[tier - 1].clone();
	}

	/**
	 * 将玩具附着到护甲上
	 */
	public void attachToy(ItemArmorAttachable toy) {
		// 破损纹章升级传递：纹章等级传递给护甲，但卸下时会返还
		if (toy instanceof BrokenSeal){
			BrokenSeal seal = (BrokenSeal) toy;
			if (seal.level() > 0){
				//doesn't trigger upgrading logic such as affecting curses/glyphs
				int newLevel = trueLevel()+1;
				level(newLevel);
				Badges.validateItemLevelAquired(this);
			}
		}
		bindToy(toy);
	}

	void bindToy(ItemArmorAttachable toy) {
		attachedToys.add(toy);
		toy.attachToArmor(this);
		if (Dungeon.hero != null && isEquipped(Dungeon.hero)) {
			toy.applyEffect(Dungeon.hero);
		}
	}

	// 新护甲已继承原来的实际等级，不能再调用 attachToy 重复加算纹章等级。
	public void transferToysTo(Armor replacement) {
		if (replacement == this) return;
		replacement.attachedToys.clear();
		for (ItemArmorAttachable toy : attachedToys) {
			replacement.attachedToys.add(toy);
			toy.attachToArmor(replacement);
		}
		attachedToys.clear();
		replacement.crackedByCrystal = crackedByCrystal;
		crackedByCrystal = false;
		replacement.toyCharge = toyCharge;
		toyCharge = 0;
	}

	public int toyCapacity() {
		return toyCapacity(hasToy(TieredToy.BagOfHolding.class));
	}

	private int toyCapacity(boolean hasBag) {
		int base = Dungeon.hero != null && Dungeon.hero.armorAbility instanceof ToyBackpack
				? ToyBackpack.attachedToyCapacity(Dungeon.hero) : 2;
		boolean temporaryBag = Dungeon.hero != null && isEquipped(Dungeon.hero)
				&& ChallengeToyEffects.hasEffect(Dungeon.hero, TieredToy.BagOfHolding.class);
		return hasBag || temporaryBag ? base + 2 : base;
	}

	public static class ToyRef {
		public final ItemArmorAttachable toy;
		private final Armor armor;
		private ToyRef(ItemArmorAttachable toy, Armor armor) { this.toy = toy; this.armor = armor; }
		public void destroy(Hero hero) {
			if (armor != null) {
				int index = armor.attachedToys.indexOf(toy);
				if (index >= 0) armor.detachToy(index);
				armor.dropExcessToys(hero);
			} else {
				toy.detachAll(hero.belongings.backpack);
			}
		}
	}

	public static ArrayList<ToyRef> ownedToys(Hero hero) {
		ArrayList<ToyRef> result = new ArrayList<>();
		collectToyRefs(hero.belongings.backpack, result);
		if (hero.belongings.armor != null) addArmorToyRefs(hero.belongings.armor, result);
		return result;
	}

	private static void collectToyRefs(Bag bag, ArrayList<ToyRef> result) {
		for (Item item : bag.items) {
			if (item instanceof ItemArmorAttachable) result.add(new ToyRef((ItemArmorAttachable) item, null));
			if (item instanceof Armor) addArmorToyRefs((Armor) item, result);
			if (item instanceof Bag) collectToyRefs((Bag) item, result);
		}
	}

	private static void addArmorToyRefs(Armor armor, ArrayList<ToyRef> result) {
		for (ItemArmorAttachable toy : armor.attachedToys) {
			boolean present = false;
			for (ToyRef ref : result) if (ref.toy == toy) { present = true; break; }
			if (!present) result.add(new ToyRef(toy, armor));
		}
	}

	public void requestAttachToy(Hero hero, ItemArmorAttachable toy) {
		if (attachedToys.size() < toyCapacity()) {
			chooseToyGlyph(hero, toy, -1);
		} else {
			GameScene.show(new WndReplaceToy(hero, this, toy));
		}
	}

	private void chooseToyGlyph(Hero hero, ItemArmorAttachable toy, int replaceIndex) {
		Glyph incoming = toy instanceof BrokenSeal && !hero.hasTalent(Talent.RUNIC_TRANSFERENCE)
				? ((BrokenSeal) toy).storedGlyph() : null;
		if (incoming == null || glyph == null || sameGlyph(incoming)) {
			completeToyAttachment(hero, toy, replaceIndex, glyph == null ? incoming : null);
			return;
		}

		// 选择替换槽后仍能取消，确定保留的刻印前不卸下原玩具。
		String current = glyph.curse() && !cursedKnown
				? Messages.get(BrokenSeal.class, "unknown_glyph") : glyph.name();
		GameScene.show(new WndOptions(new ItemSprite(toy),
				Messages.get(BrokenSeal.class, "choose_title"),
				Messages.get(BrokenSeal.class, "choose_desc"),
				Messages.get(BrokenSeal.class, "keep_armor", current),
				Messages.get(BrokenSeal.class, "keep_seal", incoming.name())) {
			@Override
			protected void onSelect(int index) {
				if (index == 0 || index == 1) {
					completeToyAttachment(hero, toy, replaceIndex, index == 1 ? incoming : null);
				}
			}
		});
	}

	public boolean tryRemoveToy(Hero hero, ItemArmorAttachable removed, ItemArmorAttachable replacement) {
		if (heldBySeal() && removed == checkSeal()) {
			if (replacement != null) GLog.w(Messages.get(Armor.class, "cracked_replace"));
			else FlashCrystal.confirmSealRemoval(hero, this);
			return false;
		}
		// 主动卸下扩容袋可能一并挤掉树肤，先核算全部代价，避免扣血或腾出槽位后才拒绝。
		if (!(removed instanceof TieredToy.BagOfHolding) || replacement instanceof TieredToy.BagOfHolding) {
			return removed.tryDetach(hero);
		}
		ArrayList<ItemArmorAttachable> after = new ArrayList<>(attachedToys);
		int index = after.indexOf(removed);
		if (index < 0) return false;
		after.remove(index);
		boolean hasBag = false;
		for (ItemArmorAttachable toy : after) {
			if (toy instanceof TieredToy.BagOfHolding) {
				hasBag = true;
				break;
			}
		}
		int capacity = toyCapacity(hasBag);
		if (replacement != null) after.add(Math.min(index, capacity - 1), replacement);
		int cost = 0;
		for (int i = capacity; i < after.size(); i++) cost += after.get(i).detachHPLoss(hero);
		return removed.tryDetach(hero, cost);
	}

	private void completeToyAttachment(Hero hero, ItemArmorAttachable toy, int replaceIndex, Glyph transfer) {
		if (toy.attachedTo != null || !hero.belongings.backpack.contains(toy)) return;
		ItemArmorAttachable removed = null;
		if (replaceIndex >= 0) {
			removed = attachedToys.get(replaceIndex);
			if (!tryRemoveToy(hero, removed, toy)) return;
			detachToy(replaceIndex, hero);
		}
		if (transfer != null) inscribe(transfer);
		if (toy instanceof BrokenSeal && !hero.hasTalent(Talent.RUNIC_TRANSFERENCE)) {
			((BrokenSeal) toy).inscribe(null);
		}
		attachToy(toy);
		toy.detach(hero.belongings.backpack);
		if (removed != null) {
			// 替换扩容袋时容量会立即变小，新贴的纹章不能被当作末尾溢出物。
			int slot = Math.min(replaceIndex, toyCapacity() - 1);
			attachedToys.remove(toy);
			attachedToys.add(slot, toy);
			returnToy(hero, removed);
			dropExcessToys(hero);
		}
		Sample.INSTANCE.play(Assets.Sounds.UNLOCK);
		GLog.p(Messages.get(ItemArmorAttachable.class, "attached", toy.name(), name()));
	}

	private void returnToy(Hero hero, ItemArmorAttachable toy) {
		if (!toy.collect(hero.belongings.backpack)) {
			if (toy instanceof BrokenSeal) Dungeon.level.drop(toy, hero.pos).sprite.drop();
			else toy.vanishOnGround(false, hero.pos);
		}
	}

	private void dropExcessToys(Hero hero) {
		while (attachedToys.size() > toyCapacity()) {
			int overflowIndex = toyCapacity();
			ItemArmorAttachable removed = attachedToys.get(overflowIndex);
			detachToy(overflowIndex);
			if (removed instanceof BrokenSeal) Dungeon.level.drop(removed, hero.pos).sprite.drop();
			else removed.vanishOnGround(true, hero.pos);
		}
	}

	public void dropExcessToysAfterCapacityChange(Hero hero) {
		if (hero != null) dropExcessToys(hero);
	}

	/**
	 * 从护甲卸下玩具
	 */
	public void detachToy(int index) {
		detachToy(index, Dungeon.hero);
	}

	private void detachToy(int index, Hero hero) {
		if (index < 0 || index >= attachedToys.size()) return;
		ItemArmorAttachable toy = attachedToys.remove(index);
		if (toy instanceof BrokenSeal) {
			BrokenSeal seal = (BrokenSeal) toy;
			crackedByCrystal = false;
			if (seal.level() > 0) level(Math.max(0, trueLevel() - 1));
			if (hero != null && hero.hasTalent(Talent.RUNIC_TRANSFERENCE)) {
				if (glyph != null && seal.storedGlyph() == null) seal.inscribe(glyph);
			} else if (hero != null && sameGlyph(seal.storedGlyph())) {
				// 旧存档曾把护甲刻印无条件复制到纹章，不能把这份隐藏副本带到另一件护甲。
				seal.inscribe(null);
			}
		}
		if (hero != null && isEquipped(hero)) ChallengeToyEffects.removePermanentEffect(hero, toy);
		toy.attachedTo = null;
	}

	public void detachSeal(Hero hero) {
		detachToy(attachedToys.indexOf(checkSeal()), hero);
	}

	/**
	 * 获取指定类型的已附着玩具
	 */
	@SuppressWarnings("unchecked")
	public <T extends ItemArmorAttachable> T getToy(Class<T> toyClass) {
		for (ItemArmorAttachable toy : attachedToys) {
			if (toy.getClass() == toyClass) {
				return (T) toy;
			}
		}
		return null;
	}

	/**
	 * 获取所有附着玩具
	 */
	public ArrayList<ItemArmorAttachable> getToys() {
		return new ArrayList<>(attachedToys);
	}

	/**
	 * 检查是否附着了指定类型的玩具
	 */
	public boolean hasToy(Class<? extends ItemArmorAttachable> toyClass) {
		return getToy(toyClass) != null;
	}

	/**
	 * 附着玩具数量
	 */
	public int toyCount() {
		return attachedToys.size();
	}

	// ========== 窗口类 ==========

	private String[] attachedToyNames() {
		String[] names = new String[attachedToys.size()];
		for (int i = 0; i < names.length; i++) names[i] = attachedToys.get(i).name();
		return names;
	}

	public class WndReplaceToy extends WndOptions {
		private final Hero hero;
		private final Armor armor;
		private final ItemArmorAttachable replacement;

		public WndReplaceToy(Hero hero, Armor armor, ItemArmorAttachable replacement) {
			super(Messages.get(Armor.class, "replace_toy_title"),
					Messages.get(Armor.class, "replace_toy_message", replacement.name()),
					armor.attachedToyNames());
			this.hero = hero;
			this.armor = armor;
			this.replacement = replacement;
		}

		@Override protected void onSelect(int index) {
			if (index >= 0 && index < armor.attachedToys.size()) armor.chooseToyGlyph(hero, replacement, index);
		}
	}

	/**
	 * 卸下附着物品窗口
	 */
	public class WndDetachItems extends WndOptions {

		private Hero hero;
		private Armor armor;

		public WndDetachItems(Hero hero, Armor armor) {
			super(
				Messages.get(Armor.class, "detach_title"),
				Messages.get(Armor.class, "detach_message"),
				armor.attachedToyNames()
			);
			this.hero = hero;
			this.armor = armor;
		}

		@Override
		protected void onSelect(int index) {
			if (index < 0 || index >= armor.attachedToys.size()) return;
			ItemArmorAttachable item = armor.attachedToys.get(index);

			// 若卸下会导致死亡则拒绝卸下
			if (!armor.tryRemoveToy(hero, item, null)) return;

			// 破损纹章有特殊卸下逻辑
			if (item instanceof BrokenSeal) {
				armor.detachSeal(hero);
			} else {
				armor.detachToy(index);
			}
			armor.dropExcessToys(hero);

			GLog.i(Messages.get(Armor.class, "detached_toy", item.name()));
			hero.sprite.operate(hero.pos);
			if (!item.collect()) {
				if (item instanceof BrokenSeal) Dungeon.level.drop(item, hero.pos).sprite.drop();
				else item.vanishOnGround(false, hero.pos);
			}
		}
	}

	/**
	 * 玩具背包信息窗口
	 */
	public class WndToyBackpackInfo extends WndTitledMessage {

		public WndToyBackpackInfo(Armor armor) {
			super(
				new ItemSprite(armor.image(), null),
				Messages.get(Armor.class, "toy_backpack_title"),
				buildToyBackpackMessage(armor)
			);
		}
	}

	// 静态辅助方法：构建玩具背包信息文本
	private static String buildToyBackpackMessage(Armor armor) {
		StringBuilder sb = new StringBuilder();
		int currentCharge = armor instanceof ClassArmor ? (int)Math.floor(((ClassArmor)armor).charge) : armor.toyCharge;
		float chargeCost = Dungeon.hero != null && Dungeon.hero.armorAbility instanceof ToyBackpack
				? Dungeon.hero.armorAbility.chargeUse(Dungeon.hero)
				: ToyBackpack.BASE_CHARGE_COST;
		int ownedToyCount = Dungeon.hero == null ? armor.toyCount() : Armor.ownedToys(Dungeon.hero).size();
		int totalToyCapacity = Dungeon.hero != null && Dungeon.hero.armorAbility instanceof ToyBackpack
				? ToyBackpack.totalToyCapacity(Dungeon.hero) : armor.toyCapacity();
		sb.append(Messages.get(Armor.class, "toy_backpack_charge", currentCharge, (int)Math.ceil(chargeCost)));
		sb.append("\n").append(Messages.get(Armor.class, "toy_backpack_slots", armor.toyCount(), armor.toyCapacity()));
		sb.append("\n").append(Messages.get(Armor.class, "toy_backpack_total",
				ownedToyCount, totalToyCapacity));
		sb.append("\n\n");
		if (armor.attachedToys.isEmpty()) {
			sb.append(Messages.get(Armor.class, "toy_backpack_empty"));
		} else {
			sb.append(Messages.get(Armor.class, "toy_backpack_attached"));
			for (ItemArmorAttachable toy : armor.attachedToys) {
				sb.append("\n\n• ").append(toy.name()).append("\n  ").append(toy.desc());
			}
		}
		ChallengeToyEffects challengeEffects = Dungeon.hero == null
				? null : Dungeon.hero.buff(ChallengeToyEffects.class);
		if (challengeEffects != null && !challengeEffects.effects().isEmpty()) {
			sb.append("\n\n").append(Messages.get(Armor.class, "toy_backpack_challenge_effects"));
			ArrayList<ItemArmorAttachable> effects = challengeEffects.effects();
			for (int i = 0; i < effects.size(); i++) {
				ItemArmorAttachable toy = effects.get(i);
				sb.append("\n\n").append(Messages.get(Armor.class, "toy_backpack_challenge_effect",
						toy.name(), challengeEffects.remainingTurns(i)));
				sb.append("\n  ").append(toy.desc());
			}
		}
		return sb.toString();
	}

	@Override
	public boolean collect(Bag container) {
		if(super.collect(container)){
			if (Dungeon.hero != null && Dungeon.hero.isAlive() && isIdentified() && glyph != null){
				Catalog.setSeen(glyph.getClass());
			}
			return true;
		} else {
			return false;
		}
	}

	@Override
	public Item identify(boolean byHero) {
		if (glyph != null && byHero && Dungeon.hero != null && Dungeon.hero.isAlive()){
			Catalog.setSeen(glyph.getClass());
		}
		return super.identify(byHero);
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {
		if (super.doUnequip( hero, collect, single )) {
			if (glyph != null) glyph.onLoss(hero);
			removeFromWearer( hero );
			return true;

		} else {

			return false;

		}
	}

	/**
	 * 把这件护甲从英雄身上摘下来：清空护甲栏，摘掉护甲自带的状态和玩具效果，刷新外观。
	 * 正常脱下由 doUnequip() 调用。穿在身上被直接消耗掉（职业护甲的「转移」）时没有「脱下」这一步，
	 * 要单独调用，否则护甲自带的状态会一直留在英雄身上，直到下次读档。
	 */
	public void removeFromWearer( Hero hero ) {
		hero.belongings.armor = null;
		wearer = null;
		for (ItemArmorAttachable toy : attachedToys) {
			ChallengeToyEffects.removePermanentEffect(hero, toy);
		}

		if (buff != null) {
			buff.detach();
			buff = null;
		}
		((HeroSprite)hero.sprite).updateArmor();

		BrokenSeal.WarriorShield sealBuff = hero.buff(BrokenSeal.WarriorShield.class);
		if (sealBuff != null) sealBuff.setArmor(null);
	}

	@Override
	public boolean isEquipped( Hero hero ) {
		return hero.belongings.armor() == equipment();
	}

	public final int DRMax(){
		return DRMax(buffedLvl());
	}

	public int DRMax(int lvl){
		int max = tier * (2 + lvl) + augment.defenseFactor(lvl);
		if (lvl > max){
			return ((lvl - max)+1)/2;
		} else {
			return max;
		}
	}

	public final int DRMin(){
		return DRMin(buffedLvl());
	}

	public int DRMin(int lvl){
		return DRMin(lvl, null, 0);
	}

	// 预览主手或强化等级时也要走各件护甲的下限公式。武器留空时取实战主手及其有效等级。
	public int DRMin(int lvl, MeleeWeapon weapon, int weaponLevel) {
		int max = DRMax(lvl);
		int min;
		if (lvl >= max){
			min = (lvl - max);
		} else {
			min = lvl;
		}

		if (hero != null && hero.hasTalent(Talent.SWORD_SHIELD_KNIGHT) && hero.belongings.contains(equipment())) {
			if (weapon == null && hero.belongings.equippedWeapon() instanceof MeleeWeapon) {
				weapon = (MeleeWeapon) hero.belongings.equippedWeapon();
				weaponLevel = weapon.buffedLvl();
			}
			if (weapon != null) {
				int floor = weapon.knightArmorFloor(hero.pointsInTalent(Talent.SWORD_SHIELD_KNIGHT), weaponLevel);
				min = Math.min(Math.max(min, floor), max);
			}
		}

		return ModState.has(this, ModType.REINFORCE) ? Math.round((min + max) * 0.5f) : min;
	}

	public float evasionFactor( Char owner, float evasion ){
		return equipment().applyEvasion(owner, evasion);
	}

	private float applyEvasion(Char owner, float evasion) {

		if (hasGlyph(Stone.class, owner) ){
			//磐岩刻印把闪避清零，但它自己结算减伤时要读一次「本来的闪避」，那一刻不能清零。
			//刻印可能在护甲上，也可能在纹章上（符文传递），两处是同一个对象或各自一个，哪一个正在结算都算。
			//原先只要纹章带着磐岩就一律清零，结果减伤永远算出 0：闪避没了，伤害也一点没减
			BrokenSeal s = checkSeal();
			Glyph sealGlyph = s != null ? s.getGlyph() : null;
			boolean testing = (glyph instanceof Stone && ((Stone)glyph).testingEvasion())
					|| (sealGlyph instanceof Stone && ((Stone)sealGlyph).testingEvasion());
			if (!testing) return 0;
		}

		if (owner instanceof Hero){
			int aEnc = STRReq() - ((Hero) owner).STR();
			if (aEnc > 0) evasion /= Math.pow(1.5, aEnc);

			Momentum momentum = owner.buff(Momentum.class);
			if (momentum != null){
				evasion += momentum.evasionBonus(((Hero) owner).lvl, Math.max(0, -aEnc));
			}
		}

		//求生刻印：已损失生命值越多，闪避越高
		if (hasGlyph(Survival.class, owner)){
			evasion *= Survival.evasionMultiplier(owner, procLvl());
		}

		return (evasion + augment.evasionFactor(buffedLvl())) * ModEffects.evasion(owner, this);
	}

	public float speedFactor( Char owner, float speed ){
		return equipment().applySpeed(owner, speed);
	}

	private float applySpeed(Char owner, float speed) {

		if (owner instanceof Hero) {
			int aEnc = STRReq() - ((Hero) owner).STR();
			if (aEnc > 0) speed /= Math.pow(1.2, aEnc);
		}

		if (hasGlyph(Swiftness.class, owner)) {
			boolean enemyNear = false;
			PathFinder.buildDistanceMap(owner.pos, Dungeon.level.passable, 2);
			for (Char ch : Actor.chars()){
				if ( PathFinder.distance[ch.pos] != Integer.MAX_VALUE && owner.alignment != ch.alignment){
					enemyNear = true;
					break;
				}
			}
			if (!enemyNear) speed *= (1.2f + 0.04f * procLvl()) * ModEffects.glyphPower(owner) * owner.sealGlyphMultiplier(Swiftness.class);
		}
		if (hasGlyph(Flow.class, owner) && Dungeon.level.water[owner.pos]){
			speed *= (2f + 0.25f*procLvl()) * ModEffects.glyphPower(owner) * owner.sealGlyphMultiplier(Flow.class);
		}

		if (hasGlyph(Bulk.class, owner) &&
				(Dungeon.level.map[owner.pos] == Terrain.DOOR
						|| Dungeon.level.map[owner.pos] == Terrain.OPEN_DOOR )) {
			speed /= 3f * ModEffects.glyphPower(owner);
		}

		//沼泽诅咒：移动速度随奥术附魔强度降低（基础30%），湿润buff生效时减速失效
		if (hasGlyph(Swamp.class, owner)
				&& owner.buff(Swamp.Waterlogged.class) == null) {
			float arcana = ModEffects.glyphPower(owner);
			speed *= Math.max(0.1f, 1f - 0.3f * arcana);
		}

		return speed * ModEffects.speed(owner, this);

	}

	public float stealthFactor( Char owner, float stealth ){

		if (hasGlyph(Obfuscation.class, owner)){
			stealth += (1 + procLvl()/3f) * ModEffects.glyphPower(owner) * owner.sealGlyphMultiplier(Obfuscation.class);
		}

		return stealth;
	}

	@Override
	public int level() {
		if (wornAs != null) return wornAs.level();
		int level = super.level();
		if (curseInfusionBonus) level += 1 + level/6;
		return level;
	}

	//other things can equip these, for now we assume only the hero can be affected by levelling debuffs
	@Override
	protected int gearLevel(LevelUse use) {
		if (wornAs != null) return wornAs.gearLevel(use);
		return armorLevel(use) + baseOf(this).bonusLevel();
	}

	private int armorLevel(LevelUse use) {
		if (hero != null && hero.belongings.armor == this) {
			GoldRadish goldRadish = hero.belongings.getItem(GoldRadish.class);
			if(goldRadish != null){
				return goldRadish.fixedLevel(use == LevelUse.STRENGTH ? goldRadish.level() : goldRadish.buffedLvl()) + curseTempLevel();
			}

			boolean ready = hero.buff(BlessAWP.ArmorGetReady.class) != null && hero.belongings.armor() == this;
			return effectiveGearLevel(hero, super.gearLevel(use) + curseTempLevel(), ready, use);
		}

		return super.gearLevel(use) + curseTempLevel();
	}

	/** 沉重/超轻等诅咒提供的临时等级（护甲刻印或纹章刻印）。 */
	public int curseTempLevel(){
		ITempLevelCurse c = curseGlyph();
		return c != null ? c.tempLevel() : 0;
	}

	/** 沉重/超轻等诅咒对力量需求的修正。 */
	public int curseStrReqMod(){
		ITempLevelCurse c = curseGlyph();
		return c != null ? c.strReqMod() : 0;
	}

	private ITempLevelCurse curseGlyph(){
		if (glyph instanceof ITempLevelCurse){
			return (ITempLevelCurse) glyph;
		}
		BrokenSeal seal = checkSeal();
		if (seal != null && seal.getGlyph() instanceof ITempLevelCurse){
			return (ITempLevelCurse) seal.getGlyph();
		}
		return null;
	}

	@Override
	public void level(int value) {
		int oldLevel = level();
		super.level(value);
		baseOf(this).onLevelChanged(level() - oldLevel);
	}

	@Override
	public Item degrade() {
		baseOf(this).onLevelChanged(-1);
		return super.degrade();
	}

	@Override
	public Item upgrade() {
		baseOf(this).onLevelChanged(1);
		return upgrade( false );
	}

	public Item upgrade( boolean inscribe ) {

		if (inscribe){
			if (glyph == null){
				inscribe( Glyph.random() );
			}
		} else if (glyph != null) {
			if (glyphHardened) {
				if (rollUpgradeLoss(true)) glyphHardened = false;
			} else if (hasCurseGlyph()) {
				if (Random.Int(3) == 0) inscribe(null);
			} else if (rollUpgradeLoss(false)) {
				inscribe(null);
			}
		}

		cursed = false;
		crackedByCrystal = false;

		BrokenSeal s = checkSeal();
		if (s != null && s.level() == 0)
			s.upgrade();

		return super.upgrade();
	}

	public int proc( Char attacker, Char defender, int damage ) {
		return equipment().applyGlyphs(attacker, defender, damage);
	}

	private int applyGlyphs(Char attacker, Char defender, int damage) {

		boolean magicImmune = defender.buff(MagicImmune.class) != null;

		if (glyph != null && !magicImmune) {
			damage = glyph.proc( this, attacker, defender, damage );
		}

		// 符文传递：纹章刻印/诅咒与护甲刻印/诅咒共存，各自触发
		// （若纹章刻印与护甲刻印相同则只触发一次，由 procLvl 提供 +1 等级加成）
		if (!magicImmune) {
			BrokenSeal s = checkSeal();
			if (s != null) {
				Armor.Glyph sealGlyph = s.getGlyph();
				if (sealGlyph != null && !sameGlyph(sealGlyph)) {
					damage = sealGlyph.proc( this, attacker, defender, damage );
				}
			}
		}

		if (defender == Dungeon.hero) {
			identification.onHit(this, Dungeon.hero);
		}

		return damage;
	}

	@Override
	public void onHeroGainExp(float levelPercent, Hero hero) {
		identification.onExp(this, hero, levelPercent);
	}

	@Override
	public String name() {
		return glyph != null && (cursedKnown || !glyph.curse()) ? glyph.name( super.name() ) : super.name();
	}

	public int displayBlock(boolean maximum) {
		return displayBlock(buffedVisiblyUpgraded(), maximum);
	}

	public int displayBlock(int lvl, boolean maximum) {
		if (levelKnown && hero != null && hero.belongings.weapon() instanceof CircleSword && isEquipped(hero)) return 0;
		// 超轻可使未升级的护甲下限为负。英雄只计正值，保留原来的掷骰分布。
		return Math.max(0, maximum ? DRMax(lvl) : displayMinBlock(lvl));
	}

	public int displayMinBlock(int lvl) {
		if (hero != null && hero.belongings.equippedWeapon() instanceof MeleeWeapon
				&& !hero.belongings.equippedWeapon().levelKnown) {
			return DRMin(lvl, (MeleeWeapon) hero.belongings.equippedWeapon(), 0);
		}
		return DRMin(lvl);
	}

	@Override
	public String info() {
		String info = desc();

		// 数值
		if (levelKnown) {
			info += "\n\n" + Messages.get(Armor.class, "curr_absorb", tier, displayBlock(false), displayBlock(true), STRReq());
			if (Dungeon.hero != null && STRReq() > Dungeon.hero.STR()) {
				info += " " + Messages.get(Armor.class, "too_heavy");
			}
		} else {
			info += "\n\n" + Messages.get(Armor.class, "avg_absorb", tier, displayBlock(false), displayBlock(true), STRReq(0));
			if (Dungeon.hero != null && STRReq(0) > Dungeon.hero.STR()) {
				info += " " + Messages.get(Armor.class, "probably_too_heavy");
			}
		}

		// 效果
		String statsInfo = statsInfo();
		if (!statsInfo.equals("")) info += "\n\n" + statsInfo;

		switch (augment) {
			case EVASION:
				info += " " + Messages.get(Armor.class, "evasion");
				break;
			case DEFENSE:
				info += " " + Messages.get(Armor.class, "defense");
				break;
			case NONE:
		}

		boolean showGlyph = glyph != null && (cursedKnown || !glyph.curse());
		if (showGlyph) {
			info += "\n\n" +  Messages.capitalize(Messages.get(Armor.class, "inscribed", glyph.name()));
			if (glyphHardened) info += " " + Messages.get(Armor.class, "glyph_hardened");
			info += " " + glyph.desc();
		} else if (glyphHardened) {
			info += "\n\n" + Messages.get(Armor.class, "hardened_no_glyph");
		}

		if (cursed && isEquipped( Dungeon.hero )) {
			info += "\n\n" + Messages.get(Armor.class, "cursed_worn");
		} else if (cursedKnown && cursed) {
			info += "\n\n" + Messages.get(Armor.class, "cursed");
		}

		BrokenSeal s = checkSeal();
		if (s != null && levelKnown) {
			info += "\n\n" + Messages.get(Armor.class, "seal_attached", s.maxShield(tier, level()));
			if (heldBySeal()) info += "\n\n" + Messages.get(Armor.class, "cracked");
			Glyph g = s.getGlyph();
			if (showGlyph && sameGlyph(g)) {
				info += "\n\n" + Messages.get(Armor.class, "seal_same_glyph", g.name());
			} else if (g != null) {
				info += "\n\n" + Messages.capitalize(Messages.get(BrokenSeal.class, "inscribed", g.name()));
				info += " " + g.desc();
			}
		}

		if (!isIdentified() && cursedKnown && !cursed) {
			if (glyph != null && glyph.curse()) {
				info += "\n\n" + Messages.get(Armor.class, "weak_cursed");
			} else {
				info += "\n\n" + Messages.get(Armor.class, "not_cursed");
			}
		}

		return info + WeaponMatchup.armor(this).description() + ModState.info(this);
	}

	public String statsInfo(){
		return Messages.get(this, "stats_desc");
	}

	@Override
	public Emitter emitter() {
		BrokenSeal s = checkSeal();
		if (s == null) return super.emitter();
		Emitter emitter = new Emitter();
		emitter.pos(ItemSprite.atlasFrame(image).width/2f + 2f, ItemSprite.atlasFrame(image).height/3f);
		emitter.fillTarget = false;
		emitter.pour(Speck.factory( Speck.RED_LIGHT ), 0.6f);
		return emitter;
	}

	@Override
	public Item random() {
		//+0: 75% (3/4)
		//+1: 20% (4/20)
		//+2: 5%  (1/20)
		int n = 0;
		if (Random.Int(4) == 0) {
			n++;
			if (Random.Int(5) == 0) {
				n++;
			}
		}
		level(n);

		//30% chance to be cursed
		//15% chance to be inscribed
		float effectRoll = Random.Float();
		if (effectRoll < 0.3f * ParchmentScrap.curseChanceMultiplier()) {
			inscribe(Glyph.randomCurse());
			cursed = true;
		} else if (effectRoll >= 1f - (0.15f * ParchmentScrap.enchantChanceMultiplier())){
			inscribe();
		}

		return this;
	}

	public int STRReq(){
		if (wornAs != null) return wornAs.STRReq();
		int req2 = STRReq(gearLevel(LevelUse.STRENGTH));
		int req = STRReq(level());
		if(req2 != 0 ){
			req = req2;
		}
		if(hero != null){
			int multi = RingOfKing.strengthModifier(hero);
			RingOfKing ringOfKing = hero.belongings.getItem(RingOfKing.class);
			if(ringOfKing != null){
				if(hero.belongings.armor == this && (hero.belongings.misc instanceof RingOfKing || hero.belongings.ring instanceof RingOfKing)) req = req + multi;
			}
		}
		return req + itemStrengthModifier();
	}

	// 装备自身对力量需求的修正，实战和升级预览共用。
	public int itemStrengthModifier() {
		return (masteryPotionBonus ? -2 : 0) + curseStrReqMod()
				- (ModState.has(this, ModType.EXOSKELETON) ? 1 : 0);
	}

	public int STRReq(int lvl){
		return STRReq(tier, lvl);
	}

	protected static int STRReq(int tier, int lvl){
		lvl = Math.max(0, lvl);

		//strength req decreases at +1,+3,+6,+10,etc.
		return (8 + Math.round(tier * 2)) - (int)(Math.sqrt(8 * lvl + 1) - 1)/2;
	}

	@Override
	public int value() {
		if (checkSeal() != null) return 0;

		int price = 20 * tier;
		if (hasGoodGlyph()) {
			price *= 1.5;
		}
		if (cursedKnown && (cursed || hasCurseGlyph())) {
			price /= 2;
		}
		if (levelKnown && level() > 0) {
			price *= (level() + 1);
		}
		if (price < 1) {
			price = 1;
		}
		return price;
	}

	protected ArmorBuff buff() {
		return null;
	}

	public Armor inscribe( Glyph glyph ) {
		BrokenSeal s = checkSeal();
		if (s != null && hero != null && !hero.hasTalent(Talent.RUNIC_TRANSFERENCE) && sameGlyph(s.storedGlyph())) {
			s.inscribe(null);
		}
		if (this.glyph != null && this.glyph != glyph && Dungeon.hero != null && isEquipped(Dungeon.hero)) {
			this.glyph.onLoss(Dungeon.hero);
		}
		if (glyph == null || !glyph.curse()) curseInfusionBonus = false;
		this.glyph = glyph;
		updateQuickslot();
		if (s != null && s.storedGlyph() == null && hero != null && hero.hasTalent(Talent.RUNIC_TRANSFERENCE)) {
			s.setGlyph(glyph);
		}
		if (glyph != null && isIdentified() && Dungeon.hero != null
				&& Dungeon.hero.isAlive() && Dungeon.hero.belongings.contains(this)){
			Catalog.setSeen(glyph.getClass());
		}
		return this;
	}

	public Armor inscribe() {

		Class<? extends Glyph> oldGlyphClass = glyph != null ? glyph.getClass() : null;
		Glyph gl = Glyph.random( oldGlyphClass );

		return inscribe( gl );
	}

	public boolean hasGlyph(Class<?extends Glyph> type, Char owner) {
		boolean armorHasGlyph=glyph != null && glyph.getClass() == type && owner.buff(MagicImmune.class) == null;
		BrokenSeal s = checkSeal();
		boolean sealHasGlyph = s != null && s.getGlyph() != null && s.getGlyph().getClass() == type && owner.buff(MagicImmune.class) == null;
		return armorHasGlyph||sealHasGlyph;
	}

	//these are not used to process specific glyph effects, so magic immune doesn't affect them
	public boolean hasGoodGlyph(){
		return glyph != null && !glyph.curse();
	}

	public boolean hasCurseGlyph(){
		return glyph != null && glyph.curse();
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return glyph != null && (cursedKnown || !glyph.curse()) ? glyph.glowing() : null;
	}

	public static abstract class Glyph implements Bundlable {

		public void onGain(Char owner) { }

		public void onLoss(Char owner) { }

		public static float genericProcChanceMultiplier( Char defender ){
			float multi = ModEffects.glyphPower(defender);
			if (defender instanceof Hero) {
				com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects.CardGlyphBoost boost =
						((Hero) defender).buff(com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects.CardGlyphBoost.class);
				if (boost != null) {
					multi *= boost.strength();
				}
			}
			return multi;
		}



		public static final Class<?>[] common = new Class<?>[]{
				Obfuscation.class, Swiftness.class, Viscosity.class, Potential.class , SkyWalker.class, Resonance.class};

		public static final Class<?>[] uncommon = new Class<?>[]{
				Brimstone.class, Stone.class, Entanglement.class,
				Repulsion.class, Camouflage.class, Flow.class };

		public static final Class<?>[] rare = new Class<?>[]{
				Affection.class, AntiMagic.class, Thorns.class, Survival.class, HolyLight.class,
				Requiem.class, Profane.class };

		private static final float[] typeChances = new float[]{
				50, //12.5% each
				40, //6.67% each
				10  //3.33% each
		};
		public boolean onSeal=false;

		/** 所属护甲，由 Armor 在绑定时注入，供刻印读取持甲者与等级。 */
		protected Armor armor;

		public static final Class<?>[] curses = new Class<?>[]{
				AntiEntropy.class, Corrosion.class, Displacement.class, Metabolism.class,
				Multiplicity.class, Stench.class, Overgrowth.class, Bulk.class, Swamp.class,
				Heavy.class, Ultralight.class
		};

		public abstract int proc( Armor armor, Char attacker, Char defender, int damage);

		protected float procChanceMultiplier( Char defender ){
			return ModEffects.glyphPower(defender) * defender.sealGlyphMultiplier(getClass());
		}

		// 物品栏只显示已鉴定装备的已知增幅。图鉴和未生效的纹章不能借用当前主甲的数值。
		protected final float descriptionPower() {
			Armor worn = hero == null || hero.belongings == null ? null : hero.belongings.armor();
			if (worn == null || !worn.levelKnown || hero.buff(MagicImmune.class) != null) return 1f;
			BrokenSeal seal = worn.checkSeal();
			if (worn.glyph != this && (seal == null || seal.getGlyph() != this)) return 1f;
			return ModEffects.glyphPower(hero, true) * hero.sealGlyphMultiplier(getClass());
		}

		public String name() {
			if (!curse())
				return name( Messages.get(this, "glyph") );
			else
				return name( Messages.get(Item.class, "curse"));
		}

		public String name( String armorName ) {
			return Messages.get(this, "name", armorName);
		}

		public String desc() {
			return Messages.get(this, "desc");
		}

		public boolean curse() {
			return false;
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			if (bundle.contains("onseal")){
				onSeal=bundle.getBoolean("onseal");
			}
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
			bundle.put("onseal",onSeal);
		}

		public abstract ItemSprite.Glowing glowing();

		@SuppressWarnings("unchecked")
		public static Glyph random( Class<? extends Glyph> ... toIgnore ) {
			switch(Random.chances(typeChances)){
				case 0: default:
					return randomCommon( toIgnore );
				case 1:
					return randomUncommon( toIgnore );
				case 2:
					return randomRare( toIgnore );
			}
		}

		@SuppressWarnings("unchecked")
		public static Glyph randomCommon( Class<? extends Glyph> ... toIgnore ){
			ArrayList<Class<?>> glyphs = new ArrayList<>(Arrays.asList(common));
			glyphs.removeAll(Arrays.asList(toIgnore));
			if (glyphs.isEmpty()) {
				return random();
			} else {
				return (Glyph) Reflection.newInstance(Random.element(glyphs));
			}
		}

		@SuppressWarnings("unchecked")
		public static Glyph randomUncommon( Class<? extends Glyph> ... toIgnore ){
			ArrayList<Class<?>> glyphs = new ArrayList<>(Arrays.asList(uncommon));
			glyphs.removeAll(Arrays.asList(toIgnore));
			if (glyphs.isEmpty()) {
				return random();
			} else {
				return (Glyph) Reflection.newInstance(Random.element(glyphs));
			}
		}

		@SuppressWarnings("unchecked")
		public static Glyph randomRare( Class<? extends Glyph> ... toIgnore ){
			ArrayList<Class<?>> glyphs = new ArrayList<>(Arrays.asList(rare));
			glyphs.removeAll(Arrays.asList(toIgnore));
			if (glyphs.isEmpty()) {
				return random();
			} else {
				return (Glyph) Reflection.newInstance(Random.element(glyphs));
			}
		}

		@SuppressWarnings("unchecked")
		public static Glyph randomCurse( Class<? extends Glyph> ... toIgnore ){
			ArrayList<Class<?>> glyphs = new ArrayList<>(Arrays.asList(curses));
			glyphs.removeAll(Arrays.asList(toIgnore));
			if (glyphs.isEmpty()) {
				return random();
			} else {
				return (Glyph) Reflection.newInstance(Random.element(glyphs));
			}
		}

	}
	public class ArmorBuff extends Buff {

		@Override
		public boolean attachTo( Char target ) {
			if (super.attachTo( target )) {
				//if we're loading in and the hero has partially spent a turn, delay for 1 turn
				if (now() == 0 && cooldown() == 0 && target.cooldown() > 0) spend(TICK);
				return true;
			}
			return false;
		}

		@Override
		public boolean act() {
			spend( TICK );
			return true;
		}

		public int level(){
			return Armor.this.level();
		}

		public int buffedLvl(){
			return Armor.this.buffedLvl();
		}

	}
	@Override
	public void getCurse(boolean extraEffect) {
		if(extraEffect){
			if(glyph != null){
				inscribe(Glyph.randomCurse(glyph.getClass()));
			}else {
				inscribe(Glyph.randomCurse());
			}
		}
		super.getCurse(extraEffect);
	}

	// 护甲和纹章各自存档，读档后同种刻印不再是同一对象。
	public boolean sameGlyph(Glyph other) {
		return glyph != null && other != null && glyph.getClass() == other.getClass();
	}

	public int procLvl() {
		BrokenSeal s = checkSeal();
		return buffedLvl() + (s != null && sameGlyph(s.getGlyph()) ? 1 : 0);
	}
}
