package com.shatteredpixel.shatteredpixeldungeon.ui.changelist;

import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.ui.Component;

import java.util.List;

class ChangeScrollPane extends ScrollPane {

	private final Window window;

	ChangeScrollPane(Window window, int width, int height, List<RenderedTextBlock> pages) {
		super(new Component());
		this.window = window;
		// 纯文本区没有子按钮，拖动不能透传到整窗的轻点关闭区域。
		controller.blockLevel = PointerArea.BLOCK_WHEN_ACTIVE;
		int top = (int) Math.ceil(pages.get(0).top());
		for (RenderedTextBlock page : pages) {
			content.add(page);
			page.maxWidth(width - 4);
			page.setPos(0, 0);
		}
		window.add(this);
		setRect(0, top, width, height - top - 2);
	}

	// 只有正文随页签滚动，每页单独限制滚动距离。
	void showPage(RenderedTextBlock page) {
		content.setSize(width, (float) Math.ceil(page.bottom()) + 1);
		scrollTo(0, 0);
		showThumb();
	}

	@Override
	public void onClick(float x, float y) {
		window.onBackPressed();
	}
}
