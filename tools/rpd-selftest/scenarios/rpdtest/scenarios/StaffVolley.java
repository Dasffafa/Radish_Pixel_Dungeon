package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.Artificer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CompositeCrossbow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.JutteChampionWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Senbon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingClub;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUseItem;
import com.watabou.noosa.Gizmo;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class StaffVolley implements Scenario {
	public String describe() { return "奇械师魔杖制作和发射、法杖记忆与十手投掷加速"; }

	private float time(H h) { return h.get(() -> Dungeon.hero.time); }

	private void choose(H h, MagesStaff staff, Item gear) {
		h.use(staff, MagesStaff.AC_READY_MOD);
		h.frames(4);
		WndBag bag = h.findWindow(WndBag.class);
		h.require(bag != null, "打开改装装备选择");
		h.world("选择要交给友军的装备", () -> {
			WndBag.ItemSelector selector = Reflect.get(bag, "selector");
			h.check(EnchantmentText.readable(selector.textPrompt(), true), "选择提示可读");
			h.require(selector.itemSelectable(gear) && !selector.itemSelectable(new PotionOfHealing()), "只接受装备");
			bag.hide();
			selector.onSelect(gear);
		});
		h.frames(4);
	}

	public void run(H h) {
		Arena.start(h);
		Hero hero = h.get(() -> Dungeon.hero);
		int cell = Arena.c(11, 10);
		Rat rat = Arena.dummy(h, cell);
		h.world("十手投掷", () -> {
			hero.STR = 20;
			hero.subClass = HeroSubClasses.JUTTE_CHAMPION;
			for (int i = 0; i <= 3; i++) {
				hero.talents.get(2).put(Talent.ONE_JUTTE, i);
				JutteChampionWeapon jutte = new JutteChampionWeapon();
				float speed = new float[]{1f, 1.2f, 1.35f, 1.5f}[i];
				h.check(Math.abs(jutte.castDelay(hero, cell) - 1f / speed) < 0.001f, "投掷加速 " + i);
			}
			hero.talents.get(2).remove(Talent.ONE_JUTTE);
			hero.subClass = HeroSubClasses.ARTIFICER;
			Reflect.set(hero, "attackSkill", Char.INFINITE_ACCURACY);
			for (MissileWeapon m : hero.belongings.getAllItems(MissileWeapon.class)) m.detachAll(hero.belongings.backpack);
		});
		MagesStaff staff = h.give(new MagesStaff(new WandOfMagicMissile()));
		ThrowingClub club = h.give(new ThrowingClub());
		Senbon needles = h.give(new Senbon());
		h.world("未制作和未学即用改装", () -> {
			h.check(!staff.actions(hero).contains(MagesStaff.AC_READY_MOD), "未学不显示无效操作");
			hero.talents.get(2).put(Talent.READY_MODIFICATION, 1);
			h.check(staff.actions(hero).contains(MagesStaff.AC_READY_MOD)
					&& !staff.actions(hero).contains(MagesStaff.AC_READY_THROW), "已学仅有一个改装入口");
			hero.talents.get(2).remove(Talent.READY_MODIFICATION);
			club.quantity(2);
			Artificer.recordWand(hero, new WandOfMagicMissile());
			int start = rat.HP;
			hero.belongings.thrownWeapon = club;
			try {
				hero.subClass.onAttackProc(hero, rat, 5, true, true);
			} finally {
				hero.belongings.thrownWeapon = null;
			}
			h.check(rat.HP < start, "没有线路串联也能继承上支法杖");
		});
		h.world("英文魔杖标题", () -> {
			Messages.setup(Languages.ENGLISH);
			GameScene.show(new WndUseItem(null, staff));
		});
		h.frames(8);
		WndUseItem win = h.findWindow(WndUseItem.class);
		h.require(win != null, "打开魔杖使用窗口");
		h.world("改名按钮与标题", () -> {
			java.util.List<Gizmo> children = Reflect.get(win, "members");
			IconTitle title = null;
			IconButton rename = null;
			for (Gizmo child : children) {
				if (child instanceof IconTitle) title = (IconTitle) child;
				if (child instanceof IconButton) rename = (IconButton) child;
			}
			h.require(title != null && rename != null, "标题和改名按钮均已显示");
			RenderedTextBlock label = Reflect.get(title, "tfLabel");
			h.check(label.right() < rename.left() && win.camera.height <= PixelScene.uiCamera.height,
					"长标题避开改名按钮且窗口未越界");
		});
		h.screenshot("staff-en");
		h.closeWindows();
		h.world("恢复中文", () -> Messages.setup(Languages.CHINESE));
		float start = time(h);
		h.use(staff, MagesStaff.AC_CRAFT_CHAIN);
		h.waitReady();
		h.check(time(h) == start + 5f, "制作耗时五回合");
		h.world("武器链已就绪", () -> {
			for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
				Messages.setup(lang);
				h.check(EnchantmentText.readable(staff.actionName(MagesStaff.AC_CHAIN, hero), lang == Languages.CHINESE)
						&& EnchantmentText.readable(staff.actionName(MagesStaff.AC_PACK, hero), lang == Languages.CHINESE), "两种投掷按钮 " + lang);
			}
			Messages.setup(Languages.CHINESE);
			h.check(!staff.actions(hero).contains(MagesStaff.AC_CRAFT_CHAIN), "不会重复制作武器链");
		});
		h.use(staff, MagesStaff.AC_CHAIN);
		h.world("取消瞄准", () -> GameScene.cancel());
		h.check(h.get(() -> hero.buff(Artificer.ChainReady.class) != null && club.quantity() == 2), "取消保留材料和准备");
		start = time(h);
		h.useOn(staff, MagesStaff.AC_CHAIN, cell);
		h.frames(65);
		h.waitReady();
		h.check(Math.abs(time(h) - start - 1) < 0.001f, "整批投武只耗一回合，实际 " + (time(h) - start));
		h.world("投掷结算", () -> {
			h.check(hero.buff(Artificer.ChainReady.class) == null && !hero.animationBusy, "只消耗一次准备且动画结束");
			h.check(club.quantity() == 1 && Math.abs(club.durabilityLeft() + club.durabilityPerUse() - 100) < 0.01f, "命中只扣一次耐久");
			h.check(needles.quantity() == 1 && Math.abs(needles.durabilityLeft() + needles.durabilityPerUse() - 100) < 0.01f,
					"千本一整束只耗一次耐久");
		});
		PotionOfHealing heal = h.give(new PotionOfHealing());
		int bottles = h.get(heal::quantity);
		start = time(h);
		h.use(staff, MagesStaff.AC_CRAFT_PACK);
		h.waitReady();
		h.useOn(staff, MagesStaff.AC_PACK, Arena.c(13, 10));
		h.waitReady();
		h.check(time(h) == start + 6 && h.get(() -> hero.buff(Artificer.PackReady.class) == null
				&& (!hero.belongings.contains(heal) || heal.quantity() == bottles - 1)), "药水包制作和使用");

		Rat ally = Arena.dummy(h, Arena.c(9, 10));
		Shortsword sword = h.give(new Shortsword());
		h.world("准备友军", () -> {
			hero.talents.get(2).put(Talent.READY_MODIFICATION, 1);
			ally.alignment = Char.Alignment.ALLY;
			SpiritBow bow = new SpiritBow();
			h.check(!Artificer.readyModify(hero, ally, bow.knockArrow())
					&& !Artificer.readyModify(hero, ally, bow.altknockArrow())
					&& !Artificer.readyModify(hero, ally, new CompositeCrossbow().combinedArrow())
					&& Artificer.canReadyModify(hero, ally, club), "临时箭矢不能变成装备，背包中的投武仍可交付");
		});
		start = time(h);
		choose(h, staff, sword);
		h.world("取消目标", () -> GameScene.cancel());
		h.check(time(h) == start && h.get(() -> hero.belongings.contains(sword)), "取消不交装备也不耗时");
		choose(h, staff, sword);
		int ht = h.get(() -> ally.HT);
		h.selectCell(h.get(() -> ally.pos));
		h.waitReady();
		h.check(time(h) == start + 1 && h.get(() -> !hero.belongings.contains(sword)
				&& ally.mobEquipment.weapon == sword && ally.HT == ht + (sword.tier + sword.level()) * 4),
				"交付一件装备给目标友军并正确增加生命上限，仅耗时一回合");

		h.world("线路串联只会损坏一件", () -> {
			hero.talents.get(2).put(Talent.CIRCUIT_CHAIN, 1);
			for (MissileWeapon m : hero.belongings.getAllItems(MissileWeapon.class)) {
				if (m != club) m.detachAll(hero.belongings.backpack);
			}
			club.quantity(2);
			club.repair(1 - club.durabilityLeft());
			ThrowingClub old = new ThrowingClub();
			old.quantity(2);
			old.repair(-100);
			ThrowingClub restored = (ThrowingClub) old.duplicate();
			h.check(restored.quantity() == 1 && restored.durabilityLeft() == 100,
					"旧档内已耗尽的一件不会拖累剩余投武");
			hero.subClass.onAttackProc(hero, rat, 1, true, true);
			h.check(hero.belongings.contains(club) && club.quantity() == 1 && club.durabilityLeft() == 100,
					"线路串联消耗当前一件后，其余投武从满耐久开始");
			hero.subClass.onAttackProc(hero, rat, 1, true, true);
			h.check(club.durabilityLeft() == 97, "后续命中正常消耗耐久");
			club.repair(-96);
			hero.subClass.onAttackProc(hero, rat, 1, true, true);
			h.check(!hero.belongings.contains(club), "最后一件损坏后不会保留空堆");
		});
		for (int size : new int[]{2, 3}) {
			ThrowingClub stack = h.give(new ThrowingClub());
			h.world("准备濒临损坏的手投武器", () -> {
				stack.quantity(size);
				stack.repair(1 - stack.durabilityLeft());
			});
			int hp = h.get(() -> rat.HP);
			h.throwAt(stack, cell);
			h.waitReady();
			h.check(h.get(() -> rat.HP < hp && hero.belongings.contains(stack)
					&& stack.quantity() == size - 1 && stack.durabilityLeft() == 100),
					"手投命中时线路串联不能提前移除原堆，原有件数 " + size);
			h.world("收起投武", () -> {
				if (hero.belongings.contains(stack)) stack.detachAll(hero.belongings.backpack);
			});
		}
		h.world("移除串联", () -> hero.talents.get(2).remove(Talent.CIRCUIT_CHAIN));
		h.setTerrain(Arena.c(10, 6), Terrain.WALL);
		h.give(new PotionOfFrost());
		h.useAndWait(staff, MagesStaff.AC_CRAFT_PACK);
		h.useOn(staff, MagesStaff.AC_PACK, Arena.c(10, 4));
		h.waitReady();
		h.check(h.get(() -> Blob.volumeAt(Arena.c(10, 7), Freezing.class) > 0
				&& Blob.volumeAt(Arena.c(10, 4), Freezing.class) == 0), "冰霜药水包在墙前破碎");
		h.setTerrain(Arena.c(10, 6), Terrain.EMPTY);
		h.give(new PotionOfFrost());
		h.useAndWait(staff, MagesStaff.AC_CRAFT_PACK);
		h.useOn(staff, MagesStaff.AC_PACK, Arena.c(10, 0));
		h.waitReady();
		h.check(h.get(() -> Blob.volumeAt(Arena.c(10, 1), Freezing.class) > 0), "点击外墙时药剂在边界内破碎");
	}
}
