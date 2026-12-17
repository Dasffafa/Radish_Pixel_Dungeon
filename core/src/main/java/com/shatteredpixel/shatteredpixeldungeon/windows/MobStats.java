package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.damage.WeaponMatchup;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.WeaponFamily.Form;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.Image;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;

import java.util.HashMap;
import java.util.Locale;

class MobStats extends Button {

	// 查看不能调用伤害、护甲掷骰。只列固定的基础近战数据，特殊攻击和动态数值不从父类推断。
	private static final HashMap<Class<?>, String[]> BASE = new HashMap<>();
	static {
		base(Rat.class, "1-4", "0-1", 8);
		base(Snake.class, "1-4", "0", 10);
		base(Gnoll.class, "1-6", "0-2", 10);
		base(Crab.class, "1-7", "0-4", 12);
		base(Headcrab.class, "1-7", "0-4", 12);
		base(Brute.class, "5-25", "0-8", 20);
		base(ArmoredBrute.class, "5-25", "4-12", 20);
		base(Swarm.class, "1-4", "0", 10);
		base(Frog.class, "1-5", "0-2", 9);
		base(Slime.class, "2-5", "0", 12);
		base(Skeleton.class, "2-10", "0-5", 12);
		base(Thief.class, "1-10", "0-3", 12);
		base(Guard.class, "4-12", "0-7", 12);
		base(DM100.class, "2-8", "0-4", 11);
		base(Bat.class, "5-18", "0-4", 16);
		base(Spinner.class, "10-20", "0-6", 22);
		base(DM200.class, "10-25", "0-8", 20);
		base(DM201.class, "15-25", "0-8", 20);
		base(Shaman.RedShaman.class, "5-10", "0-6", 18);
		base(Shaman.BlueShaman.class, "5-10", "0-6", 18);
		base(Shaman.PurpleShaman.class, "5-10", "0-6", 18);
		base(Ghoul.class, "16-22", "0-4", 24);
		base(Monk.class, "12-25", "0-2", 30);
		base(Senior.class, "16-25", "0-2", 30);
		base(Warlock.class, "12-18", "0-8", 25);
		base(Golem.class, "25-30", "0-12", 28);
		base(Succubus.class, "25-30", "0-10", 40);
		base(Eye.class, "20-30", "0-10", 30);
		base(Scorpio.class, "30-40", "0-16", 36);
		base(RipperDemon.class, "15-25", "0-4", 30);
		base(CrystalGuardian.class, "10-16", "0-10", 20);
		base(CrystalWisp.class, "5-10", "0-5", 18);
		base(GnollGeomancer.class, "3-6", "0-6", 20);
		base(GnollSapper.class, "1-6", "0-6", 18);
		base(RotLasher.class, "10-20", "0-8", 25);
		base(DM300.class, "15-25", "0-10", 20);
		base(DwarfKing.class, "15-25", "0-10", 26);
	}

	private static void base(Class<? extends Mob> type, String damage, String armor, int accuracy) {
		BASE.put(type, new String[]{damage, armor, String.valueOf(accuracy)});
	}

	static final int HEIGHT = 42;
	private final Image[] icons = new Image[16];
	private final RenderedTextBlock[] values = new RenderedTextBlock[16];
	private int next;

	MobStats(Mob mob) {
		WeaponMatchup profile = WeaponMatchup.of(mob);
		for (Form form : new Form[]{Form.PIERCE, Form.STRIKE, Form.SLASH}) {
			multiplier(FloatingText.formIcon(form), profile.factor(form));
		}
		for (DamageType type : new DamageType[]{DamageType.FIRE, DamageType.FROST,
				DamageType.LIGHTNING, DamageType.TOXIC, DamageType.CORROSIVE}) {
			multiplier(FloatingText.icon(type.getFloatingTextIcon()), mob.isImmuneTo(type) ? 0 : mob.resistanceTo(type));
		}
		String[] base = BASE.get(mob.getClass());
		entry(new BuffIcon(BuffIndicator.HEART, false), mob.HP + "/" + mob.HT);
		entry(new BuffIcon(BuffIndicator.WEAPON, false), base == null ? "?" : base[0]);
		entry(FloatingText.icon(FloatingText.SHIELDING), base == null ? "?" : base[1]);
		entry(new BuffIcon(BuffIndicator.DUEL_EVASIVE, false), String.valueOf(mob.defenseSkill));
		entry(new BuffIcon(BuffIndicator.MIND_VISION, false), base == null ? "?" : base[2]);
		// 装备的攻速诅咒会消耗随机数，迅捷刻印会改写寻路缓存，查看窗口不能触发这些结算。
		entry(new BuffIcon(BuffIndicator.TIME, false), mob.mobEquipment.weapon == null ? number(mob.attackDelay()) : "?");
		entry(new BuffIcon(BuffIndicator.HASTE, false), mob.mobEquipment.armor == null ? number(mob.speed()) : "?");
		entry(FloatingText.icon(FloatingText.EXPERIENCE), mob.EXP > 0 ? mob.EXP + "/" + mob.maxLvl : "0");
	}

	private static String number(float value) {
		return value == (int)value ? String.valueOf((int)value) : String.format(Locale.ROOT, "%.2f", value).replaceFirst("0$", "");
	}

	private void multiplier(Image icon, float factor) {
		entry(icon, factor == 1 ? "1.0" : number(factor));
		values[next - 1].hardlight(factor > 1 ? 0xFF6666 : factor < 1 ? 0x66FF88 : 0xBBBBBB);
	}

	private void entry(Image icon, String value) {
		add(icons[next] = icon);
		add(values[next] = PixelScene.renderTextBlock(value, 6));
		next++;
	}

	@Override
	protected void layout() {
		super.layout();
		if (values == null) return;
		float cell = width / 4;
		for (int i = 0; i < next; i++) {
			Image icon = icons[i];
			RenderedTextBlock value = values[i];
			if (value.width() + icon.width() + 2 > cell) {
				value.zoom((cell - icon.width() - 2) / value.width());
			}
			float left = x + i % 4 * cell;
			float top = y + i / 4 * 10 + (i >= 8 ? 2 : 0);
			icon.x = left + Math.max(0, (cell - icon.width() - 2 - value.width()) / 2);
			icon.y = top;
			PixelScene.align(icon);
			value.setPos(icon.x + icon.width() + 2, top + (7 - value.height()) / 2);
			PixelScene.align(value);
		}
	}

	@Override
	protected void onClick() {
		GameScene.show(new WndMessage(Messages.get(WndInfoMob.class, "stat_help")));
	}
}
