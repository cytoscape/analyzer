package org.cytoscape.analyzer.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class NetworkStatsTest {

	@Test
	public void testJsonOutputEscapesTitle() {
		assertJsonTitle("attr_name_in_^(Cyto|S\\\\ cape)$", "attr_name_in_^(Cyto|S\\ cape)$");
		assertJsonTitle("my \\\"best\\\" network", "my \"best\" network");
		assertJsonTitle("tab\\u0009here", "tab\there");
	}

	@Test
	public void testTitleIsUnchangedWhenReadBack() {
		// The results panel reads the title from the stored jsonOutput()
		String[] titles = { "galFiltered.sif", "S\\ cape", "my \"best\" network", "tab\there", "dir\\new\\u0041" };

		for (String title : titles)
			assertEquals(title, new NetworkStats(createStats(title).jsonOutput()).getTitle());
	}

	@Test
	public void testReadTitleSavedWithoutEscaping() {
		// Sessions saved by earlier versions contain the raw title
		String json = "{ \n\t\"networkTitle\": \"S\\ cape \\new\",\n\t\"time\": \"0.1\"\n}\n";
		assertEquals("S\\ cape \\new", new NetworkStats(json).getTitle());
	}

	private static void assertJsonTitle(String expected, String title) {
		String json = createStats(title).jsonOutput();
		assertTrue(json, json.contains("\"networkTitle\": \"" + expected + "\",\n"));
	}

	private static NetworkStats createStats(String title) {
		NetworkStats stats = new NetworkStats();
		stats.setTitle(title);
		stats.set("time", 0.1);
		return stats;
	}
}
