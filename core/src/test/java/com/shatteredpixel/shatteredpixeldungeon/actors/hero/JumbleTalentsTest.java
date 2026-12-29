package com.shatteredpixel.shatteredpixeldungeon.actors.hero;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import org.junit.AfterClass;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.ClassSpecificItems;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.watabou.noosa.Game;
import com.watabou.utils.Random;
import org.junit.BeforeClass;
import org.junit.Test;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.JumbleChangeBuff;
import com.watabou.utils.Bundle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.HashSet;

import static org.junit.Assert.*;

public class JumbleTalentsTest {
    @BeforeClass
    public static void initializeVersion() {
        Game.version = "test";
        GdxNativesLoader.load();
        TextureCache.put(Assets.Effects.TEXT_ICONS,
                new SmartTexture(new Pixmap(256, 256, Pixmap.Format.RGBA8888)) {
                    @Override public void delete() { bitmap.dispose(); bitmap = null; }
                });
    }

    @AfterClass
    public static void releaseTexture() { TextureCache.remove(Assets.Effects.TEXT_ICONS); }

    @Test
    public void initialAndRepeatedTalentsKeepCountsAndMissingBudget() throws IllegalAccessException {
        Random.pushGenerator(451287L);
        Hero previous = Dungeon.hero;
        try {
            Hero hero = new Hero();
            Dungeon.hero = hero;
            hero.heroClass = HeroClasses.JUMBLE;
            for (java.lang.reflect.Field field : Talent.class.getFields()) {
                if (field.getType() != Talent.class) continue;
                Talent talent = (Talent) field.get(null);
                if (talent.requirement() != null && Item.class.isAssignableFrom(talent.requirement())) {
                    hero.talentRequirementItems.add(talent.requirement().getName());
                }
            }
            JumbleTalents.initClass(hero);
            hero.subClass = HeroSubClasses.JUMBLE;
            JumbleTalents.initSubclass(hero);
            hero.powerOfImp = true;
            JumbleTalents.initImp(hero);
            HeroSubClass first = hero.jumbleFirst, second = hero.jumbleSecond;
            for (int iteration = 0; iteration < 64; iteration++) {
                assertEquals(5, hero.talents.get(0).size());
                assertEquals(6, hero.talents.get(1).size());
                assertEquals(6, hero.talents.get(2).size());
                assertEquals(5, hero.talents.get(3).size());
                for (LinkedHashMap<Talent, Integer> tier : hero.talents) {
                    int missing = 0;
                    for (Talent talent : tier.keySet()) {
                        boolean exclusiveRequirement = false;
                        for (HeroClass owner : HeroClasses.ALL) {
                            for (Class<? extends Item> type : ClassSpecificItems.itemsFor(owner)) {
                                if (type == talent.requirement()) exclusiveRequirement = true;
                            }
                        }
                        if (talent == Talent.IRON_WILL || talent == Talent.RUNIC_TRANSFERENCE
                                || talent == Talent.LIGHT_CLOAK || exclusiveRequirement) missing++;
                    }
                    assertTrue("Missing item budget exceeded", missing <= 1);
                }
                assertSame(first, hero.jumbleFirst);
                assertSame(second, hero.jumbleSecond);
                JumbleTalents.metamorph(hero);
            }
        } finally {
            Dungeon.hero = previous;
            Random.popGenerator();
        }
    }

    @Test
    public void restrictedSubclassPairRejectsLosingOnlyUsableBow() {
        Hero hero = new Hero();
        hero.heroClass = HeroClasses.JUMBLE;
        hero.jumbleFirst = HeroSubClasses.SNIPER;
        hero.jumbleSecond = HeroSubClasses.CRAFTSMAN;
        hero.talentRequirementItems.add(SpiritBow.class.getName());
        SpiritBow bow = new SpiritBow();
        hero.belongings.backpack.items.add(bow);
        assertTrue(JumbleTalents.canRollWithReplacement(hero, bow, BrokenSeal.class));
        assertTrue(JumbleTalents.canRollWithReplacement(hero, bow, SpiritBow.class));
        assertTrue(JumbleTalents.canRollWithReplacement(hero, new CloakOfShadows(), MagesStaff.class));
    }

