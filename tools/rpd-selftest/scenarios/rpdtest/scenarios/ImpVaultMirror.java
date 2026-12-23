package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VaultMirror;
import com.shatteredpixel.shatteredpixeldungeon.items.ClassSpecificItems;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DwarfToken;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ImpVaultMirror implements Scenario {
	public String describe() { return "九职业镜像奖励、机关与宝库守卫行动"; }

	static VaultMirror mirror() {
		return (VaultMirror) Dungeon.level.mobs.stream().filter(m -> m instanceof VaultMirror).findFirst().orElseThrow();
	}

	static boolean canKeep(Item gift) {
		return Reflect.call(Dungeon.hero.belongings.getItem(EscapeCrystal.class), "canKeep",
				new Class[]{Item.class, int.class}, gift, 4000);
	}

	static void claim(H h) {
		h.world("与宝库实际生成的黑镜交互", () -> mirror().interact(Dungeon.hero));
		h.frames(7);
		WndOptions dialog = h.findWindow(WndOptions.class);
		h.require(dialog != null, "黑镜弹出领取选项");
		h.check(h.get(() -> dialog.camera.height <= PixelScene.uiCamera.height), "黑镜对话完整可见");
		h.screenshot("mirror");
		h.chooseOption(0);
		h.frames(6);
		h.closeWindows();
		h.waitReady();
		h.check(h.get(() -> mirror().reward == null && Imp.Quest.mirrorUsed), "黑镜只能领取一次");
	}

	private static String text(VaultMirror mirror) {
		return Reflect.call(mirror, "sceneText", new Class[]{Hero.class}, Dungeon.hero);
	}

	public void run(H h) {
		ImpVault.enter(h, "CAVERN", 20);
		h.setHeroHP(500, 500);
		h.world("检查各职业镜像", () -> {
			for (HeroClass cls : new HeroClass[]{HeroClasses.WARRIOR, HeroClasses.MAGE, HeroClasses.ROGUE,
					HeroClasses.HUNTRESS, HeroClasses.RECTOR, HeroClasses.MOONLIGHT, HeroClasses.CARDTRICKSTER,
					HeroClasses.ENGINEER, HeroClasses.JUMBLE}) {
				VaultMirror mirror = new VaultMirror();
				mirror.createReward(cls);
				HeroClass owner = ClassSpecificItems.ownerOf(mirror.reward);
				h.check(owner != null && (cls == HeroClasses.JUMBLE
						? ClassSpecificItems.canMirror(Dungeon.hero, owner) : owner == cls), cls.name() + " 可领取职业奖励");
				Bundle bundle = new Bundle();
				bundle.put("mirror", mirror);
				VaultMirror saved = (VaultMirror) bundle.get("mirror");
				h.check(saved.reward.getClass() == mirror.reward.getClass() && !text(saved).contains("!!!")
						&& text(saved).equals(text(mirror)), cls.name() + " 读档保留奖励类型和对应文案");
			}
			VaultMirror old = new VaultMirror();
			old.reward = new VaultMirror.MirrorSword().upgrade(3);
			Bundle bundle = new Bundle();
			bundle.put("old", old);
			VaultMirror saved = (VaultMirror) bundle.get("old");
			h.check(saved.reward instanceof VaultMirror.MirrorSword && saved.reward.level() == 3
					&& !text(saved).contains("!!!"), "旧版巨剑与文案不被重抽");
		});
		h.rest(12);
		h.saveAndReload();
		h.rest(6);
		h.check(h.get(() -> Dungeon.level instanceof VaultLevel && Dungeon.hero.isAlive()), "巡逻与机关读档后仍运行");
		h.give(new DwarfToken().quantity(10));
		ImpVault.leave(h);
		h.check(h.get(() -> Imp.Quest.earnedShop() && !Imp.Quest.pendingStatue), "未取得雕像但已满千分可开店");
	}
}
