package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.InfusedArmband;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BoneSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HeavyCannon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.JutteChampionWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Yamato;
import com.watabou.noosa.Game;

import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class StrengthRequirementTest {

	@BeforeClass
	public static void initializeVersion() {
		Game.version = "test";
	}

	@Test
	public void reductionStartsAtTriangularLevels() {
		for (int base : new int[]{10, 11, 16, 17, 18}) {
			assertEquals(base, EquipableItem.strengthForLevel(base, -1));
			for (int n = 1; n <= 10; n++) {
				int threshold = n * (n + 1) / 2;
				assertEquals(base - n + 1, EquipableItem.strengthForLevel(base, threshold - 1));
				assertEquals(base - n, EquipableItem.strengthForLevel(base, threshold));
			}
		}
	}

	@Test
	public void weaponsAndSecondaryArmorKeepTheirOwnBase() {
		BoneSpear spear = new BoneSpear();
		HeavyCannon cannon = new HeavyCannon();
		Yamato yamato = new Yamato();
		InfusedArmband band = new InfusedArmband();
		JutteChampionWeapon jutte = new JutteChampionWeapon(5);
		int[] reductions = {0, 1, 1, 2, 2, 2, 3};
		for (int level = 0; level < reductions.length; level++) {
			int delta = reductions[level];
			assertEquals(17 - delta, spear.STRReq(level));
			assertEquals(17 - delta, cannon.STRReq(level));
			assertEquals(18 - delta, yamato.STRReq(level));
			assertEquals(11 - delta, band.STRReq(level));
			assertEquals(10, jutte.STRReq(level));
		}
	}
}
