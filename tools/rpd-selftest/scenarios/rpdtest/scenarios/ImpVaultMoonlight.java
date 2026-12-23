package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Wheelchair;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTransmutation;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Gizmo;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ImpVaultMoonlight implements Scenario {
	public String describe() { return "月华的轮椅、宝库行动、旧档恢复和返程"; }

	private void checkChair(H h, String phase) {
		h.world(phase, () -> {
			Hero hero = Dungeon.hero;
			Wheelchair chair = Wheelchair.equippedOn(hero);
			h.require(chair != null && hero.belongings.misc == chair, phase + " 轮椅在原杂项栏");
			h.check(hero.belongings.getAllItems(Wheelchair.class).size() == 1 && chair.level() == 3,
					phase + " 恰有一把 +3 轮椅");
			h.check(hero.buffs(Wheelchair.wheelchairCharge.class).size() == 1, phase + " 充能被动唯一");
			h.check(hero.belongings.weapon == null && Dungeon.quickslot.getItem(1) == null, phase + " 主线武器及快捷键仍封存");
			h.check(!chair.actions(hero).contains(Wheelchair.AC_UNEQUIP)
					&& !chair.doUnequip(hero, true, false), phase + " 不会卸下无法重装的轮椅");
			h.check(!Reflect.<Boolean>call(new ScrollOfTransmutation(), "usableOnItem", new Class[]{Item.class}, chair),
					phase + " 轮椅不可嬗变");
			h.check(!Reflect.<Boolean>call(hero.belongings.getItem(EscapeCrystal.class), "canKeep",
					new Class[]{Item.class, int.class}, chair, 4000), phase + " 满分也不能重复带走轮椅");
		});
		int dest = h.get(() -> Dungeon.hero.pos + Dungeon.level.width());
		h.tap(dest);
		h.check(h.get(() -> Dungeon.hero.pos == dest), phase + " 实走一格");
	}

	private boolean showsDialogue(WndOptions dialog) {
		String text = Messages.get(Imp.class, "enter_wheelchair");
		for (Gizmo child : Reflect.<List<Gizmo>>get(dialog, "members")) {
			if (child instanceof RenderedTextBlock && ((RenderedTextBlock)child).text().contains(text)) return true;
		}
		return false;
	}

	public void run(H h) {
		h.newGame(HeroClasses.MOONLIGHT, "RPDTEST");
		h.world("准备杂项栏轮椅", () -> {
			Hero hero = Dungeon.hero;
			Wheelchair chair = Wheelchair.equippedOn(hero);
			chair.level(3);
			hero.belongings.artifact = null;
			hero.belongings.misc = chair;
			Dungeon.quickslot.setSlot(0, chair, Wheelchair.AC_RIDE);
		});
		ImpVault.openEntrance(h, 23);
		WndOptions options = h.findWindow(WndOptions.class);
		h.require(options != null && h.get(() -> showsDialogue(options)), "确认框带月华专用对话");
		h.screenshot("moonlight-entrance");
		h.check(h.get(() -> options.camera.height <= PixelScene.uiCamera.height),
				"入口确认完整可见 " + options.camera.height + " / " + PixelScene.uiCamera.height);
		h.chooseOption(1);
		h.frames(5);
		h.check(h.get(() -> Dungeon.gold == 108 && Dungeon.hero.belongings.weapon != null
				&& Wheelchair.equippedOn(Dungeon.hero) != null), "取消后不封存或卸装");
		Languages language = h.get(Messages::lang);
		h.world("英文重新确认", () -> {
			Messages.setup(Languages.ENGLISH);
			Dungeon.level.activateTransition(Dungeon.hero, Dungeon.level.requireTransition("vault:main-" + Dungeon.depth));
		});
		h.frames(5);
		WndOptions english = h.findWindow(WndOptions.class);
		h.check(english != null && h.get(() -> showsDialogue(english) && english.camera.height <= PixelScene.uiCamera.height),
				"英文入口完整显示");
		h.screenshot("moonlight-english");
		h.world("恢复语言", () -> Messages.setup(language));
		ImpVault.confirmEntrance(h);
		checkChair(h, "进门");
		h.saveAndReload();
		checkChair(h, "重载");
		h.check(h.get(() -> Dungeon.quickslot.getItem(0) == Wheelchair.equippedOn(Dungeon.hero)
				&& Wheelchair.AC_RIDE.equals(Dungeon.quickslot.getAction(0))), "保留轮椅快捷操作");
		h.screenshot("moonlight-walk");
		h.world("还原旧版收走轮椅的状态", () -> {
			Hero hero = Dungeon.hero;
			Wheelchair chair = Wheelchair.equippedOn(hero);
			chair.onLoss(hero);
			hero.belongings.misc = null;
			Dungeon.quickslot.clearItem(chair);
			Dungeon.quickslot.setSlot(0, hero.belongings.getItem(EscapeCrystal.class));
		});
		h.saveAndReload();
		checkChair(h, "旧档");
		h.check(h.get(() -> Dungeon.quickslot.getItem(0) instanceof EscapeCrystal), "旧档宝库已有快捷键不受影响");
		Wheelchair carried = h.get(() -> Wheelchair.equippedOn(Dungeon.hero));
		h.world("宝库内距离升级还差一步", () -> Reflect.set(carried, "moveDistance", 899));
		h.tap(h.get(() -> Dungeon.hero.pos - Dungeon.level.width()));
		h.check(h.get(() -> carried.level() == 4), "实走跨过轮椅升级阈值");
		h.use(carried, Wheelchair.AC_RIDE);
		h.selectCell(h.get(() -> Dungeon.hero.pos - Dungeon.level.width()));
		h.check(h.get(() -> (int)Reflect.get(carried, "charge") == 2
				&& (int)Reflect.get(carried, "moveDistance") == 1), "宝库内跳跃消耗一点充能并记录行程");
		ImpVaultMirror.claim(h);
		h.saveAndReload();
		Wheelchair charged = h.get(() -> Wheelchair.equippedOn(Dungeon.hero));
		h.check(h.get(() -> charged != null && Dungeon.hero.belongings.getAllItems(Wheelchair.class).size() == 1
				&& (int)Reflect.get(charged, "mirrorCharge") == charged.maxCharge()
				&& (int)Reflect.get(charged, "charge") == 2), "黑镜不重复发轮椅，读档保留整管备用充能");
		h.use(charged, Wheelchair.AC_RIDE);
		h.selectCell(h.get(() -> Dungeon.hero.pos + Dungeon.level.width()));
		h.check(h.get(() -> (int)Reflect.get(charged, "mirrorCharge") == charged.maxCharge() - 1
				&& (int)Reflect.get(charged, "charge") == 2 && (int)Reflect.get(charged, "moveDistance") == 2),
				"先扣备用充能，正常累积行程");
		ImpVault.takeStatue(h);
		ImpVault.leave(h);
		h.saveAndReload();
		h.world("主线轮椅与快捷操作", () -> {
			Hero hero = Dungeon.hero;
			Wheelchair chair = Wheelchair.equippedOn(hero);
			h.check(chair != null && chair == hero.belongings.misc && chair.level() == 4
					&& (int)Reflect.get(chair, "moveDistance") == 2 && (int)Reflect.get(chair, "charge") == 2
					&& (int)Reflect.get(chair, "mirrorCharge") == 0
					&& hero.belongings.getAllItems(Wheelchair.class).size() == 1
					&& hero.buffs(Wheelchair.wheelchairCharge.class).size() == 1, "返程后保留轮椅升级、行程与充能，且无重复");
			h.check(chair.actions(hero).contains(Wheelchair.AC_UNEQUIP) && Dungeon.quickslot.getItem(0) == chair
					&& Wheelchair.AC_RIDE.equals(Dungeon.quickslot.getAction(0)), "主线可卸下，快捷键绑定到归还的轮椅");
		});
	}
}
