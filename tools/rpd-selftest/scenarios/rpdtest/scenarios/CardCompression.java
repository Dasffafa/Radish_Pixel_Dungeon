package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeldCardTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardFactory;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUseItem;
import com.watabou.noosa.Gizmo;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.List;

public class CardCompression implements Scenario {
	public String describe() { return "收藏家压缩空白卡的两个入口、取消、冷却和旧弹窗"; }

	private void tap(H h, Window window, Class<?> owner, String key) {
		Feedback_ChallengeTouch.tap(h, h.get(() -> {
			String text = Messages.get(owner, key);
			List<Gizmo> controls = Reflect.get(window, "members");
			for (Gizmo control : controls) {
				if (control instanceof RedButton && ((RedButton)control).text().equals(text)) {
					RedButton button = (RedButton)control;
					h.require(button.active && button.reqHeight() <= button.height(), "可点且未截字 " + text);
					return button.camera().cameraToScreen(button.centerX(), button.centerY());
				}
			}
			throw new AssertionError("没有按钮 " + key);
		}));
		h.frames(8);
	}

	private WndOptions open(H h, boolean panel) {
		Hero hero = Dungeon.hero;
		h.input("从抽卡器" + (panel ? "牌组" : "物品") + "打开", () -> {
			CardDrawer drawer = hero.belongings.getItem(CardDrawer.class);
			if (panel) drawer.execute(hero, CardDrawer.AC_OPEN);
			else GameScene.show(new WndUseItem(null, drawer));
		});
		h.frames(10);
		if (panel) {
			WndCardDrawer drawer = h.findWindow(WndCardDrawer.class);
			h.require(drawer != null, "抽卡器面板");
			h.screenshot("drawer-" + Messages.lang());
			tap(h, drawer, WndCardDrawer.class, "compress");
		} else {
			WndUseItem item = h.findWindow(WndUseItem.class);
			h.require(item != null, "抽卡器物品详情");
			h.check(h.get(() -> item.camera.width <= PixelScene.uiCamera.width
					&& item.camera.height <= PixelScene.uiCamera.height), "详情和底部动作完整显示");
			h.screenshot("item-" + Messages.lang());
			tap(h, item, CardDrawer.class, "ac_compress");
		}
		WndOptions dialog = h.findWindow(WndOptions.class);
		h.require(dialog != null, "弹出确认窗口");
		h.check(h.get(() -> dialog.camera.width <= PixelScene.uiCamera.width
				&& dialog.camera.height <= PixelScene.uiCamera.height), "确认框完整显示");
		return dialog;
	}

	private void checkUnspent(H h, float start, Card hand) {
		h.world("手牌和资源", () -> {
			Hero hero = Dungeon.hero;
			h.check(hero.cardDeck.held == hand && hero.cardDeck.count(CardType.BLANK) == 2
					&& hero.cardDeck.totalSize() == 3 && hero.buff(CardDrawer.CompressCooldown.class) == null
					&& start == Statistics.duration + Actor.now(), "确认前或取消不扣卡、不计时");
		});
	}

	@Override public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
			boolean panel = lang == Languages.CHINESE;
			h.world("只留两张空白卡", () -> {
				Messages.setup(lang);
				Hero hero = Dungeon.hero;
				hero.subClass = HeroSubClasses.ILLUSIONIST;
				CardDrawer.CompressCooldown cd = hero.buff(CardDrawer.CompressCooldown.class);
				if (cd != null) cd.detach();
				CardDeck deck = hero.cardDeck = new CardDeck();
				deck.held = panel ? CardFactory.blank() : CardFactory.rigid();
				deck.addToTop(panel ? CardFactory.rigid() : CardFactory.blank());
				deck.addToTop(CardFactory.blank());
				HeldCardTracker.sync(hero);
			});
			Card hand = Dungeon.hero.cardDeck.held;
			float start = h.get(() -> Statistics.duration + Actor.now());
			WndOptions dialog = open(h, panel);
			h.screenshot("confirm-" + lang);
			checkUnspent(h, start, hand);
			if (panel) tap(h, dialog, CardDrawer.class, "compress_no");
			else h.input("返回", dialog::onBackPressed);
			h.frames(5);
			h.check(h.findWindow(WndOptions.class) == null && (h.findWindow(WndCardDrawer.class) != null) == panel,
					"取消回到原界面");
			h.closeWindows();
			checkUnspent(h, start, hand);

			WndOptions again = open(h, panel);
			tap(h, again, CardDrawer.class, "compress_yes");
			h.input("重复回调", () -> Reflect.call(again, "onSelect", new Class<?>[]{int.class}, 0));
			h.check((h.findWindow(WndCardDrawer.class) != null) == panel, "只刷新原有面板");
			h.closeWindows();
			h.waitReady();
			h.world("核对结算", () -> {
				Hero hero = Dungeon.hero;
				CardDeck deck = hero.cardDeck;
				h.check(deck.count(CardType.ATTACK) + deck.count(CardType.DEFENSE) == 1
						&& deck.count(CardType.BLANK) == 0 && deck.count(CardType.RIGID) == 1
						&& deck.totalSize() == 2, "两张空白卡只换一张攻击或防御卡");
				h.check(panel ? deck.held != hand : deck.held == hand, "只消耗选中的空白手牌");
				h.check(hero.buff(CardDrawer.CompressCooldown.class) != null
						&& Math.abs(Statistics.duration + Actor.now() - start - 1) < .01f, "启动冷却且只花一回合");
			});
			h.saveAndReload();
			h.world("读档后补足空白卡", () -> {
				Hero hero = Dungeon.hero;
				h.check(hero.cardDeck.totalSize() == 2 && hero.buff(CardDrawer.CompressCooldown.class) != null,
						"读档不重复发卡且冷却保留");
				hero.cardDeck.addToTop(CardFactory.blank());
				hero.cardDeck.addToTop(CardFactory.blank());
			});
			h.use(Dungeon.hero.belongings.getItem(CardDrawer.class), CardDrawer.AC_COMPRESS);
			h.check(h.findWindow(WndOptions.class) == null && Dungeon.hero.cardDeck.totalSize() == 4, "冷却时不询问");
		}

		h.world("只留一张空白卡", () -> {
			Hero hero = Dungeon.hero;
			hero.buff(CardDrawer.CompressCooldown.class).detach();
			hero.cardDeck.drawPile.remove(hero.cardDeck.drawPile.size() - 1);
		});
		h.use(Dungeon.hero.belongings.getItem(CardDrawer.class), CardDrawer.AC_COMPRESS);
		h.check(h.findWindow(WndOptions.class) == null && Dungeon.hero.cardDeck.totalSize() == 3, "不足两张时不询问");
		h.world("补一张", () -> Dungeon.hero.cardDeck.addToTop(CardFactory.blank()));
		open(h, false);
		h.input("牌组已切换", () -> Dungeon.hero.cardDeck = CardDeck.starterDeck());
		h.chooseOption(0);
		h.check(Dungeon.hero.cardDeck.totalSize() == 20 && Dungeon.hero.buff(CardDrawer.CompressCooldown.class) == null,
				"旧弹窗不能压缩另一副牌");
	}
}
