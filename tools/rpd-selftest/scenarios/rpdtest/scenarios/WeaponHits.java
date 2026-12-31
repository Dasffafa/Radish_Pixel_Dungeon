package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.effects.SwordSlashEffect;
import com.shatteredpixel.shatteredpixeldungeon.effects.WeaponHitEffect;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.WeaponFamily;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.WeaponFamily.Form;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class WeaponHits implements Scenario {
	public String describe() { return "斩击、打击、突刺命中表现，投射来源、特殊刀光、视野与特效复用"; }

	private List<Form> active() {
		Group layer = Reflect.get(Game.scene(), "effects");
		ArrayList<Gizmo> list = Reflect.get(layer, "members");
		ArrayList<Form> forms = new ArrayList<>();
		for (Gizmo g : list) {
			if (g instanceof WeaponHitEffect && g.alive) forms.add(Reflect.<WeaponFamily>get(g, "family").form);
		}
		return forms;
	}

	private void captureSlash(H h, String name) {
		h.require(h.waitUntil(() -> {
			Group layer = Reflect.get(Game.scene(), "effects");
			for (Gizmo g : Reflect.<ArrayList<Gizmo>>get(layer, "members")) {
				if (!(g instanceof WeaponHitEffect) || !g.alive || Reflect.get(g, "family") != WeaponFamily.SWORD) continue;
				SwordSlashEffect slash = Reflect.get(g, "slash");
				return Reflect.<Integer>get(slash, "curFrame") == 4 && slash.scale.x < slash.scale.y;
			}
			return false;
		}, 150), "剑光横扫到中段，弧深小于横扫长度");
		h.screenshot(name);
	}

	public static class Dodger extends Rat {
		@Override public int defenseSkill(Char enemy) { return Char.INFINITE_EVASION; }
	}

	@Override public void run(H h) {
		Arena.start(h);
		Hero hero = Dungeon.hero;
		Rat left = Arena.dummy(h, Arena.c(8, 9));
		Rat middle = Arena.dummy(h, Arena.c(10, 8));
		Rat right = Arena.dummy(h, Arena.c(12, 9));
		Rat dodge = h.spawn(new Dodger(), Arena.c(10, 11));
		h.timeScale(0.18f);
		h.world("三种实际武器命中", () -> {
			Reflect.set(hero, "attackSkill", Char.INFINITE_ACCURACY);
			hero.belongings.setWeapon(new Greatsword());
			h.require(hero.attack(left), "巨剑命中");
			hero.belongings.setWeapon(new Spear());
			h.require(hero.attack(middle), "长矛命中");
			hero.belongings.setWeapon(new WarHammer());
			h.require(hero.attack(right), "战锤命中");
		});
		h.frames(6);
		h.check(h.get(() -> active().equals(Arrays.asList(Form.SLASH, Form.PIERCE, Form.STRIKE))),
				"每次命中只出现一次相应的武器特效");
		h.screenshot("three");
		captureSlash(h, "sweep");
		h.frames(12);
		h.screenshot("follow");
		h.timeScale(1f);
		h.frames(60);
		h.check(h.get(() -> active().isEmpty()), "同屏三种效果按时回收");

		h.timeScale(0.18f);
		h.world("换成锤子投飞镖，格挡也有命中表现", () -> {
			Buff.affect(left, Barrier.class).setShield(150);
			int hp = left.HP;
			h.check(hero.shoot(left, new Dart()) && left.HP == hp && left.shielding() < 150, "飞镖命中护盾");
			hero.belongings.setWeapon(new Sword());
			h.check(hero.attack(right), "普通剑命中");
		});
		h.frames(6);
		h.check(h.get(() -> active().size() == 2 && active().contains(Form.PIERCE) && active().contains(Form.SLASH)),
				"对象回收再用，飞镖不沿用主手打击");
		h.screenshot("shield");
		captureSlash(h, "sword");
		h.timeScale(1f);
		h.frames(60);
		h.world("专属演出、关闭剑光、隐藏目标和闪避不触发额外特效", () -> {
			hero.belongings.setWeapon(new KillBoatSword());
			h.check(hero.attack(left), "斩舰刀命中");
			hero.belongings.setWeapon(new Greatsword());
			SwordSlashEffect.enabled = false;
			try {
				h.check(hero.attack(middle), "关闭剑光不影响攻击");
			} finally {
				SwordSlashEffect.enabled = true;
			}
			hero.belongings.setWeapon(new Mace());
			Dungeon.level.heroFOV[right.pos] = false;
			h.check(hero.attack(right), "隐藏目标仍能结算");
			h.check(!hero.attack(dodge), "未命中");
		});
		h.frames(3);
		h.check(h.get(() -> active().isEmpty()), "未播放普通命中特效");
		h.world("无武器", () -> {
			hero.belongings.setWeapon(null);
			h.check(hero.attack(middle), "空手命中");
		});
		h.frames(3);
		h.check(h.get(() -> active().isEmpty()), "空手不套用武器类别");
	}
}
