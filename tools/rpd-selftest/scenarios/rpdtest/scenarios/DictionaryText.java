package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.custom.dict.Dict;
import com.shatteredpixel.shatteredpixeldungeon.custom.messages.M;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndScrollTitledMessage;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.List;

public class DictionaryText implements Scenario {

	public String describe() { return "测试手册的附魔与刻印分类、说明、随机数和竖屏滚动"; }

	private void checkGroup(H h, String prefix, Class<?>[][] groups, float[] weights) {
		for (int i = 0; i < groups.length; i++) {
			String key = prefix + (i+1);
			String body = Dict.description(key);
			h.check(!M.TL(Dict.class, key).startsWith("m:") && !body.contains(Messages.NO_TEXT_FOUND)
					&& !body.startsWith("m:") && !body.contains("%s") && !body.contains("%%"), key + " 手册标题与正文");
			if (i < weights.length) {
				h.check(body.contains((int)weights[i] + "%"), key + " 标出的组概率与当前权重一致");
			}
			for (Class<?> type : groups[i]) {
				String effect = Messages.get(type, "desc");
				h.check(!effect.isEmpty() && body.contains(effect), key + " 包含 " + type.getSimpleName());
			}
		}
	}

	private WndScrollTitledMessage window;

	public void run(H h) {
		Arena.start(h, HeroClasses.WARRIOR);
		h.world("逐组核对手册", () -> {
			Random.pushGenerator(738L);
			int first = Random.Int(1000000);
			Random.popGenerator();
			Random.pushGenerator(738L);
			try {
				for (Languages language : new Languages[]{Languages.ENGLISH, Languages.CHINESE}) {
					Messages.setup(language);
					checkGroup(h, "weapon_ench", new Class<?>[][]{Enchantment.common, Enchantment.uncommon,
							Enchantment.rare, Enchantment.curses}, Enchantment.typeChances);
					checkGroup(h, "armor_glyph_", new Class<?>[][]{Glyph.common, Glyph.uncommon,
							Glyph.rare, Glyph.curses}, Reflect.getStatic(Glyph.class, "typeChances"));
				}
				h.check(Random.Int(1000000) == first, "浏览八组手册不改变下一次随机结果");
			} finally {
				Random.popGenerator();
				Messages.setup(Languages.CHINESE);
			}
			h.check(Dict.description("missile_axe").equals(M.L(Dict.class, "missile_axe_d")), "其他词条沿用各自的正文");
			String key = "weapon_ench2";
			window = new WndScrollTitledMessage(new ItemSprite(ItemSpriteSheet.STONE_ENCHANT),
					M.TL(Dict.class, key), Dict.description(key), 152, Chrome.Type.WINDOW);
			GameScene.show(window);
		});
		h.frames(24);
		h.screenshot("manual-top");
		h.world("滚至最后一条", () -> {
			List<?> members = Reflect.get(window, "members");
			for (Object child : members) {
				if (child instanceof ScrollPane) {
					ScrollPane pane = (ScrollPane) child;
					pane.setScrollY(pane.content().height());
					h.check(pane.content().camera.scroll.y > 0 && pane.content().camera.scroll.y + pane.height()
							>= pane.content().height() - 1, "可滚至最后一条附魔说明底部");
					return;
				}
			}
			h.check(false, "手册缺少滚动区域");
		});
		h.frames(12);
		h.screenshot("manual-bottom");
		h.closeInfoWindows();
	}
}
