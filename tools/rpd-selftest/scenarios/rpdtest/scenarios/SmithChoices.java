package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Projecting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ItemButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBlacksmith.WndSmith;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.watabou.noosa.Gizmo;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class SmithChoices implements Scenario {
	public String describe() { return "铁匠新四选一、旧三选一、保留投武数量和等级"; }

	private static String inventory() {
		StringBuilder list = new StringBuilder();
		for (Item i : Quest.smithRewards) list.append(i.getClass().getName()).append('/').append(i.quantity()).append('/').append(i.trueLevel());
		return list.toString();
	}

	public void run(H h) {
		Arena.start(h);
		for (int count : new int[]{3, 4}) {
			h.world("生成奖励", () -> {
				Reflect.setStatic(Quest.class, "spawned", true);
				Quest.smiths = 1;
				Quest.generateRewards(true);
				List<Item> items = Quest.smithRewards;
				h.require(items.size() == 4 && items.get(0) instanceof MeleeWeapon && items.get(1) instanceof MeleeWeapon
						&& items.get(0).getClass() != items.get(1).getClass() && items.get(2) instanceof MissileWeapon
						&& items.get(3) instanceof Armor, "两种近战、一组投武、一件护甲");
				for (Item item : items) h.check(!item.cursed && item.trueLevel() == items.get(0).trueLevel(), "同等级无诅咒");
				if (count == 3) items.remove(2);
				else {
					for (Item item : items) item.level(2);
					Quest.smithEnchant = new Projecting();
					Quest.smithGlyph = new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Stone();
				}
			});
			String original = h.get(SmithChoices::inventory);
			h.saveAndReload();
			h.check(h.get(() -> original.equals(inventory())), "存档不补发或重抽");
			h.world("重开选择", () -> GameScene.show(new WndSmith(new Blacksmith(), Dungeon.hero)));
			h.frames(5);
			h.screenshot("choices-"+count);
			WndSmith window = h.findWindow(WndSmith.class);
			Item selected = h.get(() -> Quest.smithRewards.get(2));
			int qty = selected.quantity();
			h.input("查看第三件", () -> {
				List<Gizmo> children = Reflect.get(window, "members");
				float right = 0;
				int seen = 0;
				ItemButton choice = null;
				for (Gizmo child : children) if (child instanceof ItemButton) {
					ItemButton b = (ItemButton) child;
					h.check(b.left() >= right && b.right() <= 128, "按钮无重叠、不越界");
					right = b.right();
					seen++;
					if (seen == 3) {
						choice = b;
						if (count == 4) h.check(!b.item().levelKnown && b.item().trueLevel() == 0
								&& b.item().quantity() == qty && b.item().getClass() == selected.getClass(), "预览不泄露等级");
					}
				}
				h.require(seen == count && choice != null, "显示全部已保存选项");
				Reflect.call(choice, "onClick", new Class<?>[0]);
			});
			h.frames(5);
			h.screenshot("detail-"+count);
			WndInfoItem detail = h.findWindow(WndInfoItem.class);
			h.input("确认领取", () -> {
				List<Gizmo> children = Reflect.get(detail, "members");
				for (Gizmo child : children) if (child instanceof RedButton) {
					Reflect.call(child, "onClick", new Class<?>[0]);
					return;
				}
				h.require(false, "确认按钮存在");
			});
			h.waitReady();
			h.check(h.get(() -> Quest.smithRewards == null && Dungeon.hero.belongings.contains(selected)
					&& selected.quantity() == qty && selected.isIdentified()
					&& (count == 3 || selected.trueLevel() == 2 && ((MissileWeapon) selected).enchantment instanceof Projecting)), "只领取一次，数量与预览一致");
		}
	}
}
