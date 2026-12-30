package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ColdIronCoat;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.CountessDress;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MailArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PlateArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ScaleArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.SoulMix;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Scenario;

public class EngineerOutfits implements Scenario {
	public String describe() { return "工程师四套专用护甲与同阶普通护甲的场上、头像和存档显示"; }

	private int row(Image image) {
		return Math.round(image.frame().top * image.texture.height / 15f);
	}

	private void check(H h, int expected, int tier) {
		h.world("场上及预览", () -> {
			Hero hero = Dungeon.hero;
			String tag = hero.belongings.armor.getClass().getSimpleName();
			h.check(hero.tier() == tier, tag + " 保留实际阶数");
			h.check(hero.tier_for_image() == expected && row(hero.sprite) == expected, tag + " 角色行 " + row(hero.sprite));
			h.check(row(HeroSprite.avatar(hero)) == expected, tag + " 头像行");
			Bundle data = new Bundle();
			hero.storeInBundle(data);
			GamesInProgress.Info info = new GamesInProgress.Info();
			Hero.preview(info, data);
			h.check(info.armorTier == expected && row(HeroSprite.body(info.heroClass, info.armorTier)) == expected,
					tag + " 存档预览行 " + info.armorTier);
		});
	}

	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		h.world("力量足够", () -> Dungeon.hero.STR = 25);
		Armor[] plain = {new LeatherArmor(), new MailArmor(), new ScaleArmor(), new PlateArmor()};
		Armor[] unique = {new CountessDress(), new ColdIronCoat(), new PrismArmor(), new SoulMix()};
		for (int n = 0; n < unique.length; n++) {
			h.useAndWait(h.give(plain[n]), Armor.AC_EQUIP);
			check(h, 2+n, 2+n);
			h.useAndWait(h.give(unique[n]), Armor.AC_EQUIP);
			check(h, 18+n, 2+n);
			h.screenshot(unique[n].getClass().getSimpleName());
			if (n == 0 || n == 3) {
				h.saveAndReload();
				check(h, 18+n, 2+n);
			}
		}
	}
}
