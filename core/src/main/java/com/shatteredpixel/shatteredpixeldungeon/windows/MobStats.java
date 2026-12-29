package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify.TransmogRat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.MechStatue;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.RegionBoss;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DemonEgg;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DemonWind;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.TrollGod;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.*;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.damage.WeaponMatchup;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.WeaponFamily.Form;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.Image;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;

import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;

import java.util.HashMap;
import java.util.Locale;

class MobStats extends Button {

	// 查看不能调用伤害、护甲掷骰。额外伤害和动态数值不从父类推断。
	private static final HashMap<Class<?>, String[]> BASE = new HashMap<>();
	static {
		base(Rat.class, "1-4", "0-1", 8);
		base(FetidRat.class, "1-4", "0-3", 12);
		base(GnollTrickster.class, "1-6", "0-2", 16);
		base(GreatCrab.class, "1-7", "0-4", 12);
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
		base(Necromancer.NecroSkeleton.class, "2-10", "0-5", 12);
		base(Thief.class, "1-10", "0-3", 12);
		base(Jailer.class, "2-8", "1-3", 12);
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
		base(DragonCore.class, "0", "0", 0);
		base(PrimedBomb.class, "0", "0", 0);
		base(MechStatue.class, "0", "0-20", 0);
		base(Albino.class, "1-4", "0-1", 8);
		base(GiantWorm.class, "1-3", "0-2", 8);
		base(Mayfly.class, "0", "0-2", 8);
		base(Dog.class, "2-5", "1-2", 12);
		base(Goblin.class, "2-3", "1-3", 14);
		base(CausticSlime.class, "2-5", "0", 12);
		base(Bandit.class, "1-10", "0-3", 12);
		base(Prisoner.class, "2-12", "1-4", 15);
		base(Torturer.class, "5", "2", 12);
		base(Grudge.class, "4-12", "0", 14);
		base(DM175.class, "4-15", "1-6", 16);
		base(Drake.class, "8-15", "2-4", 20);
		base(GnollZealot.class, "5-10", "0-6", 18);
		base(Gorgon.class, "15-25", "1-8", 30);
		base(ShieldMage.class, "10-16", "1-6", 30);
		base(Artillerist.class, "12-18", "1-6", 26);
		base(RoyalGuard.class, "?", "?", 30);
		base(DemonLord.class, "?", "1-10", 30);
		base(ClusteredSkeleton.class, "20-35", "2-6", 35);
		base(TrollGod.class, "0", "0-15", 0);
		base(TrollGod.LeftHand.class, "0", "0-15", 0);
		base(TrollGod.RightHand.class, "0", "0", 0);
		base(DemonEgg.class, "0", "0", 0);
		base(DemonWind.class, "0", "0", 0);
		base(YogDzewa.Larva.class, "15-25", "0-4", 30);
		base(YogOrgan.Shadow.class, "15-25", "0-4", 30);
		base(YogOrgan.Heart.class, "18-36", "0-15", 36);
		base(YogOrgan.Brain.class, "18-36", "4-23", 36);
		base(YogOrgan.Teeth.class, "33-66", "0-15", 36);
		base(Deminion.class, "1", "0-5", 30);
		base(Deviloon.class, "20-30", "0-10", 20);
		base(Acidic.class, "30-40", "0-16", 36);
		BASE.put(Necromancer.class, new String[]{"?", "0-5", "?"});
		BASE.put(SpectralNecromancer.class, new String[]{"?", "0-5", "?"});
	}

	private static void base(Class<? extends Mob> type, String damage, String armor, int accuracy) {
		BASE.put(type, new String[]{damage, armor, String.valueOf(accuracy)});
	}

