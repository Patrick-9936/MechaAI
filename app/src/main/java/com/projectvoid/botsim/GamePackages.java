package com.projectvoid.botsim;

/**
 * Supported Brawl Stars client packages: the official Supercell build and the Null's Brawl
 * private server fork. All game-package checks (accessibility filters, dialog watcher,
 * in-game finder, manifest &lt;queries&gt;) go through this helper.
 */
public final class GamePackages {
    /** Official Brawl Stars. */
    public static final String BRAWL_STARS = "com.supercell.brawlstars";
    /** Null's Brawl (daniillnull). */
    public static final String NULLS_BRAWL = "daniillnull.nulls.brawlstars";

    /** All supported game packages. */
    public static final String[] ALL = {BRAWL_STARS, NULLS_BRAWL};

    private GamePackages() {
    }

    /** True when {@code packageName} is one of the supported Brawl Stars packages. */
    public static boolean isBrawlPackage(CharSequence packageName) {
        if (packageName == null) {
            return false;
        }
        String pkg = packageName.toString();
        return BRAWL_STARS.equals(pkg) || NULLS_BRAWL.equals(pkg);
    }

    /** True when {@code packageName} is one of the supported Brawl Stars packages. */
    public static boolean isBrawlPackage(String packageName) {
        return packageName != null && (BRAWL_STARS.equals(packageName) || NULLS_BRAWL.equals(packageName));
    }
}
