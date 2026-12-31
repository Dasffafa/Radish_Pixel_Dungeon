package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FireImbue;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.DesperateAdventurer;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Muramasa;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.VelvetPouch;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DragonOrb;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfBenediction;
import rpdtest.H;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUseItem;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.SpawnMisc;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class DragonOrbActions implements Scenario {
	public String describe() { return "仅在实际消耗宝珠时触发物品联动，转身和禁止使用不会消耗"; }

	private static void press() {
		QuickSlotButton[] buttons = Reflect.getStatic(QuickSlotButton.class, "instance");
		Reflect.call(Reflect.get(buttons[2], "slot"), "onClick", new Class<?>[0]);
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.MOONLIGHT);
		h.detach(Dungeon.hero, Regeneration.class);
		h.setHeroHP(100, 200);
		DesperateAdventurer mob = h.spawn(new DesperateAdventurer(), Arena.c(5, 10));
		DragonOrb orb = h.give(new DragonOrb());
		h.give(new DragonOrb());
		h.give(new DragonOrb());
		h.world("宝珠入袋后仍能绑定", () -> {
			VelvetPouch bag = Dungeon.hero.belongings.getItem(VelvetPouch.class);
			if (bag == null) {
				bag = new VelvetPouch();
				h.require(bag.collect(), "获得绒布袋");
			}
			h.check(bag.contains(orb) && orb.quantity() == 3, "巨龙宝珠在绒布袋内堆叠");
			QuickSlotButton.set(2, orb);
		});
		h.frames(3);
		h.input("点击快捷栏", DragonOrbActions::press);
		h.frames(4);
		h.require(h.findWindow(WndUseItem.class) != null, "快捷栏先选功能");
		h.screenshot("orb-choice");
		h.closeWindows();
		h.check(h.get(() -> orb.quantity() == 3 && Dungeon.hero.HP == 100 && Dungeon.hero.buff(FireImbue.class) == null),
				"取消选择不消耗也不治疗");
		h.check(Reflect.<java.util.List<?>>getStatic(SpawnMisc.class, "miscList").contains(DragonOrb.class), "测试杂项有宝珠");
		h.world("圆球转向与禁用物品", () -> {
			mob.state = mob.PASSIVE;
			Dungeon.hero.skin = HeroClasses.MOONLIGHT_SKIN_SPHERE;
			Dungeon.hero.sphereAngle(90f);
			Buff.affect(Dungeon.hero, Muramasa.MuramasaMania.class);
		});
		h.use(orb, DragonOrb.AC_USE);
		h.check(h.get(() -> Dungeon.hero.sphereAngle() == 90f && orb.quantity() == 3
				&& Dungeon.hero.HP == 100 && Dungeon.hero.buff(FireImbue.class) == null
				&& mob.buff(Adrenaline.class) == null), "禁止使用物品时不转身也不消耗");
		h.detach(Dungeon.hero, Muramasa.MuramasaMania.class);
		h.useAndWait(orb, DragonOrb.AC_USE);
		h.check(h.get(() -> Dungeon.hero.sphereAngle() == 0f && orb.quantity() == 3
				&& Dungeon.hero.HP == 100 && Dungeon.hero.buff(FireImbue.class) == null
				&& mob.buff(Adrenaline.class) == null), "圆球第一次使用只转身");
		h.input("再次点击快捷栏", DragonOrbActions::press);
		h.frames(4);
		WndUseItem menu = h.findWindow(WndUseItem.class);
		h.input("在弹窗中确认自用", () -> {
			for (Object child : Reflect.<java.util.List<?>>get(menu, "members")) {
				if (child instanceof RedButton && orb.actionName(DragonOrb.AC_USE, Dungeon.hero).equals(((RedButton) child).text())) {
					Reflect.call(child, "onClick", new Class<?>[0]);
					return;
				}
			}
			h.require(false, "找不到自用按钮");
		});
		h.waitReady();
		h.check(h.get(() -> orb.quantity() == 2 && Dungeon.hero.HP == 150 && mob.buff(Adrenaline.class) != null
				&& orb.info().contains("四分之一")),
				"面朝正面时自用一颗并触发消耗联动");
		h.detach(mob, Adrenaline.class);
		h.throwAt(orb, Arena.c(11, 10));
		h.check(h.get(() -> orb.quantity() == 1 && mob.buff(Adrenaline.class) == null),
				"投空的宝珠可以捡回，不算消耗");
		DragonCore core = h.spawn(new DragonCore(), Arena.c(10, 8));
		h.throwAt(orb, core.pos);
		h.check(h.get(() -> !Dungeon.hero.belongings.contains(orb) && !Dungeon.level.mobs.contains(core)
				&& mob.buff(Adrenaline.class) != null), "击碎龙核算作真正消耗宝珠");
		DragonOrb limited = h.give(new DragonOrb());
		h.give(new DragonOrb());
		h.world("开启伤痛难愈，清除已有火焰之力并转回正面", () -> {
			Dungeon.challenges |= Challenges.DAMAGE_NO;
			RingOfBenediction ring = new RingOfBenediction();
			Dungeon.hero.belongings.ring = ring;
			ring.activate(Dungeon.hero);
			h.require(RingOfBenediction.periodMultiplier(Dungeon.hero) > 1f, "祝福戒指的增幅生效");
			Buff.detach(Dungeon.hero, FireImbue.class);
			Dungeon.hero.sphereAngle(0f);
		});
		h.setHeroHP(100, 200);
		h.useAndWait(limited, DragonOrb.AC_USE);
		h.check(h.get(() -> limited.quantity() == 1 && Dungeon.hero.HP == 101
				&& Dungeon.hero.buff(FireImbue.class) != null && limited.info().contains("1点")
				&& limited.info().contains("四分之一")), "伤痛难愈下首回合恢复一点并获得火焰之力");
		h.saveAndReload();
		h.world("核对宝珠缓回总量", () -> {
			DragonOrb.Recovery recovery = Dungeon.hero.buff(DragonOrb.Recovery.class);
			h.require(recovery != null && recovery.iconTextDisplay().equals("49") && recovery.desc().contains("49"), "读档保留剩余49点");
			int before = Dungeon.hero.HP;
			for (int i = 1; i <= 49; i++) {
				recovery.act();
				h.require(Dungeon.hero.HP == before + i, "每回合只恢复一点");
			}
			h.check(Dungeon.hero.buff(DragonOrb.Recovery.class) == null && Dungeon.hero.HP == 150,
					"恢复最大生命四分之一后结束");
		});
		h.saveAndReload();
		h.world("保留袋内剩余的宝珠", () -> {
			DragonOrb saved = Dungeon.hero.belongings.getItem(DragonOrb.class);
			VelvetPouch bag = Dungeon.hero.belongings.getItem(VelvetPouch.class);
			h.check(saved != null && saved.quantity() == 1 && bag != null && bag.contains(saved),
					"重载后剩余一枚，仍在绒布袋");
		});
	}
}
