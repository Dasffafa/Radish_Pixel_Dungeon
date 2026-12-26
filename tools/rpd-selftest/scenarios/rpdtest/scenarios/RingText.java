package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.*;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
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
		h.check(compression.statsInfo().contains("_0_") && compression.statsInfo().contains("_1_")
				&& !compression.statsInfo().contains("-2"), "诅咒挤压不会降低基础距离和伤害");
		preview(h, compression, "0", "x1").destroy();
		h.check(compression.upgradeStat1(1).equals("0"), "升到 +1 仍没有额外击退");
		compression.activate(Dungeon.hero);
		h.check(RingOfCompression.collisionDamageMultiplier(Dungeon.hero) == 1f
				&& RingOfCompression.knockbackDistanceBonus(Dungeon.hero) == -2, "负的效果等级保留用于抵消第二枚戒指");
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
		RingOfTenacity unknown = new RingOfTenacity();
		unknown.setKnown();
		unknown.level(8);
		unknown.cursed = true;
		unknown.cursedKnown = false;
		h.check(!unknown.isIdentified() && unknown.statsInfo().contains("15.76%")
				&& !unknown.statsInfo().contains("10%"), "轮刃下的典型值不读未知等级或诅咒");
		h.check(tenacity.desc().contains(lang == Languages.CHINESE ? "必暴" : "Guaranteed"), "必暴效果例外");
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

	private void knockback(H h) {
		RingOfCompression cursed = new RingOfCompression();
		RingOfCompression normal = new RingOfCompression();
		WandOfBlastWave wand = h.give(new WandOfBlastWave());
		h.world("单枚诅咒戒指", () -> {
			cursed.identify();
			cursed.cursed = true;
			Dungeon.hero.belongings.ring = cursed;
			cursed.activate(Dungeon.hero);
			wand.curCharges = wand.maxCharges;
		});
		Rat east = Arena.dummy(h, Arena.c(12, 10));
		h.zap(wand, east.pos);
		h.frames(30);
		h.check(h.get(() -> east.pos) == Arena.c(15, 10), "单戴诅咒戒指仍击退 3 格");
		h.world("另一枚戒指的加成被抵消", () -> {
			normal.identify();
			Dungeon.hero.belongings.misc = normal;
			normal.activate(Dungeon.hero);
			h.check(normal.statsInfo().contains("_0_") && RingOfCompression.collisionDamageMultiplier(Dungeon.hero) == 1f,
					"双戒合计无加成");
		});
		Rat west = Arena.dummy(h, Arena.c(8, 10));
		h.zap(wand, west.pos);
		h.frames(30);
		h.check(h.get(() -> west.pos) == Arena.c(5, 10), "合计为负时仍击退 3 格");
		h.world("单枚正常戒指", () -> {
			cursed.onLoss(Dungeon.hero);
			Dungeon.hero.belongings.ring = null;
			wand.curCharges = wand.maxCharges;
		});
		Rat north = Arena.dummy(h, Arena.c(10, 8));
		h.zap(wand, north.pos);
		h.frames(30);
		h.check(h.get(() -> north.pos) == Arena.c(10, 4), "正常 +0 戒指击退 4 格");
	}

	public void run(H h) {
		Arena.start(h);
		for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
			h.world("戒指和负数预览", () -> checkValues(h, lang));
			h.waitForBadges();
			h.require(h.findWindow(WndUpgrade.class) != null, "截图前已打开升级预览");
			h.screenshot(lang.name() + "-furor");
			h.closeWindows();
		}
		knockback(h);
	}
}
