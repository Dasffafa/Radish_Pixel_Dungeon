package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.custom.dict.Dict;
import com.shatteredpixel.shatteredpixeldungeon.custom.dict.DictBook;
import com.shatteredpixel.shatteredpixeldungeon.custom.dict.DictionaryJournal;
import com.shatteredpixel.shatteredpixeldungeon.custom.messages.M;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndScrollTitledMessage;
import com.watabou.noosa.ui.Component;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class GuideText implements Scenario {
	public String describe() { return "逐项核对神秘指南列表、正文、长文滚动及背水一战计时"; }

	private ScrollPane detail;

	private boolean readable(String s) {
		return s != null && !s.trim().isEmpty() && !s.contains(Messages.NO_TEXT_FOUND)
				&& !s.toLowerCase(Locale.ROOT).startsWith("m:") && !s.contains("\uFFFD")
				&& !s.contains("\\n") && !s.contains("%s") && !s.contains("%d");
	}

	private void checkList(H h, Languages lang) {
		Messages.setup(lang);
		boolean zh = lang == Languages.CHINESE;
		h.check(new DictBook().desc().contains("2.1.4") && Dict.description("info_intro").contains("2023"),
				"入口及版本说明标出旧版资料");
		LockedFloor lock = new LockedFloor();
		lock.addTime(99);
		h.check(lock.desc().contains("50") && !lock.desc().contains("49.00") && readable(lock.desc())
				&& (float) Reflect.get(lock, "left") == 50f, "计时最多补至 50 回合");
		lock.removeTime(49.5f);
		h.check(!lock.regenOn() && lock.desc().contains("0.5"), "不足一回合时暂停回复");
		Set<String> keys = new HashSet<>();
		for (DictionaryJournal group : DictionaryJournal.values()) keys.addAll(group.keyList());
		int count = keys.size();
		DictBook.WndDict window = new DictBook.WndDict();
		GameScene.show(window);
		List<?> children = Reflect.get(window, "members");
		DictBook.DictTab tab = null;
		for (Object child : children) if (child instanceof DictBook.DictTab) tab = (DictBook.DictTab) child;
		h.require(tab != null, "指南有分类页");
		RedButton[] buttons = Reflect.get(tab, "itemButtons");
		String[] sprites = Reflect.getStatic(DictBook.DictTab.class, "spriteNames");
		Set<String> seen = new HashSet<>();
		h.check(buttons.length == sprites.length, "分类数量和图标一致");
		for (String sprite : sprites) {
			h.check(!ItemSpriteSheet.SOMETHING.equals(sprite) && ItemSprite.atlasFrame(sprite) != null
					&& seen.add(sprite), "分类有独立图标 " + sprite);
		}
		for (RedButton button : buttons) {
			h.check(button.icon().width() > 0 && button.icon().x >= button.left() + 0.5f
					&& button.icon().x + button.icon().width() <= button.right() - 0.5f, "图标不挤入相邻分类");
			Reflect.call(button, "onClick", new Class<?>[0]);
			List<Component> rows = Reflect.get(tab, "items");
			h.check(!rows.isEmpty(), "分类有条目");
			for (Component row : rows) {
				String key = Reflect.get(row, "k");
				RenderedTextBlock title = Reflect.get(row, "label");
				String body = Dict.description(key);
				h.check(keys.remove(key) && readable(title.text()) && readable(body)
						&& title.text().equals(M.TL(Dict.class, key)), lang + " " + key + " 标题与正文");
				h.check(title.right() <= row.right() + 0.5f && title.top() >= row.top()
						&& title.bottom() <= row.bottom() + 0.5f, lang + " " + key + " 标题尺寸 "
						+ title.width() + " x " + title.height());
				RenderedTextBlock text = PixelScene.renderTextBlock(6);
				text.text(body, 120);
				h.check(text.width() <= 120.5f && text.height() > 0, lang + " " + key + " 正文宽 " + text.width());
				text.destroy();
			}
		}
		h.check(keys.isEmpty() && count >= 263, lang + " 遍历 " + count + " 条，遗漏 " + keys);
		h.check(Dict.description("ring_furor").contains("80%") && Dict.description("ring_tenacity").contains("0.944")
				&& Dict.description("ring_shoot").contains("1.1"), "戒指说明");
		h.check(Dict.description("mob_imp").contains(zh ? "交还雕像" : "Hand over the statue")
				&& Dict.description("info_food").contains("700"), "宝库和饱食度");
		h.note(lang + " guide rows=" + count + " tabs=" + buttons.length);
	}

	private void showLongPage(H h) {
		String key = "duelist_ability";
		WndScrollTitledMessage wnd = new WndScrollTitledMessage(new ItemSprite(ItemSpriteSheet.WEAPON_HOLDER),
				M.TL(Dict.class, key), Dict.description(key), 152, Chrome.Type.WINDOW);
		GameScene.show(wnd);
		detail = null;
		List<?> children = Reflect.get(wnd, "members");
		for (Object child : children) if (child instanceof ScrollPane) detail = (ScrollPane) child;
		h.require(detail != null && detail.content().height() > detail.height(), "长正文需要滚动");
	}

	public void run(H h) {
		Arena.start(h);
		for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
			h.world("神秘指南 " + lang, () -> checkList(h, lang));
			h.frames(20);
			h.screenshot(lang.name() + "-list");
			h.closeWindows();
			h.world("打开长正文", () -> showLongPage(h));
			h.frames(20);
			h.screenshot(lang.name() + "-top");
			h.world("滚至末行", () -> {
				detail.setScrollY(detail.content().height());
				h.check(detail.content().camera.scroll.y + detail.height() >= detail.content().height() - 1,
						"最后一行能滚进视口");
			});
			h.frames(12);
			h.screenshot(lang.name() + "-bottom");
			h.closeWindows();
		}
	}
}
