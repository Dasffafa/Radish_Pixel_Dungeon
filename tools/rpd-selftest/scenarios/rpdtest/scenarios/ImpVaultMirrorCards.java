package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeldCardTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardTargeter;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCardSelect;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.noosa.Gizmo;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ImpVaultMirrorCards implements Scenario {
	public String describe() { return "黑镜抽卡器满包掉落、临时开牌、返程恢复原牌组"; }

	static void prepare(H h, int storageTurns) {
		h.newGame(HeroClasses.CARDTRICKSTER, "RPDTEST");
		h.world("收藏家带牌组进库", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.ILLUSIONIST;
			Talent.initSubclassTalents(hero);
			CardDeck deck = CardDeck.getOrCreate(hero);
			deck.held = new Card(CardType.ATTACK, 23);
			deck.drawPile.clear();
			deck.addToTop(new Card(CardType.BLANK));
			deck.addToTop(new Card(CardType.DEFENSE, 11));
			deck.freeDraws = 2;
			if (storageTurns > 0) {
				deck.stored.add(new Card(CardType.SPIN));
				Buff.affect(hero, CardEffects.CardStorage.class, storageTurns);
			}
			HeldCardTracker.sync(hero);
		});
		ImpVault.enterFromMain(h, 23);
		h.saveAndReload();
	}

	private RedButton button(Window window, String label) {
		List<Gizmo> children = Reflect.get(window, "members");
		for (Gizmo child : children) {
			if (child instanceof ScrollPane && window instanceof WndCardDrawer) {
				children = Reflect.get(((ScrollPane)child).content(), "members");
				break;
			}
		}
		for (Gizmo child : children) {
			if (child instanceof RedButton && ((RedButton)child).text().equals(label)) {
				return (RedButton) child;
			}
		}
		throw new AssertionError("缺少按钮 " + label);
	}

	private void clickButton(Window window, String label) {
		RedButton target = button(window, label);
		if (!target.active) throw new AssertionError("按钮不可用 " + label);
		Reflect.call(target, "onClick", new Class<?>[0]);
	}

	private void checkStoredButton(H h, boolean playable) {
		h.input("检查主线存储卡", () -> {
			Hero hero = Dungeon.hero;
			if (playable) {
				hero.cardDeck.playDone(hero.cardDeck.held);
				HeldCardTracker.sync(hero);
			}
			hero.belongings.getItem(CardDrawer.class).execute(hero, CardDrawer.AC_OPEN);
		});
		h.frames(4);
		WndCardDrawer drawer = h.findWindow(WndCardDrawer.class);
		h.require(drawer != null, "出库后可打开主线抽卡器");
		h.check(h.get(() -> button(drawer, Messages.get(WndCardDrawer.class, "stored_card",
				Dungeon.hero.cardDeck.stored.get(0).name())).active == playable), "有手牌时禁用存储卡，空手时可用");
		h.screenshot(playable ? "empty-hand" : "full-hand");
		h.closeWindows();
	}

	private void collectInVault(H h) {
		Hero hero = Dungeon.hero;
		CardDrawer drawer = h.get(() -> hero.belongings.getItem(CardDrawer.class));
		Card held = hero.cardDeck.held;
		Sword sword = h.give(new Sword());
		float cooldown = hero.cooldown();
		h.use(drawer, CardDrawer.AC_TRANSFORM);
		h.frames(6);
		WndBag first = h.findWindow(WndBag.class);
		h.require(first != null, "抽卡器打开库内收录");
		h.screenshot("vault-collect");
		h.input("取消收录", first::onBackPressed);
		h.frames(4);
		h.check(h.get(() -> hero.cardDeck.held == held && held.type == CardType.BLANK
				&& hero.belongings.contains(sword) && hero.cooldown() == cooldown), "取消不消耗回合、装备和空白卡");

		h.input("空白卡指定自身", () -> CardEffects.play(hero, held, hero.pos));
		h.frames(5);
		WndBag bag = h.findWindow(WndBag.class);
		h.require(bag != null, "空白卡也能打开背包");
		h.world("选择期间丢下镜像", () -> {
			WndBag.ItemSelector selector = Reflect.get(bag, "selector");
			h.require(selector.itemSelectable(sword), "可收录宝库武器");
			bag.hide();
			drawer.detachAll(hero.belongings.backpack);
			selector.onSelect(sword);
			h.check(held.type == CardType.BLANK && hero.belongings.contains(sword)
					&& !CardTargeter.isValidTarget(hero, held, hero.pos), "重新封存后旧选择无效");
			h.require(drawer.collect(), "重拾镜像");
		});
		h.use(drawer, CardDrawer.AC_TRANSFORM);
		h.frames(5);
		WndBag current = h.findWindow(WndBag.class);
		h.require(current != null, "重拾后重新选择装备");
		h.world("收录和重复回调", () -> {
			WndBag.ItemSelector selector = Reflect.get(current, "selector");
			current.hide();
			sword.cursed = true;
			selector.onSelect(sword);
			h.check(hero.belongings.contains(sword) && held.type == CardType.BLANK, "确认时重新核对诅咒");
			sword.cursed = false;
			selector.onSelect(sword);
			selector.onSelect(hero.belongings.armor);
			h.check(hero.cardDeck.held == held && held.type == CardType.ATTACK && hero.cardDeck.count(CardType.BLANK) == 19
					&& !hero.belongings.contains(sword) && hero.belongings.armor instanceof ClothArmor
					&& drawer.actions(hero).contains(CardDrawer.AC_TRANSFORM), "仅转换一次，牌组总数不变，可继续收录");
		});
	}

	private void deleteInVault(H h) {
		h.input("打开镜像抽卡器", () -> {
			Hero hero = Dungeon.hero;
			hero.belongings.getItem(CardDrawer.class).execute(hero, CardDrawer.AC_OPEN);
		});
		h.frames(5);
		WndCardDrawer drawer = h.findWindow(WndCardDrawer.class);
		h.require(drawer != null, "打开抽卡器面板");
		h.check(h.get(() -> drawer.camera.height <= PixelScene.uiCamera.height), "抽卡器高度 "
				+ drawer.camera.height + " / " + PixelScene.uiCamera.height);
		h.screenshot("drawer");
		h.input("点删卡", () -> clickButton(drawer, Messages.get(WndCardDrawer.class, "delete", 1)));
		h.frames(5);
		WndCardSelect select = h.findWindow(WndCardSelect.class);
		h.require(select != null, "打开删卡列表");
		h.check(h.get(() -> select.camera.height <= PixelScene.uiCamera.height), "删卡列表完整可见");
		h.check(h.get(() -> {
			String text = Messages.get(WndCardDrawer.class, "delete_vault_desc");
			for (Gizmo child : Reflect.<List<Gizmo>>get(select, "members")) {
				if (child instanceof RenderedTextBlock && ((RenderedTextBlock)child).text().equals(text)) return !text.contains("!!!");
			}
			return false;
		}), "删卡提示只在宝库内生效");
		h.screenshot("delete");
		h.input("删除手持的收录卡", () -> {
			List<RedButton> buttons = Reflect.get(select, "buttons");
			Reflect.call(buttons.get(buttons.size() - 1), "onClick", new Class<?>[0]);
			clickButton(select, Messages.get(WndCardSelect.class, "confirm"));
		});
		h.frames(5);
		h.check(h.get(() -> Dungeon.hero.cardDeck.held == null && Dungeon.hero.cardDeck.deletesLeft == 0
				&& Dungeon.hero.cardDeck.count(CardType.BLANK) == 19), "实际删卡并消耗次数");
		WndCardDrawer refreshed = h.findWindow(WndCardDrawer.class);
		h.require(refreshed != null, "删卡后回到面板");
		h.input("关闭面板", refreshed::onBackPressed);
		h.frames(4);
	}

	public void run(H h) {
		prepare(h, 30);
		h.check(h.get(() -> Dungeon.hero.buff(CardEffects.CardStorage.class) != null), "进库不丢失存储计时");
		h.world("领之前塞满背包", () -> {
			Hero hero = Dungeon.hero;
			// 两点精简已用过一次，镜像只应剩一次。
			hero.talents.get(2).put(Talent.STREAMLINE, 2);
			hero.cardDeck.deletesLeft = 1;
			Bag pack = hero.belongings.backpack;
			int free = pack.capacity() - pack.items.size();
			for (int i = 0; i < free; i++) h.require(new ClothArmor().collect(), "填充装备");
			h.require(ImpVaultMirror.mirror().reward instanceof CardDrawer.Mirror
					&& !pack.canHold(ImpVaultMirror.mirror().reward), "背包已满，镜中为抽卡器");
		});
		ImpVaultMirror.claim(h);
		h.saveAndReload();
		h.world("捡起之前仍封存", () -> {
			Hero hero = Dungeon.hero;
			Heap heap = Dungeon.level.heaps.get(hero.pos);
			h.require(heap != null && heap.peek() instanceof CardDrawer.Mirror && ImpVaultMirror.mirror().reward == null,
					"落地的镜像读档后保留且镜子已空");
			h.check(CardDeck.sealedInVault(hero) && !(ActionIndicator.action instanceof HeldCardTracker), "满包掉地不开放手牌");
			h.check(!CardDrawer.limitsMelee(hero) && !CardDrawer.autoDraw(hero), "镜像落地，宝库内近战正常且不能抽牌");
			for (ClothArmor dummy : hero.belongings.getAllItems(ClothArmor.class)) dummy.detachAll(hero.belongings.backpack);
		});
		h.tap(h.get(() -> Dungeon.hero.pos));
		h.waitReady();
		h.require(h.get(() -> !CardDeck.sealedInVault(Dungeon.hero) && Dungeon.hero.cardDeck.held != null
				&& ActionIndicator.action instanceof HeldCardTracker), "实际拾取后自动抽第一张临时卡");
		h.screenshot("draw");
		h.world("库内没有主线手牌和收录的装备", () -> {
			Hero hero = Dungeon.hero;
			CardDeck deck = hero.cardDeck;
			CardDrawer drawer = hero.belongings.getItem(CardDrawer.class);
			h.check(drawer instanceof CardDrawer.Mirror && drawer.actions(hero).contains(CardDrawer.AC_TRANSFORM)
					&& !ImpVaultMirror.canKeep(drawer), "拾取镜像可收录装备，抽卡器不能带出宝库");
			h.require(deck.totalSize() == 20 && deck.count(CardType.BLANK) == 20
					&& deck.deletesLeft == 1 && deck.freeDraws == 0, "20 张空白卡及剩余次数，不复制装备卡或免费抽牌");
			h.check(CardTargeter.isValidTarget(hero, deck.held, hero.pos), "可用空白卡选择自己收录");
			h.check(CardDrawer.limitsMelee(hero), "持有镜像时近战受限");
		});
		collectInVault(h);
		h.saveAndReload();
		h.world("库内读档保持当前进度", () -> {
			Hero hero = Dungeon.hero;
			h.check(hero.belongings.getAllItems(CardDrawer.class).size() == 1 && !CardDeck.sealedInVault(hero)
					&& hero.cardDeck.held.type == CardType.ATTACK && hero.cardDeck.held.gearTier == 3
					&& hero.cardDeck.freeDraws == 0
					&& ActionIndicator.action instanceof HeldCardTracker, "只保留镜像和当前手牌");
			CardDrawer drawer = hero.belongings.getItem(CardDrawer.class);
			drawer.detachAll(hero.belongings.backpack);
			h.check(CardDeck.sealedInVault(hero) && !(ActionIndicator.action instanceof HeldCardTracker), "移除镜像后重新封存");
			h.check(!CardDrawer.limitsMelee(hero), "放下镜像恢复正常近战");
			h.check(drawer.collect() && !CardDeck.sealedInVault(hero) && CardDrawer.limitsMelee(hero), "再次拾取可继续使用");
		});
		deleteInVault(h);
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.cardDeck.count(CardType.BLANK) == 19
				&& Dungeon.hero.cardDeck.deletesLeft == 0), "读档不重建牌组或返还已用次数");
		ImpVault.takeStatue(h);
		ImpVault.leave(h);
		h.saveAndReload();
		h.world("主线恢复封存状态", () -> {
			Hero hero = Dungeon.hero;
			h.check(hero.buff(CardEffects.CardStorage.class) != null && hero.cardDeck.stored.size() == 1
					&& hero.cardDeck.stored.get(0).type == CardType.SPIN, "尚未到期的存储卡仍在原槽内");
			h.check(ImpVaultCards.originalHand(hero.cardDeck) && hero.cardDeck.deletesLeft == 1,
					"手牌、牌序、删卡及抽卡次数恢复到进库前，不被二次拾取覆盖");
			CardDrawer drawer = hero.belongings.getItem(CardDrawer.class);
			h.check(hero.belongings.getAllItems(CardDrawer.class).size() == 1 && !(drawer instanceof CardDrawer.Mirror)
					&& Dungeon.quickslot.getItem(0) == drawer && ActionIndicator.action instanceof HeldCardTracker,
					"主线只有原件，快捷键和出牌按钮正常");
		});
		checkStoredButton(h, false);
		checkStoredButton(h, true);
	}
}
