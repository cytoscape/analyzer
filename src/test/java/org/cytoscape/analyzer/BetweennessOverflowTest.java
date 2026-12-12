package org.cytoscape.analyzer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

/*
 * #%L
 * Cytoscape NetworkAnalyzer Impl (network-analyzer-impl)
 * $Id:$
 * $HeadURL:$
 * %%
 * Copyright (C) 2006 - 2013
 *   Max Planck Institute for Informatics, Saarbruecken, Germany
 *   The Cytoscape Consortium
 * %%
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as 
 * published by the Free Software Foundation, either version 2.1 of the 
 * License, or (at your option) any later version.
 * 
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Lesser Public License for more details.
 * 
 * You should have received a copy of the GNU General Lesser Public 
 * License along with this program.  If not, see
 * <http://www.gnu.org/licenses/lgpl-2.1.html>.
 * #L%
 */

/**
 * CYTOSCAPE-13106: betweenness was wrong, and could exceed 1, in networks with more than 2^31 shortest
 * paths between two nodes, because the path counts were ints. A 24 x 24 grid has about 8 * 10^12 of them
 * between its opposite corners.
 */
public class BetweennessOverflowTest {

	private static final int K = 24;
	private static final int N = K * K;

	/** Each node's out-neighbors in a K x K grid: right and down, plus left and up if undirected. */
	private static List<List<Integer>> grid(boolean undirected) {
		var out = new ArrayList<List<Integer>>();

		for (int i = 0; i < N; i++)
			out.add(new ArrayList<>());

		for (int r = 0; r < K; r++) {
			for (int c = 0; c < K; c++) {
				int n = r * K + c;

				if (c + 1 < K) {
					out.get(n).add(n + 1);
					if (undirected) out.get(n + 1).add(n);
				}
				if (r + 1 < K) {
					out.get(n).add(n + K);
					if (undirected) out.get(n + K).add(n);
				}
			}
		}

		return out;
	}

	/** Brandes' algorithm, unnormalized, with path counts as doubles. */
	private static double[] reference(List<List<Integer>> out) {
		var nb = new double[N];

		for (int s = 0; s < N; s++) {
			var sigma = new double[N];
			var d = new int[N];
			var delta = new double[N];
			var preds = new ArrayList<List<Integer>>();
			var stack = new ArrayList<Integer>();
			var queue = new ArrayDeque<Integer>();

			for (int i = 0; i < N; i++) {
				d[i] = -1;
				preds.add(new ArrayList<>());
			}
			sigma[s] = 1;
			d[s] = 0;
			queue.add(s);

			while (!queue.isEmpty()) {
				int v = queue.poll();
				stack.add(v);

				for (int w : out.get(v)) {
					if (d[w] < 0) {
						d[w] = d[v] + 1;
						queue.add(w);
					}
					if (d[w] == d[v] + 1) {
						sigma[w] += sigma[v];
						preds.get(w).add(v);
					}
				}
			}

			for (int i = stack.size() - 1; i >= 0; i--) {
				int w = stack.get(i);

				for (int v : preds.get(w))
					delta[v] += sigma[v] / sigma[w] * (1 + delta[w]);
				if (w != s)
					nb[w] += delta[w];
			}
		}

		return nb;
	}

	private static void assertMatches(double[] expected, double[] actual) {
		double norm = DirNetworkAnalyzer.computeNormFactor(N);

		for (int i = 0; i < N; i++) {
			assertEquals("node " + i, expected[i] * norm, actual[i] * norm, 1e-9);
			assertTrue("node " + i + " is at most 1", actual[i] * norm <= 1.0);
		}
	}

	@Test
	public void testDirectedGrid() {
		var out = grid(false);

		// The directed analyzer's arrays: each node's out-neighbors, then its in-neighbors
		var in = new ArrayList<List<Integer>>();
		for (int i = 0; i < N; i++)
			in.add(new ArrayList<>());
		for (int v = 0; v < N; v++)
			for (int w : out.get(v))
				in.get(w).add(v);

		int edgeCount = 0;
		for (var list : out)
			edgeCount += list.size();

		var inout = new int[2 * edgeCount];
		var inoutIDs = new int[2 * edgeCount];
		var inoutOffsets = new int[N + 1];
		var inOffsets = new int[N + 1];
		var edgeIDs = new java.util.HashMap<Long, Integer>();

		for (int v = 0, o = 0; v < N; v++) {
			inoutOffsets[v] = o;

			for (int w : out.get(v)) {
				inoutIDs[o] = edgeIDs.computeIfAbsent(DirNetworkAnalyzer.computeEdgeHash(v, w), h -> edgeIDs.size());
				inout[o++] = w;
			}
			for (int u : in.get(v)) {
				inoutIDs[o] = edgeIDs.computeIfAbsent(DirNetworkAnalyzer.computeEdgeHash(u, v), h -> edgeIDs.size());
				inout[o++] = u;
			}

			inOffsets[v + 1] = inOffsets[v] + in.get(v).size();
			inoutOffsets[v + 1] = o;
		}

		var nb = new double[N];
		var stress = new long[N];
		var eb = new double[edgeCount];

		for (int s = 0; s < N; s++)
			DirNetworkAnalyzer.computeNBandEB(s, N, inout, inoutOffsets, inoutIDs, inOffsets, nb, stress, eb);

		assertMatches(reference(out), nb);
	}

	@Test
	public void testUndirectedGrid() {
		var out = grid(true);

		int entries = 0;
		for (var list : out)
			entries += list.size();

		var edges = new int[entries];
		var ids = new int[entries];
		var offsets = new int[N + 1];
		var edgeIDs = new java.util.HashMap<Long, Integer>();

		for (int v = 0, o = 0; v < N; v++) {
			offsets[v] = o;

			for (int w : out.get(v)) {
				long key = DirNetworkAnalyzer.computeEdgeHash(Math.min(v, w), Math.max(v, w));
				ids[o] = edgeIDs.computeIfAbsent(key, h -> edgeIDs.size());
				edges[o++] = w;
			}

			offsets[v + 1] = o;
		}

		var nb = new double[N];
		var stress = new long[N];
		var eb = new double[entries / 2];

		for (int s = 0; s < N; s++)
			UndirNetworkAnalyzer.computeNBandEB(s, N, edges, offsets, ids, nb, stress, eb);

		assertMatches(reference(out), nb);
	}
}
