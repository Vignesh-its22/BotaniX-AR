package com.botanix.ar;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Defines unique 4x4 fiducial marker matrices (wrapped in a 6x6 black border)
 * for BotaniX AR plant markers. Corner (0,0)=1 while other three corners=0 to ensure
 * unambiguous rotation recovery.
 */
public final class MarkerCodeRegistry {

    private static final Map<String, int[][]> MARKER_GRIDS = new LinkedHashMap<>();

    static {
        MARKER_GRIDS.put("MK-SUN-01", new int[][]{
            {1, 1, 0, 0},
            {1, 1, 1, 0},
            {0, 1, 0, 1},
            {0, 0, 1, 0}
        });
        MARKER_GRIDS.put("MK-ROS-02", new int[][]{
            {1, 0, 1, 0},
            {0, 1, 0, 1},
            {1, 1, 0, 0},
            {0, 1, 1, 0}
        });
        MARKER_GRIDS.put("MK-HIB-03", new int[][]{
            {1, 1, 1, 0},
            {0, 0, 0, 1},
            {0, 0, 0, 1},
            {0, 1, 1, 0}
        });
        MARKER_GRIDS.put("MK-TUL-04", new int[][]{
            {1, 0, 0, 0},
            {1, 0, 1, 1},
            {0, 1, 1, 1},
            {0, 1, 0, 0}
        });
        MARKER_GRIDS.put("MK-MAN-05", new int[][]{
            {1, 1, 0, 0},
            {0, 1, 1, 0},
            {0, 0, 1, 1},
            {0, 1, 1, 0}
        });
        MARKER_GRIDS.put("MK-NEE-06", new int[][]{
            {1, 0, 1, 0},
            {1, 1, 0, 0},
            {0, 0, 0, 1},
            {0, 0, 1, 0}
        });
    }

    private MarkerCodeRegistry() {
    }

    public static Map<String, int[][]> getAllPatterns() {
        return Collections.unmodifiableMap(MARKER_GRIDS);
    }

    public static int[][] getPattern(String markerCode) {
        if (markerCode == null) {
            return null;
        }
        return MARKER_GRIDS.get(markerCode.trim().toUpperCase());
    }

    public static int[][] rotate90CW(int[][] grid) {
        int n = grid.length;
        int[][] rotated = new int[n][n];
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                rotated[c][n - 1 - r] = grid[r][c];
            }
        }
        return rotated;
    }

    public static int hammingDistance(int[][] a, int[][] b) {
        int dist = 0;
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 4; c++) {
                if (a[r][c] != b[r][c]) {
                    dist++;
                }
            }
        }
        return dist;
    }
}
