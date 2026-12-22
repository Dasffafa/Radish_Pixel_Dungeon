package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.TestRing;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfShockBomb;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfBenediction;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfCompression;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfDestruction;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTransmutation;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.utils.Random;
import java.util.List;
import java.util.Arrays;
import java.util.HashSet;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class CompressionRing implements Scenario {
	public String describe() { return "挤压之戒的测试工具、掉落与嬗变"; }

	@Override
	public void run(H h) {
		Arena.start(h);
		TestRing tool = h.give(new TestRing());
		h.world("戒指列表完整，旧存档的序号不变", () -> {
			int count = Reflect.call(tool, "total", new Class<?>[]{int.class}, 0);
			HashSet<Class<?>> choices = new HashSet<>();
			for (int i = 0; i < count; i++) {
				Class<?> cls = Reflect.call(tool, "idToRing", new Class<?>[]{int.class}, i);
				choices.add(cls);
				if (i == 0) h.check(cls == RingOfBenediction.class, "首项仍为祝福");
				if (i == 14) h.check(cls == RingOfDestruction.class, "旧末项仍为毁灭");
			}
			h.check(count == choices.size() && choices.equals(new HashSet<>(Arrays.asList(Generator.Category.RING.classes))),
					"测试工具无遗漏无重复，戒指种类 " + count);
			tool.execute(Dungeon.hero, "GIVE");
		});
		h.frames(3);
		Window window = h.findWindow(Window.class);
		h.checkFatal(window != null, "打开戒指测试工具");
		h.world("切换至法杖再切回戒指", () -> {
			OptionSlider category = Reflect.get(window, "o_category");
			for (int value : new int[]{1, 0}) {
				category.setSelectedValue(value);
				Reflect.call(category, "onChange", new Class<?>[0]);
				List<IconButton> buttons = Reflect.get(window, "iconButtonsList");
				h.check(buttons.size() == 16, "切换后只保留当前分类的 16 个按钮");
			}
			List<IconButton> buttons = Reflect.get(window, "iconButtonsList");
			Reflect.call(buttons.get(15), "onClick", new Class<?>[0]);
			OptionSlider level = Reflect.get(window, "o_level");
			level.setSelectedValue(7);
			Reflect.call(level, "onChange", new Class<?>[0]);
		});
		h.frames(3);
		h.screenshot("compression");
		h.world("创建已选戒指", () -> {
			Reflect.call(Reflect.get(window, "b_create"), "onClick", new Class<?>[0]);
			Ring ring = Dungeon.hero.belongings.getItem(RingOfCompression.class);
			h.check(ring != null && ring.level() == 7 && ring.isIdentified(), "末项生成已鉴定的 +7 挤压之戒");
		});
		h.closeWindows();
		h.world("普通生成和嬗变", () -> {
			Random.pushGenerator(1329L);
			try {
				float[] weights = Generator.Category.RING.probs;
				h.check(weights.length == Generator.Category.RING.classes.length, "每种戒指都有对应权重");
				for (int i = 0; i < weights.length; i++) {
					h.check(weights[i] == 1f, Generator.Category.RING.classes[i].getSimpleName() + " 权重为 1");
				}
				int direct = 0, changed = 0;
				Ring source = new RingOfBenediction();
				source.level(4);
				source.cursed = source.cursedKnown = true;
				for (int i = 0; i < 256; i++) {
					if (Generator.random(Generator.Category.RING) instanceof RingOfCompression) direct++;
					Ring result = (Ring) ScrollOfTransmutation.changeItem(source);
					if (result instanceof RingOfCompression) {
						changed++;
						h.check(result.level() == 4 && result.cursed && result.cursedKnown, "嬗变保留等级和已知诅咒");
					}
				}
				h.check(direct > 0, "普通生成挤压之戒 " + direct + " 次");
				h.check(changed > 0, "嬗变获得挤压之戒 " + changed + " 次");
			} finally {
				Random.popGenerator();
			}
		});
		Rat friend = Arena.dummy(h, Arena.c(15, 10));
		Rat enemy = Arena.dummy(h, Arena.c(11, 8));
		h.world("装备 +0 挤压之戒", () -> {
			friend.alignment = Char.Alignment.ALLY;
			RingOfCompression ring = new RingOfCompression();
			Dungeon.hero.belongings.ring = ring;
			ring.activate(Dungeon.hero);
		});
		WandOfShockBomb shock = h.give(new WandOfShockBomb());
		h.zap(shock, Arena.c(14, 10));
		h.rest(1);
		h.waitReady();
		h.check(friend.pos == Arena.c(17, 10) && friend.HP == friend.HT, "友军震爆仍只推两格，实际 " + h.cellStr(friend.pos));
		h.input("对敌人的击退仍可加强", () -> {
			Dungeon.hero.busy();
			Ballistica line = new Ballistica(enemy.pos, enemy.pos + 1, Ballistica.MAGIC_BOLT);
			WandOfBlastWave.throwChar(enemy, line, 2, false, true, new WandOfBlastWave());
			Dungeon.hero.spendAndNext(1);
		});
		h.waitReady();
		h.check(enemy.pos == Arena.c(14, 8), "敌人由两格增至三格，实际 " + h.cellStr(enemy.pos));
	}
}
