package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.*;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CircleSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUpgrade;
import com.watabou.noosa.Gizmo;
import com.watabou.utils.Reflection;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class RingText implements Scenario {
	public String describe() { return "检查随机外观名、戒指升级预览的数值、负号和未知诅咒"; }

	private void labels(H h, Class<? extends Item> type, String field) {
		Map<String, ?> labels = Reflect.getStatic(type, field);
		Set<String> names = new HashSet<>();
		for (String key : labels.keySet()) {
			String name = Messages.get(type, key);
			h.check(!name.isEmpty() && !name.contains(Messages.NO_TEXT_FOUND) && names.add(name),
					Messages.lang() + " " + type.getSimpleName() + " " + key + " " + name);
		}
	}

	private void hiddenCurses(H h) {
		for (Class<?> type : Generator.Category.RING.classes) {
			Ring ring = (Ring) Reflection.newInstance(type);
			ring.setKnown();
			ring.cursedKnown = false;
			List<String> normal = Arrays.asList(ring.upgradeStat1(0), ring.upgradeStat2(0), ring.upgradeStat3(0));
			ring.cursed = true;
			h.check(normal.equals(Arrays.asList(ring.upgradeStat1(0), ring.upgradeStat2(0), ring.upgradeStat3(0))),
					type.getSimpleName() + " 不提前暴露诅咒");
			for (int i = 0; i < normal.size(); i++) {
				if (normal.get(i) != null) {
					h.check(Messages.isAvailable(type, "upgrade_stat_name_" + (i+1)), type.getSimpleName() + " 预览文字 " + i);
				}
			}
		}
	}

	private WndUpgrade preview(H h, Item item, String... expected) {
		WndUpgrade wnd = new WndUpgrade(new ScrollOfUpgrade(), item, false);
		List<Gizmo> children = Reflect.get(wnd, "members");
		Set<String> values = new LinkedHashSet<>();
		for (Gizmo child : children) {
			if (child instanceof RenderedTextBlock) values.add(((RenderedTextBlock) child).text());
		}
		h.check(values.containsAll(Arrays.asList(expected)) && !values.toString().contains(Messages.NO_TEXT_FOUND),
				item.getClass().getSimpleName() + " " + Messages.lang() + " " + values);
		return wnd;
	}

	private void checkValues(H h, Languages lang) {
		Messages.setup(lang);
		labels(h, Ring.class, "gems");
		labels(h, Potion.class, "colors");
		labels(h, Scroll.class, "runes");
		hiddenCurses(h);
		WornShortsword sword = new WornShortsword();
		preview(h, sword.identify(), sword.min(0) + (lang == Languages.CHINESE ? "~" : "-") + sword.max(0)).destroy();
		RingOfEnergy energy = new RingOfEnergy();
		preview(h, energy.identify(), "15%", "32.25%").destroy();
		energy.activate(Dungeon.hero);
		h.check(Math.abs(RingOfEnergy.wandChargeMultiplier(Dungeon.hero) - 1.15f) < 0.0001f, "充能倍率");
		energy.onLoss(Dungeon.hero);
		RingOfHaste haste = new RingOfHaste();
		preview(h, haste.identify(), "20%", "44%").destroy();
		haste.activate(Dungeon.hero);
		h.check(Math.abs(RingOfHaste.speedMultiplier(Dungeon.hero) - 1.2f) < 0.0001f, "移速倍率");
		haste.onLoss(Dungeon.hero);
		RingOfCompression compression = new RingOfCompression();
		compression.identify();
		preview(h, compression, "+1", "x1.25").destroy();
		compression.cursed = true;
		h.check(compression.statsInfo().contains("-2") && !compression.statsInfo().contains("+-"), "挤压之戒负值符号");
		preview(h, compression, "-2", "-1", "x1").destroy();
		compression.activate(Dungeon.hero);
		h.check(RingOfCompression.collisionDamageMultiplier(Dungeon.hero) == 1f
				&& RingOfCompression.knockbackDistanceBonus(Dungeon.hero) == -2, "诅咒挤压仅影响击退距离");
		compression.onLoss(Dungeon.hero);
		RingOfTenacity tenacity = new RingOfTenacity();
		preview(h, tenacity.identify(), "10%", "5%").destroy();
		RingOfTenacity second = new RingOfTenacity();
		second.identify();
		Dungeon.hero.belongings.ring = tenacity;
		Dungeon.hero.belongings.misc = second;
		tenacity.activate(Dungeon.hero);
		second.activate(Dungeon.hero);
		String text = tenacity.statsInfo();
		h.check(text.contains("10.25%") && text.contains("15.6%")
				&& Math.abs(RingOfTenacity.damageMultiplier(Dungeon.hero) - 0.844f) < 0.0001f, "恒定之戒合计");
		Dungeon.hero.belongings.weapon = new CircleSword();
		preview(h, tenacity, "0%", "15.76%").destroy();
		text = tenacity.statsInfo();
		h.check(text.contains("15.76%") && text.contains("27.63%") && !text.contains("15.6%")
				&& RingOfTenacity.damageMultiplier(Dungeon.hero) == 1f
				&& Math.abs(RingOfTenacity.attackMultiplier(Dungeon.hero) - 1.27628f) < 0.0001f, "轮刃不减伤");
		tenacity.onLoss(Dungeon.hero);
		second.onLoss(Dungeon.hero);
		Dungeon.hero.belongings.ring = null;
		Dungeon.hero.belongings.misc = null;
		Dungeon.hero.belongings.weapon = null;
		RingOfFuror furor = new RingOfFuror();
		furor.identify();
		furor.cursed = true;
		GameScene.show(preview(h, furor, "-40%", "-20%"));
	}

	public void run(H h) {
		Arena.start(h);
		for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
			h.world("戒指和负数预览", () -> checkValues(h, lang));
			h.frames(190);
			h.screenshot(lang.name() + "-furor");
			h.closeWindows();
		}
	}
}
