package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MoonLight;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MoonLight.WndWeaponTransform;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Senbon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ItemButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class MoonlightTrade implements Scenario {
	public String describe() { return "月华和代班猫不收职业专属武器，交换前复核背包并保留同类二阶奖励"; }

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		MagesStaff staff = h.give(new MagesStaff(new WandOfFrost()));
		SpiritBow bow = h.get(() -> Dungeon.hero.belongings.getItem(SpiritBow.class));
		Pickaxe pickaxe = h.give(new Pickaxe());
		Sword sword = h.give(new Sword());
		ThrowingKnife knives = h.give(new ThrowingKnife());
		MoonLight npc = h.spawn(new MoonLight(), Arena.c(11, 10));
		WndWeaponTransform wnd = show(h, npc, "moon-trade");
		h.world("选择与交付", () -> {
			Hero hero = Dungeon.hero;
			WndBag.ItemSelector selector = Reflect.get(wnd, "weaponSelector");
			h.check(!selector.itemSelectable(staff) && staff.isClassSpecific(), "老魔杖即使已灌注也不能交");
			h.check(!selector.itemSelectable(bow), "灵能短弓和盒装粉笔不能交");
			h.check(!selector.itemSelectable(pickaxe), "矿镐不能交");
			h.check(selector.itemSelectable(hero.belongings.weapon), "允许直接选普通主手");
			h.check(selector.itemSelectable(sword) && selector.itemSelectable(knives), "普通近战和投掷武器均可交换");
			h.check(!selector.itemSelectable(new Sword()), "不属于背包的物品不能交");
			h.check(!selector.textPrompt().contains("!!!") && !selector.textPrompt().contains("Ms:"), "选择提示存在");
			ItemButton input = Reflect.get(wnd, "btnWeaponInput");
			RedButton confirm = Reflect.get(wnd, "btnTransform");
			input.item(staff);
			Reflect.call(confirm, "onClick", new Class[0]);
			h.require(npc.isAlive() && hero.belongings.backpack.contains(staff), "绕过选择器也不会交走法杖或消耗委托");
			input.item(sword);
			sword.detachAll(hero.belongings.backpack);
			Reflect.call(confirm, "onClick", new Class[0]);
			h.check(Dungeon.level.mobs.contains(npc) && input.item() == null, "提交前离开背包的武器不能兑换");
			h.require(sword.collect(), "武器放回背包");
			selector.onSelect(sword);
			Reflect.call(confirm, "onClick", new Class[0]);
			h.check(!Dungeon.level.mobs.contains(npc), "成功交换后委托完成");
			h.check(!hero.belongings.contains(sword), "只交出选中的武器");
			int rewards = 0;
			for (Item item : hero.belongings) {
				if (item instanceof MeleeWeapon && item != pickaxe && ((MeleeWeapon)item).tier == 2) {
					rewards++;
					h.check(item.isIdentified() && !item.cursed && !((MeleeWeapon)item).hasCurseEnchant()
							&& item.level() == 0, "奖励已鉴定、无诅咒且没有额外升级");
				}
			}
			h.check(rewards == 1, "得到一份二阶近战武器");
		});
		h.waitReady();
		h.world("代班猫", () -> Dungeon.hero.heroClass = HeroClasses.MOONLIGHT);
		MoonLight cat = h.spawn(new MoonLight(), Arena.c(9, 10));
		WndWeaponTransform catWnd = show(h, cat, "cat-trade");
		h.world("投掷武器", () -> {
			WndBag.ItemSelector selector = Reflect.get(catWnd, "weaponSelector");
			h.check(!selector.itemSelectable(staff) && !selector.itemSelectable(bow), "代班猫也不收职业专属武器");
			knives.quantity(3);
			confirm(catWnd, knives);
			h.check(knives.quantity() == 2 && !Dungeon.level.mobs.contains(cat), "一叠投掷武器只收走一件");
			int rewards = 0;
			for (Item item : Dungeon.hero.belongings) {
				if (item instanceof MissileWeapon && ((MissileWeapon)item).tier == 2) {
					rewards++;
					h.check(item.isIdentified() && !item.cursed && !((MissileWeapon)item).hasCurseEnchant()
							&& item.level() == 0, "投武奖励已鉴定、零级、无诅咒");
					if (item instanceof Senbon) {
						h.check(!item.stackable && item.quantity() == 1, "千本每次发放一束");
					} else {
						h.check(item.stackable && item.quantity() >= 2 && item.quantity() <= 4,
								"普通投武奖励为二至四件一组");
					}
				}
			}
			h.check(rewards == 1, "代班猫给出一份二阶投掷武器");
		});
		h.waitReady();
		equipped(h, true);
		equipped(h, false);
	}

	private WndWeaponTransform show(H h, MoonLight npc, String shot) {
		h.world("打开委托", () -> GameScene.show(new WndWeaponTransform(null, npc)));
		h.frames(20);
		if (shot != null) h.screenshot(shot);
		return h.findWindow(WndWeaponTransform.class);
	}

	private void confirm(WndWeaponTransform wnd, Item item) {
		WndBag.ItemSelector selector = Reflect.get(wnd, "weaponSelector");
		selector.onSelect(item);
		Reflect.call(Reflect.get(wnd, "btnTransform"), "onClick", new Class[0]);
	}

	private void equipped(H h, boolean offhand) {
		MoonLight npc = h.spawn(new MoonLight(), Arena.c(10, offhand ? 9 : 11));
		WndWeaponTransform wnd = show(h, npc, null);
		h.world(offhand ? "交换副手" : "满包交换主手", () -> {
			Hero hero = Dungeon.hero;
			KindOfWeapon main = hero.belongings.weapon;
			if (offhand) hero.belongings.secondWep = new Sword();
			KindOfWeapon item = offhand ? hero.belongings.secondWep : main;
			if (!offhand) {
				while (hero.belongings.backpack.items.size() < hero.belongings.backpack.capacity()) {
					hero.belongings.backpack.items.add(new Sword());
				}
			}
			item.cursed = true;
			confirm(wnd, item);
			h.require(item.isEquipped(hero) && Dungeon.level.mobs.contains(npc), "无法卸下时保留装备和委托");
			item.cursed = false;
			confirm(wnd, item);
			h.check(!Dungeon.level.mobs.contains(npc) && !hero.belongings.contains(item), "能卸下时只交出这把武器");
			if (offhand) {
				h.check(hero.belongings.secondWep == null && hero.belongings.weapon == main, "交换副手不影响主手");
			} else {
				Heap drop = Dungeon.level.heaps.get(hero.pos);
				h.check(hero.belongings.weapon == null && drop != null && drop.peek() instanceof MeleeWeapon
						&& ((MeleeWeapon)drop.peek()).tier == 2, "背包已满时主手卸下，二阶武器落在脚下");
			}
		});
		h.waitReady();
	}
}