	@Test
	public void lockedSlotsSurviveRepeatedRollsAndReload() {
		Hero previous = Dungeon.hero;
		try {
			for (int seed = 0; seed < 24; seed++) {
				Random.pushGenerator(57001L + seed);
				try {
					Hero hero = Dungeon.hero = new Hero();
					hero.heroClass = HeroClasses.JUMBLE;
					hero.subClass = HeroSubClasses.JUMBLE;
					hero.powerOfImp = true;
					JumbleTalents.initImp(hero);
					int[] sizes = {5, 6, 6, 5};
					int[] slots = {3, 4, seed % 5, seed % 4};
					for (int tier = 0; tier < 4; tier++) {
						LinkedHashMap<Talent, Integer> map = hero.talents.get(tier);
						Talent locked = map.keySet().toArray(new Talent[0])[slots[tier]];
						JumbleTalents.lockTalent(hero, tier, locked);
						map.put(locked, 1);
						map.put(Talent.reefForTier(tier), 1);
					}
					for (int iteration = 0; iteration < 48; iteration++) {
						JumbleTalents.metamorph(hero);
						for (int tier = 0; tier < 4; tier++) {
							LinkedHashMap<Talent, Integer> map = hero.talents.get(tier);
							String where = "seed " + seed + ", iteration " + iteration + ", tier " + tier;
							assertEquals(where, sizes[tier], map.size());
							Talent locked = hero.jumbleLockedTalents[tier];
							assertSame(where, locked, map.keySet().toArray(new Talent[0])[slots[tier]]);
							assertEquals(where, Integer.valueOf(1), map.get(locked));
							assertEquals(where, Integer.valueOf(1), map.get(Talent.reefForTier(tier)));
						}
					}
					Bundle saved = new Bundle();
					Talent.storeTalentsInBundle(saved, hero);
					Hero restored = new Hero();
					restored.heroClass = HeroClasses.JUMBLE;
					restored.subClass = HeroSubClasses.JUMBLE;
					restored.powerOfImp = true;
					Talent.restoreTalentsFromBundle(saved, restored);
					assertEquals(hero.talents, restored.talents);
					assertArrayEquals(hero.jumbleLockedTalents, restored.jumbleLockedTalents);
					assertSame(hero.jumbleFirst, restored.jumbleFirst);
					assertSame(hero.jumbleSecond, restored.jumbleSecond);
				} finally {
					Random.popGenerator();
				}
			}
		} finally {
			Dungeon.hero = previous;
		}
	}

	@Test
	public void missingImpTalentsBlockNewPairsButPreserveLegacySlots() {
		Hero previous = Dungeon.hero;
		Random.pushGenerator(70454);
		try {
			for (int count = 0; count <= 1; count++) {
				Hero hero = Dungeon.hero = new Hero();
				hero.heroClass = HeroClasses.JUMBLE;
				hero.subClass = HeroSubClasses.JUMBLE;
				hero.powerOfImp = true;
				Talent[] left = count == 0 ? new Talent[0] : new Talent[]{Talent.INK_SPLASH};
				HeroSubClass first = new HeroSubClass("LEGACY_FIRST", null) {
					@Override public Talent[] subclassT3() { return HeroSubClasses.PAINTER.subclassT3(); }
					@Override public Talent[] subclassT4() { return left; }
				};
				HeroSubClass second = new HeroSubClass("LEGACY_SECOND", null) {
					@Override public Talent[] subclassT3() { return HeroSubClasses.DEAD_KNIGHT.subclassT3(); }
					@Override public Talent[] subclassT4() { return new Talent[0]; }
				};
				hero.jumbleFirst = first;
				hero.jumbleSecond = second;
				JumbleTalents.initClass(hero);
				assertFalse(JumbleTalents.eligibleNewPair(hero, first, second));
				JumbleTalents.initImp(hero);
				assertEquals(5, hero.talents.get(3).size());
				assertEquals(count == 1, hero.talents.get(3).containsKey(Talent.INK_SPLASH));
				Talent locked = hero.talents.get(3).keySet().toArray(new Talent[0])[3];
				JumbleTalents.lockTalent(hero, 3, locked);
				JumbleTalents.metamorph(hero);
				assertSame(first, hero.jumbleFirst);
				assertSame(second, hero.jumbleSecond);
				assertEquals(5, hero.talents.get(3).size());
				assertSame(locked, hero.talents.get(3).keySet().toArray(new Talent[0])[3]);
			}
		} finally {
			Random.popGenerator();
			Dungeon.hero = previous;
		}
	}

