# Welcome page image assets

All welcome images are **Ethiopia-specific** Unsplash photos loaded at runtime from `WelcomeImageUrls.java`.

| Constant | Unsplash ID | Location / subject |
|----------|-------------|-------------------|
| `HERO_BANNER` | WMB-Fb5LHeg | Addis Ababa night skyline |
| `ABOUT_COMMUNITY` | YjSopY8n5t8 | Habesha traditional dress, Addis Ababa |
| `GALLERY_COFFEE` | us5Ti3ladQY | Coffee ceremony, Arba Minch |
| `GALLERY_CULTURE` | 6lFb1ojwvDA | St. Gabriel Day, Lalibela |
| `GALLERY_COMMUNITY` | v-NdnkoKEQs | Ethiopian coffee ceremony |
| `GALLERY_SKYLINE` | vPPbmla91gQ | Aerial Addis Ababa |

Requires internet on first load. To bundle locally: download from the Unsplash pages, save under this folder, and point `WelcomeImageUrls` to `getResource("/assets/images/...")`.
