package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.junit.Assert.*;

public class QuickSlotTest {
	private final String version = Game.version;
	private final QuickSlot original = Dungeon.quickslot;
	private final Hero hero = Dungeon.hero;
	private final QuickSlot bar = new QuickSlot();

	@Before
	public void setup() {
		Game.version = "test";
		Dungeon.hero = null;
		Dungeon.quickslot = bar;
	}

	@After
	public void cleanup() {
		Dungeon.quickslot = original;
		Dungeon.hero = hero;
		Game.version = version;
	}

	private Bundle reload(Bundle saved) throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		assertTrue(Bundle.write(saved, bytes));
		bar.reset();
		return Bundle.read(new ByteArrayInputStream(bytes.toByteArray()));
	}

	@Test
	public void moveOnlyMatchingActionAndClearAllOnRemoval() {
		Item item = new Item();
		Item other = new Item();
		bar.setSlot(0, item, "USE");
		bar.setSlot(3, item, "READ");
		bar.setSlot(6, other, "USE");
		bar.setSlot(8, item, "USE");
		assertNull(bar.getItem(0));
		assertNull(bar.getAction(0));
		assertSame(item, bar.getItem(3));
		assertSame(item, bar.getItem(8));
		bar.clearItem(item);
		assertNull(bar.getItem(3));
		assertNull(bar.getItem(8));
		assertSame(other, bar.getItem(6));
	}

	@Test
	public void oneRestoredItemOwnsAllItsActions() throws IOException {
		Item item = new Item();
		bar.setSlot(1, item);
		bar.setSlot(5, item, "READ");
		bar.setSlot(11, item, "USE");
		Bundle save = new Bundle();
		save.put("item", item);
		Item loaded = (Item)reload(save).get("item");
		assertNotNull(loaded);
		assertSame(loaded, bar.getItem(1));
		assertNull(bar.getAction(1));
		assertSame(loaded, bar.getItem(5));
		assertEquals("READ", bar.getAction(5));
		assertSame(loaded, bar.getItem(11));
		assertEquals("USE", bar.getAction(11));
	}

	@Test
	public void oldSingleSlotSaveStillLoads() {
		Bundle save = new Bundle();
		new Item().storeInBundle(save);
		save.put("quickslotpos", 4);
		Item loaded = new Item();
		loaded.restoreFromBundle(save);
		assertSame(loaded, bar.getItem(4));
		assertNull(bar.getAction(4));
	}

	@Test
	public void emptyStackRetainsActionsThroughSaveAndRefill() throws IOException {
		Item item = new Item();
		bar.setSlot(2, item, "USE");
		bar.setSlot(9, item, "READ");
		bar.convertToPlaceholder(item);
		Bundle save = new Bundle();
		bar.storePlaceholders(save);
		bar.restorePlaceholders(reload(save));
		assertTrue(bar.isPlaceholder(2));
		assertTrue(bar.isPlaceholder(9));
		Item refill = new Item();
		bar.replacePlaceholder(refill);
		assertSame(refill, bar.getItem(2));
		assertSame(refill, bar.getItem(9));
		assertEquals("USE", bar.getAction(2));
		assertEquals("READ", bar.getAction(9));
	}
}