	// 只放技能或等待交互的目标没有普攻。不能按当前 AI 状态或伤害是否为零判断，雕像和蜉蝣仍会攻击。
	static boolean hasNormalAttack(Mob mob) {
		return !(mob instanceof DragonCore || mob instanceof PrimedBomb || mob instanceof MechStatue || mob instanceof DemonSpawner
				|| mob instanceof RotHeart || mob instanceof Pylon || mob instanceof YogDzewa
				|| mob instanceof TrollGod || mob instanceof DemonWind || mob instanceof DemonEgg
				|| mob instanceof WhitePlasticChair || mob instanceof Necromancer || mob instanceof FungalCore);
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
		for (DamageType type : new DamageType[]{DamageType.TOXIC, DamageType.CORROSIVE,
				DamageType.FIRE, DamageType.LIGHTNING, DamageType.FROST}) {
			Image icon;
			if (type == DamageType.TOXIC || type == DamageType.CORROSIVE) {
				icon = Icons.get(Icons.SKULL);
				icon.scale.set(7f / icon.width());
				icon.hardlight(type == DamageType.TOXIC ? 0x66FF44 : 0xFF8822);
			} else {
				icon = statIcon();
			}
			multiplier(icon, mob.isImmuneTo(type) ? 0 : mob.resistanceTo(type));
		}
		String[] base = BASE.get(mob instanceof KingAltars.Vessel ? mob.getClass().getSuperclass() : mob.getClass());
		int evasion = mob.defenseSkill;
		if (mob instanceof RegionBoss) {
			base = ((RegionBoss) mob).baseStats();
			evasion = ((RegionBoss) mob).baseEvasion();
		} else if (mob instanceof RegionalMob) {
			base = ((RegionalMob) mob).baseStats();
		} else if (mob instanceof StoneSpirit) {
			base = ((StoneSpirit) mob).baseStats();
		} else if (mob.getClass() == Goo.class) {
			Goo goo = (Goo) mob;
			base = new String[]{goo.attackMin() + "-" + goo.attackMax(), "0-2", String.valueOf(goo.attackSkill(null))};
			evasion = goo.baseEvasion();
		} else if (mob instanceof RoyalGuard && ((RoyalGuard) mob).equipment() == null) {
			base = new String[]{"5-10", "1-8", "30"};
		} else if (mob instanceof WardenPrototype) {
			base = ((WardenPrototype) mob).model == 175
					? new String[]{"4-10", "2-6", "16"} : new String[]{"2-7", "1-4", "12"};
		}
		float ascent = mob instanceof TransmogRat
				? ((TransmogRat) mob).originalStatModifier() : AscensionChallenge.statModifier(mob);
		entry(mob.HP + "/" + mob.HT);
		entry(base == null ? "?" : statRange(base[0], mob.spawnPower(), ascent));
		entry(base == null ? "?" : statRange(base[1], 1f, ascent));
		entry(evasionIcon(), number(evasion * ascent));
		entry(base == null ? "?" : accuracy(base[2], ascent));
		// 装备的攻速诅咒会消耗随机数，迅捷刻印会改写寻路缓存，查看窗口不能触发这些结算。
		float delay = mob.mobEquipment.weapon == null ? mob.attackDelay() : 0f;
		entry(mob instanceof MechStatue ? "0" : delay > 0 && delay < Float.POSITIVE_INFINITY ? number(1f / delay) : "?");
		entry(mob.mobEquipment.armor == null ? number(mob.speed()) : "?");
		int tenths = mob.experienceTenths(mob.EXP);
		int points = Dungeon.hero == null ? tenths / 10 : Dungeon.hero.killExpPoints(tenths);
		entry(mob.EXP > 0 && mob.maxLvl > 0 ? points + "/" + mob.maxLvl : "0");
	}

	// 普攻先将区域强化取整，再应用返程倍率。护甲只受返程倍率影响。
	private static String statRange(String base, float power, float ascent) {
		if (base.equals("?") || (power == 1f && ascent == 1f)) return base.replace('-', '~');
		int dash = base.indexOf('-');
		if (dash < 0) return String.valueOf(scaled(base, power, ascent));
		return scaled(base.substring(0, dash), power, ascent)
				+ "~" + scaled(base.substring(dash + 1), power, ascent);
	}

	private static int scaled(String base, float power, float ascent) {
		return Math.round(Math.round(Integer.parseInt(base) * power) * ascent);
	}

	private static String accuracy(String base, float ascent) {
		if (ascent == 1f || base.equals("?")) return base;
		return number(Integer.parseInt(base) * ascent);
	}

	private static String number(float value) {
		return value == (int)value ? String.valueOf((int)value) : String.format(Locale.ROOT, "%.2f", value).replaceFirst("0$", "");
	}

	private void multiplier(Image icon, float factor) {
		entry(icon, factor == 1 ? "1.0" : number(factor));
		values[next - 1].hardlight(factor > 1 ? 0xFF6666 : factor < 1 ? 0x66FF88 : 0xBBBBBB);
	}

	static Image evasionIcon() {
		return new Image(Assets.Effects.MOB_STATS, 3 * 7, 7, 7, 7);
	}

	private Image statIcon() {
		return new Image(Assets.Effects.MOB_STATS, next % 8 * 7, next / 8 * 7, 7, 7);
	}

	private void entry(String value) {
		entry(statIcon(), value);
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
		for (int i = 0; i < next; i++) {
			int columns = i < 8 ? 6 : 4;
			float cell = width / columns;
			Image icon = icons[i];
			RenderedTextBlock value = values[i];
			float zoom = 1f / PixelScene.defaultZoom;
			value.zoom(zoom);
			float available = cell - icon.width() - 3;
			if (value.width() > available) {
				value.zoom(zoom * available / value.width());
			}
			float left = x + i % columns * cell;
			float top = y + i / columns * 10 + (i >= 8 ? 2 : 0);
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