	@Test
	public void allEligibleSubclassPairsKeepBothPoolsAndLocks() {
		ArrayList<HeroSubClass> pool = new ArrayList<>();
		for (HeroClass cls : HeroClasses.ALL) {
			if (cls == HeroClasses.JUMBLE) continue;
			for (HeroSubClass sub : cls.subClasses()) {
				if (sub != HeroSubClasses.NONE && sub != HeroSubClasses.JUTTE_CHAMPION
						&& sub != HeroSubClasses.JOKER && !pool.contains(sub)) pool.add(sub);
			}
		}
		Hero previous = Dungeon.hero;
		int checked = 0;
		Random.pushGenerator(70453);
		try {
			for (int i = 0; i < pool.size(); i++) {
				for (int j = i + 1; j < pool.size(); j++) {
					Hero hero = Dungeon.hero = new Hero();
					hero.heroClass = HeroClasses.JUMBLE;
					hero.subClass = HeroSubClasses.JUMBLE;
					hero.powerOfImp = true;
					hero.jumbleFirst = pool.get(i);
					hero.jumbleSecond = pool.get(j);
					String pair = hero.jumbleFirst.name() + " / " + hero.jumbleSecond.name();
					HashSet<Talent> tier4 = new HashSet<>();
					for (HeroSubClass sub : new HeroSubClass[]{hero.jumbleFirst, hero.jumbleSecond}) {
						for (Talent talent : sub.subclassT4()) {
							if (talent != Talent.ERROR && !talent.name().startsWith("PLACEHOLDER_")
									&& !Talent.isReef(talent) && talent != Talent.D3_SKIPPED) tier4.add(talent);
						}
					}
					JumbleTalents.initClass(hero);
					boolean eligible = JumbleTalents.eligibleNewPair(hero, hero.jumbleFirst, hero.jumbleSecond);
					assertEquals(pair, tier4.size() >= 2, eligible);
					assertTrue(pair, eligible);
					checked++;

					// 旧档已经选定的身份即使不在新局候选中，也必须能保留、锁定和重抽。
					assertTrue(pair, JumbleTalents.canRollWithReplacement(hero, null, null));
					JumbleTalents.initImp(hero);
					for (int step = 0; step < 12; step++) {
						int index3 = 2 + step % 3;
						int index4 = 2 + step % 2;
						assertEquals(pair, 6, hero.talents.get(2).size());
						assertEquals(pair, 5, hero.talents.get(3).size());
						assertTrue(pair, java.util.Collections.disjoint(hero.talents.get(2).keySet(),
								hero.talents.get(3).keySet()));
						Talent t3 = hero.talents.get(2).keySet().toArray(new Talent[0])[index3];
						Talent t4 = hero.talents.get(3).keySet().toArray(new Talent[0])[index4];
						JumbleTalents.lockTalent(hero, 2, t3);
						JumbleTalents.lockTalent(hero, 3, t4);
						JumbleTalents.metamorph(hero);
						assertSame(pair, t3, hero.talents.get(2).keySet().toArray(new Talent[0])[index3]);
						assertSame(pair, t4, hero.talents.get(3).keySet().toArray(new Talent[0])[index4]);
						assertSame(pair, pool.get(i), hero.jumbleFirst);
						assertSame(pair, pool.get(j), hero.jumbleSecond);
					}
				}
			}
			assertTrue(pool.size() >= 2);
			assertEquals(pool.size() * (pool.size() - 1) / 2, checked);
		} finally {
			Dungeon.hero = previous;
			Random.popGenerator();
		}
	}

	@Test
	public void equipmentCacheRoundTripsIndependentItemState() {
		Item stored = new MagesStaff();
		stored.upgrade(4);
		Bundle bundle = new Bundle();
		bundle.put("stored_equipment", java.util.Collections.singletonList(stored));
		JumbleChangeBuff restored = new JumbleChangeBuff();
		restored.restoreFromBundle(bundle);
		Bundle roundTrip = new Bundle();
		restored.storeInBundle(roundTrip);
		java.util.Collection<com.watabou.utils.Bundlable> items = roundTrip.getCollection("stored_equipment");
		assertEquals(1, items.size());
		Item restoredStaff = (Item) items.iterator().next();
		assertTrue(restoredStaff instanceof MagesStaff);
		assertEquals(4, restoredStaff.trueLevel());
	}
	
}
