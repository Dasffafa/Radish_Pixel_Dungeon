package com.shatteredpixel.shatteredpixeldungeon.items.cards;

import com.watabou.utils.Reflection;
import com.watabou.noosa.Image;
import com.shatteredpixel.shatteredpixeldungeon.tiles.TerrainFeaturesTilemap;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeldCardTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class CardDrawer extends Item {

	public static Image cardIcon(Card card) {
		if (card == null || card.type == null) return new ItemSprite(ItemSpriteSheet.CARD_BLANK);
		if (card.type == CardType.TRAP && card.trapClass != null && Trap.class.isAssignableFrom(card.trapClass)) {
			Trap trap = Reflection.newInstance(card.trapClass.asSubclass(Trap.class));
			if (trap != null) {
				Image tile = TerrainFeaturesTilemap.getTrapVisual(trap);
				if (tile != null) return tile;
			}
		}
		return new ItemSprite(card.type.image);
	}

	// 只有真正拾取镜像时才开放牌组。满包落地、重拾、读档均不能覆盖主线快照。
	public static class Mirror extends CardDrawer {
		@Override
		public boolean collect(Bag container) {
			if (!super.collect(container)) return false;
			if (container.owner instanceof Hero) {
				Hero hero = (Hero) container.owner;
				EscapeCrystal crystal = hero.belongings.getItem(EscapeCrystal.class);
				if (crystal != null && hero.belongings.getItem(Mirror.class) == this) crystal.openMirrorDeck(hero);
			}
			return true;
		}
	}

	public static boolean limitsMelee(Hero hero) {
		return hero != null && hero.hasSubClass(HeroSubClasses.ILLUSIONIST) && CardDeck.available(hero);
	}

	@Override
	public boolean collect(Bag container) {
		if (!super.collect(container)) return false;
		Hero hero = Dungeon.hero;
		// 黑镜需先完成主线牌组封存，再由 openMirrorDeck 同步手牌。
		if (!(this instanceof Mirror) && hero != null && container.owner == hero
				&& hero.cardDeck != null && hero.cardDeck.held != null) {
			HeldCardTracker.sync(hero);
		}
		return true;
	}

	private void recordDrop(Hero hero) {
		// 杂散主动放下的原件已领过。职业物品变身只调用 onDetach，不能占用首次发放。
		if (hero != null && hero.heroClass == HeroClasses.JUMBLE && !(this instanceof Mirror)
				&& !EscapeCrystal.holdsBelongings(hero)) {
			hero.talentRequirementItems.add(CardDrawer.class.getName());
		}
	}

	@Override
	public void doDrop(Hero hero) {
		super.doDrop(hero);
		recordDrop(hero);
	}

	@Override
	protected void onThrow(int cell) {
		recordDrop(curUser);
		super.onThrow(cell);
	}

	@Override
	protected void onDetach() {
		super.onDetach();
		Hero hero = Dungeon.hero;
		if (hero != null && hero.buff(HeldCardTracker.class) != null && !CardDeck.available(hero)) {
			HeldCardTracker.clear(hero);
		}
	}

	public static final String AC_OPEN = "OPEN";
	public static final String AC_DRAW = "DRAW";
	public static final String AC_COMPRESS = "COMPRESS";
	public static final String AC_TRANSFORM = "TRANSFORM";

	{
		image = ItemSpriteSheet.CARD_DRAWER;
		unique = true;
		// 快捷栏点击直接抽卡；查看牌堆请在背包中打开
		defaultAction = AC_DRAW;
		bones = false;
		// 抽卡器是固定独特物品，无需鉴定
		levelKnown = true;
		cursedKnown = true;
	}

	@Override
	public boolean keptThroughLostInventory() {
		// 找回遗失背包会清除一次性保留标记。仍在身上的抽卡器每次复活都可用。
		return true;
	}

	//等级对抽卡器没有任何作用，不让升级卷轴选中它，免得白白浪费一张
	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_OPEN);
		actions.add(AC_DRAW);
		if (hero.hasSubClass(HeroSubClasses.ILLUSIONIST)) {
			if (CardDeck.available(hero)) actions.add(AC_TRANSFORM);
			actions.add(AC_COMPRESS);
		}
		return actions;
	}

	@Override
	public String actionName(String action, Hero hero) {
		switch (action) {
			case AC_OPEN:
			case AC_DRAW:
			case AC_TRANSFORM:
			case AC_COMPRESS:
				return Messages.get(this, "ac_" + action.toLowerCase());
			default:
				return super.actionName(action, hero);
		}
	}

	@Override
	public void execute(Hero hero, String action) {
		if (!CardDeck.available(hero) || !hero.belongings.contains(this)) return;
		super.execute(hero, action);
		if (AC_DROP.equals(action) || AC_THROW.equals(action)) return;
		CardDeck.getOrCreate(hero);

		if (AC_OPEN.equals(action)) {
			GameScene.show(new WndCardDrawer(hero));
		} else if (AC_DRAW.equals(action)) {
			if (drawCard(hero)) {
				hero.spendAndNext(1f);
			}
		} else if (AC_TRANSFORM.equals(action)) {
			beginTransform(hero);
		} else if (AC_COMPRESS.equals(action)) {
			confirmCompress(hero, () -> hero.spendAndNext(1f));
		}
	}

	@Override
	public String status() {
		return "1";
	}

	public static boolean drawCard(Hero hero) {
		return drawCard(hero, false);
	}

	public static boolean autoDraw(Hero hero) {
		return drawCard(hero, true);
	}

	private static boolean drawCard(Hero hero, boolean automatic) {
		// 静止期间英雄拒绝新状态，醒来再一起结算手牌、按钮和冷却。
		if (!CardDeck.available(hero) || !hero.isAlive() || hero.buff(TimekeepersHourglass.timeStasis.class) != null) return false;
		CardDeck deck = CardDeck.getOrCreate(hero);
		if (!deck.canDraw()) {
			if (!automatic) GLog.w(Messages.get(CardDrawer.class, deck.held != null ? "hand_full" : "empty_deck"));
			return false;
		}
		DrawCooldown cd = hero.buff(DrawCooldown.class);
		boolean freeDraw = deck.freeDraws > 0;
		// 只有手动抽卡能提前使用免冷却次数。临时存储槽里的牌不能抽，也不能空扣次数。
		if (cd != null && cd.cooldown() > 0 && (automatic || !freeDraw)) {
			if (!automatic) GLog.w(Messages.get(CardDrawer.class, "cooling", (int) Math.ceil(cd.cooldown())));
			return false;
		}
		Card card = deck.draw();
		if (card == null) return false;
		if (cd != null) cd.detach();
		if (freeDraw) deck.freeDraws--;
		else Buff.affect(hero, DrawCooldown.class, 10f);
		HeldCardTracker.sync(hero);
		ActionIndicator.refresh();
		String trap = card.type == CardType.TRAP && card.trapClass != null && Trap.class.isAssignableFrom(card.trapClass)
				? Messages.get(card.trapClass, "name") : null;
		if (trap != null && !Messages.NO_TEXT_FOUND.equals(trap)) {
			GLog.i(Messages.get(CardDrawer.class, "drew_trap", trap));
		} else {
			GLog.i(Messages.get(CardDrawer.class, "drew", card.name()));
		}
		CardEffects.autoFinale(hero);
		return true;
	}

	public static void reduceCooldown(Hero hero, float amount) {
		DrawCooldown cd = hero.buff(DrawCooldown.class);
		if (cd != null) {
			cd.reduce(amount);
		}
	}

	/** 直接取消抽卡冷却。 */
	public static void cancelCooldown(Hero hero) {
		DrawCooldown cd = hero.buff(DrawCooldown.class);
		if (cd != null) cd.detach();
	}

	public static void beginTransform(Hero hero) {
		if (!hero.hasSubClass(HeroSubClasses.ILLUSIONIST) || !CardDeck.available(hero)) return;
		Card held = hero.cardDeck == null ? null : hero.cardDeck.held;
		if (held == null || held.type != CardType.BLANK) {
			GLog.w(Messages.get(CardDrawer.class, "need_blank"));
			return;
		}
		CardEffects.collectorTransform(hero, held);
	}

	public static void confirmCompress(Hero hero, Runnable onSuccess) {
		if (compressionBlanks(hero) == null) return;
		CardDeck deck = hero.cardDeck;
		GameScene.show(new WndOptions(
				Messages.titleCase(Messages.get(CardDrawer.class, "ac_compress")),
				Messages.get(CardDrawer.class, "compress_prompt"),
				Messages.get(CardDrawer.class, "compress_yes"),
				Messages.get(CardDrawer.class, "compress_no")) {
			private boolean resolved;

			@Override
			protected void onSelect(int index) {
				if (resolved) return;
				resolved = true;
				if (index == 0 && hero.cardDeck == deck && compress(hero)) onSuccess.run();
			}
		});
	}

	private static ArrayList<Card> compressionBlanks(Hero hero) {
		if (hero != Dungeon.hero || !CardDeck.available(hero) || !hero.isAlive()
				|| !hero.hasSubClass(HeroSubClasses.ILLUSIONIST)) return null;
		CardDeck deck = CardDeck.getOrCreate(hero);
		CompressCooldown cd = hero.buff(CompressCooldown.class);
		if (cd != null && cd.cooldown() > 0) {
			GLog.w(Messages.get(CardDrawer.class, "compress_cooling", (int) Math.ceil(cd.cooldown())));
			return null;
		}
		ArrayList<Card> blanks = new ArrayList<>();
		for (Card c : deck.allCards()) {
			if (c.type == CardType.BLANK) blanks.add(c);
		}
		if (blanks.size() < 2) {
			GLog.w(Messages.get(CardDrawer.class, "not_enough_blanks"));
			return null;
		}
		return blanks;
	}

	public static boolean compress(Hero hero) {
		ArrayList<Card> blanks = compressionBlanks(hero);
		if (blanks == null) return false;
		CardDeck deck = hero.cardDeck;
		for (int i = 0; i < 2; i++) {
			Card c = blanks.remove(Random.Int(blanks.size()));
			deck.delete(c);
		}
		if (deck.held == null) {
			HeldCardTracker.clear(hero);
		}
		Card result = CardFactory.randomAttackOrDefense();
		deck.addToDiscard(result);
		Buff.affect(hero, CompressCooldown.class, 300f);
		GLog.i(Messages.get(CardDrawer.class, "compressed", result.name()));
		return true;
	}

	// 抽牌、压缩在 cooldown() 为零时就能再次使用，不加普通状态的末回合偏移。
	private abstract static class DrawerCooldown extends FlavourBuff {
		@Override
		protected String dispTurns() {
			return dispTurns(cooldown());
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString((int) Math.ceil(cooldown()));
		}
	}

	public static class DrawCooldown extends DrawerCooldown {
		{
			type = buffType.NEUTRAL;
		}

		@Override
		public String icon() {
			return BuffIndicator.DRAW_COOLDOWN;
		}

		public void reduce(float amount) {
			if (cooldown() <= amount) {
				detach();
			} else {
				spend(-amount);
			}
		}
	}

	public static class CompressCooldown extends DrawerCooldown {
		{
			type = buffType.NEUTRAL;
		}

		@Override
		public String icon() {
			return BuffIndicator.COMPRESS_COOLDOWN;
		}
	}
}
