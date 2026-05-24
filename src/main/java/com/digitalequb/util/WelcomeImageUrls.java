package com.digitalequb.util;

/**
 * Ethiopia-specific royalty-free Unsplash images for the welcome page.
 * Each URL resolves via Unsplash download API (location verified on Unsplash).
 * See src/main/resources/assets/images/README.md
 */
public final class WelcomeImageUrls {

    /** Addis Ababa night skyline — Abenezer Shewaga, Addis Ababa, Ethiopia */
    public static final String HERO_BANNER = unsplash("WMB-Fb5LHeg", 1400);

    /** Habesha traditional dress — community in Addis Ababa, Ethiopia */
    public static final String ABOUT_COMMUNITY = unsplash("YjSopY8n5t8", 900);

    /** Traditional Ethiopian coffee ceremony — Arba Minch, Ethiopia */
    public static final String GALLERY_COFFEE = unsplash("us5Ti3ladQY", 600);

    /** St. Gabriel celebration — Lalibela, Ethiopia */
    public static final String GALLERY_CULTURE = unsplash("6lFb1ojwvDA", 600);

    /** Ethiopian coffee pour — labeled Ethiopian Coffee on Unsplash */
    public static final String GALLERY_COMMUNITY = unsplash("v-NdnkoKEQs", 600);

    /** Aerial view — Addis Ababa, Ethiopia */
    public static final String GALLERY_SKYLINE = unsplash("vPPbmla91gQ", 600);

    private WelcomeImageUrls() {
    }

    private static String unsplash(String photoId, int width) {
        return "https://unsplash.com/photos/" + photoId + "/download?force=true&w=" + width;
    }
}
