package org.cytoscape.analyzer;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * Statistics that were negative, infinite or NaN in large networks or for isolated nodes.
 */
public class NodeStatisticsTest {

	/** The product (count - 1) * (count - 2) does not fit into an int from 46343 nodes on. */
	@Test
	public void testNormFactorOfLargeNetwork() {
		for (int count : new int[] { 3, 46342, 46343, 65538, 100000 }) {
			double expected = 1.0 / ((count - 1L) * (count - 2L));

			assertEquals(count + " nodes, undirected", expected, UndirNetworkAnalyzer.computeNormFactor(count), expected * 1e-9);
			assertEquals(count + " nodes, directed", expected, DirNetworkAnalyzer.computeNormFactor(count), expected * 1e-9);
		}
	}

	@Test
	public void testRadiality() {
		assertEquals("end of a path of 4 nodes", 2.0 / 3.0, UndirNetworkAnalyzer.computeRadiality(3, 2.0), 1e-12);
		assertEquals("isolated node", 0.0, UndirNetworkAnalyzer.computeRadiality(0, 0.0), 0.0);
	}

	@Test
	public void testNeighborhoodConnectivityInDirectedNetwork() {
		// Nodes 0 and 1 are neighbors, node 2 is isolated
		int[] edgeOffsets = { 0, 1, 2, 2 };

		assertEquals(1.0, DirNetworkAnalyzer.averageNeighbors(new int[] { 1 }, edgeOffsets), 0.0);
		assertEquals("isolated node", 0.0, DirNetworkAnalyzer.averageNeighbors(new int[0], edgeOffsets), 0.0);
	}
}
