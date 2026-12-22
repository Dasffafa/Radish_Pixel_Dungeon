package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.CardTricksterArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MoonlightArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfCompression;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.AquaBlast;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.FeatherFall;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.MagicFeather;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.ItemSlot;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.watabou.noosa.Image;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ItemIconFeedback implements Scenario {
	public String describe() { return "职业甲、晶核、魔法羽毛的贴图及双语说明"; }

	private void checkIcon(H h, String path, Pixmap missing) {
		Pixmap icon = new Pixmap(Gdx.files.internal("sprites/" + path + ".png"));
		try {
			boolean visible = false;
			for (int x = 0; x < icon.getWidth(); x++) {
				for (int y = 0; y < icon.getHeight(); y++) {
					if ((icon.getPixel(x, y) & 255) == 255) visible = true;
				}
			}
			if (missing == null) {
				h.check(visible && icon.getWidth() == 8 && icon.getHeight() == 8, path + " 有 8×8 角标");
			} else {
				h.check(visible && !icon.getPixels().equals(missing.getPixels()), path + " 存在有效图案");
			}
		} finally {
			icon.dispose();
		}
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		ClassArmor armor = h.get(() -> ClassArmor.upgrade(Dungeon.hero, new ClothArmor()));
		h.require(armor instanceof CardTricksterArmor, "戏卡者职业甲");
		Item[] items = {armor, new MoonlightArmor(), new AquaBlast(), new FeatherFall(), new MagicFeather()};
		h.world("核对图标", () -> {
			h.check(items[1].image.equals(ItemSpriteSheet.ARMOR_MOONLIGHT), "月华使用专属职业甲图标");
			Pixmap missing = new Pixmap(Gdx.files.internal("sprites/items/none.png"));
			try {
				for (Item item : items) checkIcon(h, "items/" + item.image(), missing);
			} finally {
				missing.dispose();
			}
			RingOfCompression ring = new RingOfCompression();
			h.check(ItemSpriteSheet.Icons.RING_COMPRESSION.equals(ring.icon()), "挤压之戒绑定对应的角标");
			checkIcon(h, "item_icons/" + ring.icon(), null);
			ItemSlot slot = new ItemSlot(ring);
			h.check(!ring.isKnown() && Reflect.get(slot, "itemIcon") == null, "未知戒指不展示角标");
			ring.identify();
			slot.item(ring);
			Image badge = Reflect.get(slot, "itemIcon");
			h.check(badge != null && badge.visible && badge.width() > 0 && badge.height() > 0, "鉴定后显示角标");
			slot.destroy();
		});
		for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
			h.world("切换语言", () -> Messages.setup(lang));
			for (Item item : items) {
				h.world("检查说明", () -> {
					String name = item.name();
					String desc = item.desc();
					h.check(!name.contains(Messages.NO_TEXT_FOUND) && !desc.contains(Messages.NO_TEXT_FOUND)
							&& !name.isEmpty() && !desc.isEmpty(), lang + " " + item.image + " " + name);
					WndInfoItem window = new WndInfoItem(item);
					h.check(window.camera.height <= PixelScene.uiCamera.height, lang + " " + name + " 窗口完整");
					GameScene.show(window);
				});
				h.frames(4);
				h.screenshot(lang.name() + "-" + item.image);
				h.closeWindows();
			}
		}
	}
}
