package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Wandmaker;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Embers;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import com.shatteredpixel.shatteredpixeldungeon.journal.BossRoute;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBlacksmith;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSadGhost;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndWandmaker;
import com.watabou.noosa.Gizmo;
import com.watabou.utils.Point;
import java.util.List;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class GuideRewards implements Scenario {
	@Override public String describe() { return "指路支付、原奖励、关闭与过期回调，竖屏实际点击"; }

	static void shot(H h, Class<? extends Window> type, String label) {
		h.frames(6);
		Window window = h.findWindow(type);
		h.require(window != null, "已打开 " + label);
		h.check(h.get(() -> Reflect.<Integer>get(window, "height") <= PixelScene.uiCamera.height - 8
				&& Reflect.<Integer>get(window, "width") <= PixelScene.uiCamera.width - 8), "竖屏完整 " + label);
		h.screenshot(label);
	}

	private static RedButton button(H h, Window parent, String contains) {
		RedButton found = h.get(() -> {
			for (Gizmo child : Reflect.<List<Gizmo>>get(parent, "members")) {
				if (child instanceof RedButton && ((RedButton) child).text().contains(contains)) return (RedButton) child;
			}
			return null;
		});
		h.require(found != null, "找到 " + contains);
		return found;
	}

	static void tap(H h, Class<? extends Window> type, String text) {
		h.frames(4);
		Window win = h.findWindow(type);
		h.require(win != null, "等待 " + text);
		RedButton b = button(h, win, text);
		Point center = h.get(() -> b.camera().cameraToScreen(b.left()+b.width()/2, b.top()+b.height()/2));
		Feedback_ChallengeTouch.tap(h, center);
		h.frames(4);
	}

	private static void prepare(Class<?> quest, int depth) {
		Dungeon.depth = Statistics.deepestFloor = depth;
		Reflect.setStatic(quest, "spawned", true);
		Reflect.setStatic(quest, "given", true);
	}

	@Override public void run(H h) {
		Arena.start(h);
		Ghost ghost = h.spawn(new Ghost(), Arena.c(9, 10));
		WornShortsword weapon = new WornShortsword();
		ClothArmor armor = new ClothArmor();
		h.world("幽灵任务已完成", () -> {
			prepare(Ghost.Quest.class, 3);
			Reflect.setStatic(Ghost.Quest.class, "processed", true);
			Ghost.Quest.weapon = weapon;
			Ghost.Quest.armor = armor;
			ghost.interact(Dungeon.hero);
		});
		shot(h, WndOptions.class, "ghost");
		tap(h, WndOptions.class, "鳄鱼");
		shot(h, WndOptions.class, "ghost-confirm");
		h.chooseOption(1);
		h.check(h.get(() -> BossRoute.chosen(5) == null && Ghost.Quest.weapon == weapon && Ghost.Quest.armor == armor),
				"取消不消耗也不抽奖");
		h.world("仍可照常选择", () -> ghost.interact(Dungeon.hero));
		h.frames(5);
		h.chooseOption(0);
		h.frames(3);
		h.check(h.findWindow(WndSadGhost.class) != null, "照常挑选显示原窗口");
		h.closeWindows();
		h.world("重新选择", () -> ghost.interact(Dungeon.hero));
		h.frames(5);
		h.chooseOption(3);
		h.frames(5);
		WndOptions old = h.findWindow(WndOptions.class);
		tap(h, WndOptions.class, "请为我指路");
		h.waitReady();
		h.check(h.get(() -> BossRoute.chosen(5) == BossRoute.CROCODILE && Ghost.Quest.completed()
				&& (Dungeon.hero.belongings.contains(weapon) ^ Dungeon.hero.belongings.contains(armor))), "幽灵实际只交付一件");
		h.world("过期确认回调", () -> {
			Reflect.call(old, "onSelect", new Class<?>[]{int.class}, 0);
			h.check(Dungeon.hero.belongings.contains(weapon) ^ Dungeon.hero.belongings.contains(armor), "回调重入不再领奖");
		});

		Wandmaker maker = h.spawn(new Wandmaker(), Arena.c(11, 10));
		Embers embers = h.give(new Embers());
		WandOfFrost first = new WandOfFrost();
		WandOfFireblast second = new WandOfFireblast();
		h.world("制杖大师交余烬", () -> {
			prepare(Wandmaker.Quest.class, 8);
			Wandmaker.Quest.type = 2;
			Wandmaker.Quest.wand1 = first;
			Wandmaker.Quest.wand2 = second;
			maker.interact(Dungeon.hero);
		});
		shot(h, WndOptions.class, "wandmaker");
		h.chooseOption(2);
		h.frames(3);
		h.world("确认之前失去余烬", () -> embers.detachAll(Dungeon.hero.belongings.backpack));
		h.chooseOption(0);
		h.check(h.get(() -> BossRoute.chosen(10) == null && Wandmaker.Quest.wand1 == first
				&& Wandmaker.Quest.wand2 == second), "任务物丢失不会领奖或指定首领");
		h.give(embers);
		h.world("重新交任务", () -> maker.interact(Dungeon.hero));
		h.frames(5);
		h.chooseOption(0);
		h.frames(4);
		h.check(h.findWindow(WndWandmaker.class) != null, "普通交付仍可选杖");
		h.closeWindows();
		h.world("向杖匠问路", () -> maker.interact(Dungeon.hero));
		h.frames(5);
		h.chooseOption(2);
		h.frames(5);
		h.chooseOption(0);
		h.waitReady();
		h.check(h.get(() -> BossRoute.chosen(10) == BossRoute.WARDEN && Wandmaker.Quest.wand1 == null
				&& Wandmaker.Quest.wand2 == null && !Dungeon.hero.belongings.contains(embers)
				&& (Dungeon.hero.belongings.contains(first) ^ Dungeon.hero.belongings.contains(second))), "收一次余烬并给一把杖");

		Blacksmith smith = h.spawn(new Blacksmith(), Arena.c(10, 11));
		h.world("矿洞指路", () -> {
			prepare(Blacksmith.Quest.class, 14);
			Reflect.setStatic(Blacksmith.Quest.class, "type", Blacksmith.Quest.CRYSTAL);
			Reflect.setStatic(Blacksmith.Quest.class, "completed", true);
			Statistics.questScores[2] = 2500;
			Blacksmith.Quest.favor = 499;
			Blacksmith.Quest.pickaxe = new Pickaxe();
			Notes.add(Notes.Landmark.TROLL);
			GameScene.show(new WndBlacksmith(smith, Dungeon.hero));
		});
		shot(h, WndBlacksmith.class, "smith");
		h.check(!button(h, h.findWindow(WndBlacksmith.class), "指路").active, "499 人情禁用指路");
		h.closeWindows();
		h.world("足够人情，未取镐", () -> {
			Blacksmith.Quest.favor = 500;
			GameScene.show(new WndBlacksmith(smith, Dungeon.hero));
		});
		tap(h, WndBlacksmith.class, "指路");
		shot(h, WndOptions.class, "no-pick");
		h.check(!button(h, h.findWindow(WndOptions.class), "需要镐子").active, "镐留在铁匠处不能选龙");
		h.closeWindows();
		h.world("英文铁匠菜单", () -> {
			Messages.setup(Languages.ENGLISH);
			GameScene.show(new WndBlacksmith(smith, Dungeon.hero));
		});
		shot(h, WndBlacksmith.class, "smith-en");
		tap(h, WndBlacksmith.class, "Directions");
		shot(h, WndOptions.class, "no-pick-en");
		h.chooseOption(2);
		h.frames(4);
		h.chooseOption(0);
		h.frames(4);
		h.check(h.get(() -> BossRoute.chosen(15) == BossRoute.GNOLLS && Blacksmith.Quest.favor == 0
				&& Statistics.questScores[2] == 2500 && Blacksmith.Quest.rewardsAvailable()
				&& Notes.contains(Notes.Landmark.TROLL)), "消耗 500 人情，仍可免费取镐");
		h.check(h.findWindow(WndBlacksmith.class) == null, "付款后关闭旧价目表");
		h.input("还原语言", () -> Messages.setup(Languages.CHINESE));
	}
}
