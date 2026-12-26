package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;

/** 检视、删卡与换位共用的牌堆列表。 */
public class WndCardSelect extends Window {

	public interface Listener {
		void onSelect(ArrayList<Card> selected);
	}

	private static final int MARGIN = 4;
	private static final int BUTTON_HEIGHT = 18;
	private static final int ROW_HEIGHT = 20;
	private static final int MAX_LIST_HEIGHT = 110;

	private final ArrayList<Card> selected = new ArrayList<>();
	private final int maxSelect;
	private final int minSelect;
	private final RedButton confirm;
	private final boolean multi;
	private final Listener listener;
	private final ArrayList<CardButton> buttons = new ArrayList<>();

	private ScrollPane pane;
	private boolean paneSized;
	private int paneX, paneY, paneW, paneH;

	public WndCardSelect(String title, String desc, ArrayList<Card> cards,
	                     int maxSelect, boolean multi, Listener listener) {
		this(title, desc, cards, 0, maxSelect, multi, listener);
	}

	public WndCardSelect(String title, String desc, ArrayList<Card> cards,
	                     int minSelect, int maxSelect, Listener listener) {
		this(title, desc, cards, minSelect, maxSelect, maxSelect > 1, listener);
	}

	private WndCardSelect(String title, String desc, ArrayList<Card> cards,
	                      int minSelect, int maxSelect, boolean multi, Listener listener) {
		this.minSelect = minSelect;
		this.maxSelect = Math.max(1, maxSelect);
		this.multi = multi;
		this.listener = listener;

		int width = Math.min(160, PixelScene.uiCamera.width - chrome.marginHor());
		int inner = width - MARGIN * 2;

		RenderedTextBlock heading = PixelScene.renderTextBlock(title, 9);
		heading.hardlight(TITLE_COLOR);
		heading.maxWidth(inner);
		heading.setPos(MARGIN, MARGIN);
		add(heading);

		float pos = heading.bottom() + MARGIN;
		RenderedTextBlock info = PixelScene.renderTextBlock(desc, 6);
		info.maxWidth(inner);
		info.setPos(MARGIN, pos);
		add(info);
		pos = info.bottom() + MARGIN;

		Component content = new Component();
		float y = 0;
		for (Card card : cards) {
			if (card == null || card.type == null) continue;
			CardButton button = new CardButton(card, minSelect > 0 ? (buttons.size() + 1) + ". " : "");
			button.setRect(0, y, inner, BUTTON_HEIGHT);
			content.add(button);
			buttons.add(button);
			y += ROW_HEIGHT;
		}
		content.setSize(inner, Math.max(y, BUTTON_HEIGHT));

		int available = PixelScene.uiCamera.height - chrome.marginVer() - BUTTON_HEIGHT - 2 * MARGIN - (int) Math.ceil(pos);
		int listHeight = (int) Math.max(BUTTON_HEIGHT, Math.min(available, Math.min(MAX_LIST_HEIGHT, y)));
		pane = new ScrollPane(content);
		paneX = MARGIN;
		paneY = (int) pos;
		paneW = inner;
		paneH = listHeight;
		// ScrollPane.layout 需要 camera()；窗口尚未挂到场景时 camera 为 null，延后到 update()
		add(pane);
		pos += listHeight + MARGIN;

		confirm = new RedButton(Messages.get(this, "confirm")) {
			@Override
			protected void onClick() {
				if (selected.size() < minSelect) return;
				if (listener != null) listener.onSelect(new ArrayList<>(selected));
				hide();
			}
		};
		confirm.enable(minSelect == 0);
		confirm.setRect(MARGIN, pos, inner / 2f - 1, BUTTON_HEIGHT);
		add(confirm);

		RedButton cancel = new RedButton(Messages.get(this, "cancel")) {
			@Override
			protected void onClick() {
				hide();
			}
		};
		cancel.setRect(confirm.right() + 2, pos, inner / 2f - 1, BUTTON_HEIGHT);
		add(cancel);

		resize(width, (int) (cancel.bottom() + MARGIN));
	}

	@Override
	public void update() {
		super.update();
		// 窗口挂到场景之前 camera() 为 null，ScrollPane.layout 会 NPE
		if (!paneSized && pane != null && camera() != null) {
			pane.setRect( paneX, paneY, paneW, paneH );
			paneSized = true;
		}
	}

	private class CardButton extends RedButton {
		private final Card card;

		CardButton(Card card, String prefix) {
			super(prefix + card.name() + (card.power > 1 ? " +" + (card.power - 1) : ""), 6);
			this.card = card;
			if (card.type == CardType.TRAP) icon(CardDrawer.cardIcon(card));
		}

		@Override
		protected void onClick() {
			if (selected.remove(card)) {
				confirm.enable(selected.size() >= minSelect);
				alpha(1f);
				return;
			}
			if (!multi) {
				selected.clear();
				for (CardButton b : buttons) b.alpha(1f);
			}
			if (selected.size() >= maxSelect) {
				if (!multi) selected.clear();
				else return;
			}
			selected.add(card);
			confirm.enable(selected.size() >= minSelect);
			alpha(0.55f);
		}
	}
}
