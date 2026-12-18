package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.effects.EclipseRing;
import com.shatteredpixel.shatteredpixeldungeon.effects.EnchantmentEffect;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Eclipse;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CompositeCrossbow;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.glwrap.Vertexbuffer;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import java.util.ArrayList;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class EclipseWave implements Scenario {
	public String describe() { return "女猎手普通箭与特种箭分离，日蚀暗环、贴墙与视野内溅射"; }

	private EclipseRing ring() {
		Group effects = Reflect.get(Game.scene(), "effects");
		ArrayList<Gizmo> list = Reflect.get(effects, "members");
		for (Gizmo g : list) if (g instanceof EclipseRing && g.alive) return (EclipseRing)g;
		return null;
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		SpiritBow bow = h.get(() -> Dungeon.hero.belongings.getItem(SpiritBow.class));
		Eclipse eclipse = new Eclipse();
		Rat target = Arena.dummy(h, Arena.c(13,10));
		Rat nearby = Arena.dummy(h, Arena.c(8,12));
		Rat hidden = Arena.dummy(h, Arena.c(7,8));
		h.world("女猎手弹药", () -> {
			bow.enchant(null);
			h.check(ItemSpriteSheet.HUNTRESS_ARROW.equals(bow.knockArrow().image()), "普通箭使用独立图块");
			h.check(ItemSpriteSheet.SPIRIT_ALT_ARROW.equals(bow.altknockArrow().image())
					&& ItemSpriteSheet.SPIRIT_ARROW.equals(new CompositeCrossbow().combinedArrow().image()), "特殊箭与复合弩保留原图");
			h.check(EnchantmentEffect.look(bow.knockArrow(), Dungeon.hero) == null, "无附魔没有彩色尾迹");
			bow.enchant(eclipse);
			EnchantmentEffect.Look look = EnchantmentEffect.look(bow.knockArrow(), Dungeon.hero);
			h.check(look != null && Reflect.<Integer>get(look, "color") == eclipse.glowing().color, "箭矢使用日蚀附魔色");
			Reflect.set(Dungeon.hero, "attackSkill", Char.INFINITE_ACCURACY);
		});
		h.frames(35);
		float time = h.now();
		h.timeScale(0.25f);
		h.world("日蚀射击", () -> {
			Dungeon.level.heroFOV[hidden.pos] = false;
			h.check(Dungeon.hero.shoot(target, bow.knockArrow()), "日蚀灵能箭命中");
			h.check(target.HP < target.HT && nearby.HP < nearby.HT && hidden.HP == hidden.HT, "只波及视野内其他敌人");
		});
		h.frames(5);
		EclipseRing wave = h.get(this::ring);
		h.require(wave != null, "在角色位置展开暗环");
		float start = h.get(() -> wave.scale.x);
		h.screenshot("inner");
		h.frames(36);
		h.check(h.get(() -> wave.alive && wave.scale.x > start && wave.alpha() < 1), "暗环向外扩散并渐隐");
		h.screenshot("outer");
		Vertexbuffer buffer = h.get(() -> Reflect.get(wave, "buffer"));
		h.timeScale(2);
		h.frames(35);
		h.check(h.get(this::ring) == null && h.now() == time, "特效自行结束，不消耗回合");
		h.check(h.get(() -> buffer != null && !Reflect.<ArrayList<Vertexbuffer>>getStatic(Vertexbuffer.class, "buffers").contains(buffer)),
				"动画结束后释放绘图缓冲");
		h.world("零伤害", () -> h.check(eclipse.proc(bow, Dungeon.hero, target, 0) == 0, "零伤害不触发"));
		h.frames(3);
		h.check(h.get(this::ring) == null, "零伤害没有暗环");
		h.setTerrain(Arena.c(9,10), Terrain.WALL);
		h.world("贴墙", () -> {
			int before = nearby.HP;
			h.check(eclipse.proc(bow, Dungeon.hero, target, 20) == 20 && nearby.HP == before, "贴墙不触发日蚀");
		});
		h.frames(3);
		h.check(h.get(this::ring) == null, "贴墙没有暗环");
	}
}
