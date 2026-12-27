package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.LawFragment;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.CatalystBracer;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.HolyBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfMindVision;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.AlchemyScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.noosa.Game;
import com.watabou.utils.Signal;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;
import java.util.ArrayList;
import java.util.Arrays;

public class CatalystEnergy implements Scenario {
	public String describe() { return "催化手环能量实收、累积、存档、封存和炼金消费"; }

	private static void balance(H h, String reason, int whole, float fraction) {
		h.world(reason, () -> {
			int actual = Dungeon.energy;
			float pending = Dungeon.hero.alchemyEnergy;
			h.check(actual == whole && Math.abs(pending - fraction) < 0.0001f,
					reason + " 可用 " + actual + " 余额 " + pending + "，预期 " + whole + " 和 " + fraction);
		});
	}

	public void run(H h) {
		Arena.start(h);
		CatalystBracer bracer = h.give(new CatalystBracer());
		h.world("清空炼金能量", () -> Dungeon.energy = 0);
		h.use(bracer, CatalystBracer.AC_EQUIP);
		h.waitReady();
		h.require(h.get(() -> bracer.isEquipped(Dungeon.hero)), "装备手环成功");
		h.drink(h.give(new PotionOfMindVision()));
		balance(h, "未升级手环喝药", 1, 0);
		h.world("强化一次", () -> bracer.level(1));
		ArrayList<String> logs = new ArrayList<>();
		Signal.Listener<String> monitor = line -> { logs.add(line); return false; };
		h.world("监听手环提示", () -> GLog.update.add(monitor));
		try {
			h.read(h.give(new ScrollOfMagicMapping()));
			balance(h, "读卷轴", 2, 0.2f);
			String message = Messages.get(CatalystBracer.class, "energy_gain");
			h.check(logs.contains(message) && !message.contains("%") && !message.matches(".*[0-9].*"),
					"提示只写吸收了残余能量，仍累计小数");
			h.screenshot("energy-log");
		} finally {
			h.world("停止监听", () -> GLog.update.remove(monitor));
		}

		ScrollOfUpgrade upgrade = h.give(new ScrollOfUpgrade());
		h.use(upgrade, Scroll.AC_READ);
		h.frames(4);
		h.require(h.findWindow(WndBag.class) != null, "进入选物品窗口");
		h.closeWindows();
		h.waitReady();
		balance(h, "取消已鉴定卷轴不获能量", 2, 0.2f);
		h.saveAndReload();
		balance(h, "读档保留不足一点的余量", 2, 0.2f);
		for (int i = 0; i < 4; i++) h.drink(h.give(new PotionOfMindVision()));
		balance(h, "五次 1.2 完整累积", 7, 0);

		h.world("力量不足", () -> Dungeon.hero.STR = 8);
		h.drink(h.give(new PotionOfMindVision()));
		balance(h, "力量不达标无收益", 7, 0);
		h.world("恢复力量", () -> Dungeon.hero.STR = 10);
		CatalystBracer equipped = h.get(() -> (CatalystBracer) Dungeon.hero.belongings.secondaryArmor);
		h.use(equipped, CatalystBracer.AC_UNEQUIP);
		h.waitReady();
		h.require(h.get(() -> !equipped.isEquipped(Dungeon.hero)
				&& Dungeon.hero.belongings.backpack.contains(equipped)), "读档后的手环已卸入背包");
		h.read(h.give(new ScrollOfMagicMapping()));
		balance(h, "背包中的手环不生效", 7, 0);

		h.world("模拟旧档未到账的手环收益", () -> Dungeon.hero.alchemyEnergy = 3.5999999f);
		h.saveAndReload();
		balance(h, "旧档补发整数能量", 10, 0.6f);
		h.saveAndReload();
		balance(h, "再次保存读取不重复补发", 10, 0.6f);

		h.world("临时封存", () -> {
			EscapeCrystal crystal = new EscapeCrystal();
			crystal.storeHeroBelongings(Dungeon.hero);
			h.check(Dungeon.energy == 0 && Dungeon.hero.alchemyEnergy == 0, "整数和余量同时封存");
			Dungeon.energy = 9;
			Dungeon.hero.alchemyEnergy = 0.8f;
			crystal.restoreHeroBelongings(Dungeon.hero, null);
		});
		balance(h, "宝库临时余额不带回", 10, 0.6f);
		h.world("仅用手环所得能量炼金", () -> {
			h.require(new Bomb().collect() && new LawFragment().collect(), "材料齐全");
			Game.switchScene(AlchemyScene.class);
		});
		h.frames(40);
		h.get(() -> {
			((AlchemyScene) Game.scene()).populate(new ArrayList<>(Arrays.asList(new LawFragment(), new Bomb())), Dungeon.hero.belongings);
			return true;
		});
		h.frames(20);
		h.screenshot("energy-before");
		h.check(h.get(() -> {
			Reflect.call(Game.scene(), "combine", new Class[]{int.class}, 3);
			return Dungeon.hero.belongings.getItem(HolyBomb.class) != null && Dungeon.energy == 7;
		}), "实际合成神圣炸弹消耗三点");
		h.frames(10);
		h.screenshot("energy-after");
	}
}
