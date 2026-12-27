package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.Rankings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.BlackBelt;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfAccuracy;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.RankingsScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndRanking;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Point;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.List;

public class RankingArmor implements Scenario {
	public String describe() { return "排行榜同时展示主副护甲，快捷栏和装备可分别点开"; }

	private Rankings.Record submit(int slots) {
		Belongings gear = Dungeon.hero.belongings;
		Dungeon.quickslot.reset();
		gear.backpack.items.clear();
		for (int i = 0; i < slots; i++) {
			WandOfMagicMissile wand = new WandOfMagicMissile();
			wand.level(i);
			wand.identify();
			gear.backpack.items.add(wand);
			Dungeon.quickslot.setSlot(i, wand);
		}
		Rankings.INSTANCE.submit(false, Rat.class);
		return Rankings.INSTANCE.records.get(Rankings.INSTANCE.lastRecord);
	}

	private static <T> T child(Group group, Class<T> type) {
		List<Gizmo> children = Reflect.get(group, "members");
		for (Gizmo gizmo : children) if (type.isInstance(gizmo)) return type.cast(gizmo);
		return null;
	}

	private Point lastSlot;

	private Point check(H h, WndRanking win, int count, int slots) {
		List<Gizmo> pages = Reflect.get(win, "members");
		for (Gizmo page : pages) {
			if (page == null || !page.getClass().getSimpleName().equals("ItemsTab")) continue;
			h.require(page.active && page.visible, "选中装备页");
			Point point = null;
			lastSlot = null;
			int rows = 0, shortcuts = 0;
			float lastBottom = 0, quickRight = 0, quickY = -1;
			List<Gizmo> children = Reflect.get(page, "members");
			for (Gizmo child : children) {
				if (!(child instanceof Component)) continue;
				Component row = (Component) child;
				if (child.getClass().getSimpleName().equals("ItemButton")) {
					RenderedTextBlock name = Reflect.get(row, "name");
					h.check(row.top() >= lastBottom && name.top() >= row.top() && name.bottom() <= row.bottom()
							&& name.right() <= row.right() + 0.5f, "装备名称与前一行分离 " + name.text());
					lastBottom = row.bottom();
					rows++;
					if (Reflect.get(row, "item") instanceof BlackBelt) {
						h.check(rows == 3, "副甲紧跟主甲");
						point = row.camera().cameraToScreen(row.centerX(), row.centerY());
					}
				} else if (child.getClass().getSimpleName().equals("QuickSlotButton")) {
					if (quickY != row.top()) {
						quickY = row.top();
						quickRight = 0;
					}
					h.check(row.top() >= lastBottom && row.bottom() <= 144 && row.left() >= quickRight - 0.5f
							&& row.width() >= 16 && row.right() <= 115.5f, "快捷格 " + shortcuts + " 有完整图标空间");
					lastSlot = row.camera().cameraToScreen(row.centerX(), row.centerY());
					shortcuts++;
					quickRight = row.right();
				}
			}
			h.check(rows == count && (point != null) == (count == 6), "装备数 " + rows + "，副甲位置 " + point);
			h.check(slots == shortcuts, "快捷物品 " + shortcuts);
			return point;
		}
		throw new AssertionError("缺少装备页");
	}

	public void run(H h) {
		Arena.start(h);
		Rankings.Record[] rec = new Rankings.Record[3];
		h.world("保存未穿副甲和装备齐全的三局结算", () -> {
			Dungeon.challenges &= ~Challenges.TEST_MODE;
			Belongings gear = Dungeon.hero.belongings;
			gear.artifact = new CloakOfShadows();
			gear.misc = new RingOfAccuracy();
			gear.ring = new RingOfHaste();
			rec[0] = submit(0);
			gear.secondaryArmor = new BlackBelt();
			gear.secondaryArmor.level(3);
			rec[1] = submit(4);
			rec[2] = submit(QuickSlot.SIZE);
		});
		h.get(() -> {
			ShatteredPixelDungeon.switchNoFade(RankingsScene.class);
			return null;
		});
		h.frames(35);
		h.timeScale(1);
		for (int i = 0; i < 3; i++) {
			int n = i;
			WndRanking win = h.get(() -> {
				Messages.setup(n == 2 ? Languages.ENGLISH : Languages.CHINESE);
				WndRanking dialog = new WndRanking(rec[n]);
				Game.scene().add(dialog);
				dialog.select(2);
				return dialog;
			});
			h.frames(5);
			Point belt = h.get(() -> check(h, win, n == 0 ? 5 : 6, n == 0 ? 0 : n == 1 ? 4 : QuickSlot.SIZE));
			h.screenshot("rank-" + i);
			if (belt != null) {
				Feedback_ChallengeTouch.tap(h, belt);
				h.frames(4);
				WndInfoItem info = h.get(() -> child(Game.scene(), WndInfoItem.class));
				h.require(info != null && h.get(() -> Dungeon.hero.belongings.secondaryArmor.level() == 3),
						"点击副甲打开详情并保留等级");
				h.screenshot("belt-" + i);
				h.get(() -> { info.hide(); return null; });
			}
			if (lastSlot != null) {
				Feedback_ChallengeTouch.tap(h, lastSlot);
				h.frames(4);
				WndInfoItem info = h.get(() -> child(Game.scene(), WndInfoItem.class));
				h.require(info != null, "点击最后一格打开物品详情");
				String title = h.get(() -> {
					IconTitle bar = child(info, IconTitle.class);
					return Reflect.<RenderedTextBlock>get(bar, "tfLabel").text();
				});
				int slot = n == 1 ? 3 : QuickSlot.SIZE - 1;
				h.check(title.equals(h.get(() -> Messages.titleCase(Dungeon.quickslot.getItem(slot).title()))),
						"末格对应法杖 " + title);
				h.screenshot("quick-" + i);
				h.get(() -> { info.hide(); return null; });
			}
			h.get(() -> { win.hide(); return null; });
		}
	}
}
