package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.EnchantmentEffect;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Annoying;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.watabou.noosa.Gizmo;
import java.util.ArrayList;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class EnchantedFlight implements Scenario {

	public String describe() { return "附魔箭到达立即回调，尾光独立收束，复用、视野与未鉴定诅咒不串色"; }

	private static EnchantmentEffect.Afterglow active() {
		ArrayList<Gizmo> list = Reflect.get(Dungeon.hero.sprite.parent, "members");
		for (Gizmo g : list) {
			if (g instanceof EnchantmentEffect.Afterglow && g.alive) return (EnchantmentEffect.Afterglow)g;
		}
		return null;
	}

	public void run(H h) {
		Arena.start(h);
		int[] arrivals = {0};
		SpiritBow bow = new SpiritBow();
		MissileSprite arrow = new MissileSprite();
		int from = Arena.c(6, 10), to = Arena.c(14, 10);
		h.timeScale(0.25f);
		h.world("附魔箭向右飞行", () -> {
			Dungeon.hero.sprite.parent.add(arrow);
			bow.enchant(new Shocking());
			arrow.reset(from, to, bow.knockArrow(), () -> arrivals[0]++);
		});
		h.require(h.waitUntil(() -> arrow.alive && arrow.x > 186, 300), "长距离射击中途");
		h.screenshot("flight");
		h.require(h.waitUntil(() -> arrivals[0] > 0, 180), "第一次回调");
		EnchantmentEffect.Afterglow light = h.get(EnchantedFlight::active);
		h.check(h.get(() -> light != null && !arrow.alive && arrivals[0] == 1),
				"命中回调已执行，飞行精灵已回收，尾光仍在");
		h.screenshot("fading");
		h.world("立即复用精灵发射未识别的诅咒箭", () -> {
			bow.enchant(new Annoying());
			bow.cursedKnown = false;
			arrow.reset(to, from, bow.knockArrow(), () -> arrivals[0]++);
			h.check(Reflect.get(arrow, "trail") == null, "复用不继承上一支箭的拖尾");
		});
		h.require(h.waitUntil(() -> arrivals[0] == 2, 300), "第二次回调");
		h.check(h.get(() -> active() == null), "前一支箭消散，未识别诅咒没有余辉");
		h.world("斜向发射", () -> {
			bow.enchant(new Shocking());
			arrow.reset(Arena.c(14, 12), Arena.c(6, 8), bow.knockArrow(), () -> arrivals[0]++);
		});
		h.require(h.waitUntil(() -> arrow.x < 134 && arrow.alive, 300), "斜向射击中途");
		h.screenshot("diagonal");
		h.require(h.waitUntil(() -> arrivals[0] == 3, 180), "第三次回调");
		h.check(h.get(() -> light != null && active() == light), "旧余辉已复用");
		h.get(() -> {
			Dungeon.level.heroFOV[Arena.c(6, 8)] = false;
			return true;
		});
		h.frames(3);
		h.check(h.get(() -> active() == null && arrivals[0] == 3), "视野丢失立即收尾，回调没有重复");
	}
}
