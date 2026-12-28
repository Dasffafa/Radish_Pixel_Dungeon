package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.AlchemyMaterial.LifeDew;
import com.shatteredpixel.shatteredpixeldungeon.items.AlchemyMaterial.SoulThread;
import com.shatteredpixel.shatteredpixeldungeon.items.SimpleController;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Muramasa;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static com.shatteredpixel.shatteredpixeldungeon.items.AlchemyMaterial.AC_USE;
import static com.shatteredpixel.shatteredpixeldungeon.items.SimpleController.AC_CONTROL;

public class MaterialActions implements Scenario {
	public String describe() { return "材料与控制器的禁用、圆球转向、挑战治疗和冷却快捷栏"; }

	@Override public void run(H h) {
		Arena.start(h, HeroClasses.MOONLIGHT);
		Hero hero = Dungeon.hero;
		h.detach(hero, Regeneration.class);
		h.setHeroHP(100, 200);
		LifeDew dew = h.give(new LifeDew());
		SoulThread thread = h.give(new SoulThread());
		SimpleController control = h.give(new SimpleController());
		Rat target = Arena.dummy(h, Arena.c(12, 10));
		h.world("圆球转向与禁用物品", () -> {
			dew.quantity(3);
			hero.skin = HeroClasses.MOONLIGHT_SKIN_SPHERE;
			hero.sphereAngle(90f);
			Buff.affect(hero, Muramasa.MuramasaMania.class);
		});
		float before = h.now();
		h.use(dew, AC_USE);
		h.use(thread, AC_USE);
		h.use(control, AC_CONTROL);
		h.check(h.now() == before && hero.sphereAngle() == 90f && dew.quantity() == 3 && hero.HP == 100,
				"狂热时不能用凝露，不转身");
		h.check(h.get(() -> !control.usesTargeting && !thread.usesTargeting && !GameScene.cancelCellSelector()),
				"狂热时不能进入瞄准");
		h.detach(hero, Muramasa.MuramasaMania.class);
		h.useAndWait(dew, AC_USE);
		h.check(hero.sphereAngle() == 0f && hero.HP == 100 && dew.quantity() == 3, "先转身不消耗");
		h.world("重新转向", () -> hero.sphereAngle(90f));
		h.useAndWait(thread, AC_USE);
		h.check(h.get(() -> hero.sphereAngle() == 0f && !thread.usesTargeting && !GameScene.cancelCellSelector()),
				"转身不提前选格");
		h.useOn(thread, AC_USE, target.pos);
		h.check(target.buff(BoundSoul.class) != null && hero.buff(BoundSoul.class) == null, "转正后仍可指定敌人");
		h.world("伤痛难愈", () -> Dungeon.challenges |= Challenges.DAMAGE_NO);
		h.useAndWait(dew, AC_USE);
		h.check(hero.HP == 101 && dew.desc().contains("1点") && !dew.desc().contains("6点"), "挑战时只恢复一点");
		h.world("挑战中流血", () -> Buff.affect(hero, Bleeding.class).set(3));
		h.useAndWait(dew, AC_USE);
		h.check(hero.HP == 102 && hero.buff(Bleeding.class) == null, "仍可止血，治疗不得超过一点");

		h.world("控制器冷却", () -> {
			Statistics.controllerReadyAt = Statistics.duration + 500;
			Dungeon.quickslot.setSlot(1, control);
			QuickSlotButton.refresh();
		});
		h.frames(5);
		before = h.now();
		h.input("连续点击冷却中的控制器", () -> {
			QuickSlotButton.target(target);
			QuickSlotButton[] buttons = Reflect.getStatic(QuickSlotButton.class, "instance");
			Object slot = Reflect.get(buttons[1], "slot");
			Reflect.call(slot, "onClick", new Class<?>[0]);
			h.check(QuickSlotButton.targetingSlot == -1, "冷却时未锁定瞄准");
			Reflect.call(slot, "onClick", new Class<?>[0]);
		});
		h.waitReady();
		h.check(h.now() == before && hero.pos == Arena.c(10, 10), "再按一次不移动、不普攻");
		h.world("冷却好转", () -> Statistics.controllerReadyAt = 0);
		h.use(control, AC_CONTROL);
		h.check(h.get(() -> control.usesTargeting && GameScene.cancelCellSelector()), "冷却结束能恢复瞄准");
	}
}
