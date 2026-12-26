package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeldCardTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.ArrayList;
import java.util.HashSet;

public class CardFaces implements Scenario {
	public String describe() { return "每种卡有独立图标，实测双语牌堆、抽卡器、手牌按钮和详情"; }

	private boolean valid(String text) {
		return !text.isEmpty() && !text.contains(Messages.NO_TEXT_FOUND) && !text.startsWith("Ms:") && !text.contains("%s");
	}

	@Override public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		Hero hero = Dungeon.hero;
		for (Languages language : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
			h.world("检查卡面", () -> {
				Messages.setup(language);
				HashSet<String> ids = new HashSet<>();
				hero.cardDeck.drawPile.clear();
				for (CardType type : CardType.values()) {
					Card card = new Card(type);
					hero.cardDeck.addToBottom(card);
					ItemSprite icon = new ItemSprite(type.image);
					h.check(ids.add(type.image) && icon.width() > 0 && icon.height() > 0, "独立卡面 " + type);
					h.check(valid(card.name()) && valid(card.desc()), language + " 名称和说明 " + type);
					WndTitledMessage message = new WndTitledMessage(icon, card.name(), card.desc());
					h.check(message.camera.height <= PixelScene.uiCamera.height
							&& message.camera.width <= PixelScene.uiCamera.width, "竖屏详情不溢出 " + type);
					message.destroy();
				}
				hero.cardDeck.held = new Card(CardType.IDENTIFY);
				HeldCardTracker.sync(hero);
				GameScene.show(new WndCardDrawer(hero));
			});
			h.frames(12);
			h.screenshot(language + "-drawer");
			WndCardDrawer drawer = h.findWindow(WndCardDrawer.class);
			h.require(drawer != null, "打开抽卡器");
			h.input("展开牌堆", () -> Reflect.call(drawer, "openPile", new Class[]{ArrayList.class, String.class},
					hero.cardDeck.drawPile, Messages.get(WndCardDrawer.class, "draw_pile")));
			h.frames(12);
			h.screenshot(language + "-pile");
			h.closeWindows();
			for (CardType type : new CardType[]{CardType.IDENTIFY, CardType.SMALL_RATION}) {
				Card card = new Card(type);
				h.world("检查说明", () -> GameScene.show(new WndTitledMessage(
						new ItemSprite(type.image), card.name(), card.desc())));
				h.frames(12);
				h.screenshot(language + "-" + type);
				h.closeInfoWindows();
			}
		}
	}
}
