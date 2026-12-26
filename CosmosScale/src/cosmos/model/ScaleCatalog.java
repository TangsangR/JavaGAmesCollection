package cosmos.model;

import java.awt.Color;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Verified scientific catalog written in warm, everyday storytelling language.
 * Ordered strictly from smallest (Hydrogen Atom) to largest (Sun).
 */
public final class ScaleCatalog {
    private ScaleCatalog() {}

    public static final List<ScaleItem> DIVE_LAYERS = Arrays.asList(
            new ScaleItem("atom", -10.0, "Hydrogen Atom", "Smallest Building Block", 1.06e-10, "0.106 nm",
                    new Color(182, 138, 255), "Atom",
                    "The tiniest common piece of everything around you — almost all empty space, with one tiny electron zipping around the center so fast it looks like a glowing cloud.",
                    new String[][]{{"Width", "0.106 nm"}, {"Center", "1 Proton"}, {"Cloud", "1 Electron"}, {"Fun Fact", "Mostly empty!"}}),

            new ScaleItem("water", -9.56, "Water Molecule", "Life's Tiny Drop", 2.75e-10, "0.275 nm",
                    new Color(92, 225, 255), "Water",
                    "Just three atoms holding hands — one oxygen and two hydrogens shaped like ears. Billions of these wiggle past each other to make every drop you drink.",
                    new String[][]{{"Width", "0.275 nm"}, {"Recipe", "H2O"}, {"Shape", "Bent V"}, {"Angle", "104.5 deg"}}),

            new ScaleItem("dna", -8.60, "DNA", "Your Body's Recipe Book", 2.5e-9, "2.5 nm wide",
                    new Color(82, 240, 184), "DNA",
                    "This twisted ladder holds the instructions for building you. Every single cell packs about 2 meters of DNA curled up inside a space way thinner than a hair.",
                    new String[][]{{"Width", "2.5 nm"}, {"Length/Cell", "~2 meters"}, {"Shape", "Twisted Ladder"}, {"Job", "Body Blueprint"}}),

            new ScaleItem("vein", -5.12, "Blood Cells", "Inside Your Vein", 7.5e-6, "7.5 um",
                    new Color(255, 94, 108), "Blood",
                    "Welcome inside your bloodstream! These squishy red discs are tiny delivery trucks carrying fresh oxygen all day — your body makes around 2 million brand new ones every second.",
                    new String[][]{{"Width", "~7.5 um"}, {"Lifespan", "~120 days"}, {"Made/Sec", "~2 million"}, {"Job", "Carry Oxygen"}}),

            new ScaleItem("skin", -4.12, "Skin & Hair", "Gateway Inside", 7.5e-5, "75 um hair",
                    new Color(224, 180, 138), "Hair",
                    "One strand of your hair is about 10 times wider than a red blood cell. Zoom down past the root and you'll slip right into the warm red river of your veins.",
                    new String[][]{{"Hair Width", "50-100 um"}, {"Made Of", "Keratin"}, {"Below It", "Tiny Veins"}, {"Look", "Barely visible"}}),

            new ScaleItem("ants", -2.40, "Ants", "Backyard Jungle", 4e-3, "4 mm",
                    new Color(240, 148, 96), "Ants",
                    "To an ant, a patch of lawn is a towering forest! They haul crumbs many times heavier than themselves while tiny flies buzz overhead like helicopters.",
                    new String[][]{{"Length", "~4 mm"}, {"Housefly", "~7 mm"}, {"Legs", "6 jointed"}, {"Superpower", "Heavy lifting"}}),

            new ScaleItem("spider", -1.92, "Spider", "Silk Architect", 0.012, "1.2 cm",
                    new Color(204, 182, 255), "Spider",
                    "With eight nimble legs and silk stronger than steel for its thickness, a garden spider builds sparkling dew-covered traps between twigs overnight.",
                    new String[][]{{"Body", "~1.2 cm"}, {"Legs", "8 jointed"}, {"Eyes", "Usually 8"}, {"Craft", "Silk web"}}),

            new ScaleItem("mouse", -1.10, "Mouse", "Tiny Explorer", 0.08, "8 cm",
                    new Color(192, 204, 222), "Mouse",
                    "Small enough to curl up in your palm, yet its heart races over 500 beats every minute — nearly 8 times faster than yours while sitting still!",
                    new String[][]{{"Body", "~8 cm"}, {"Tail", "~8 cm"}, {"Weight", "~20 g"}, {"Heartbeat", ">500 bpm"}}),

            new ScaleItem("fish", -0.62, "Fish", "Reef Swimmer", 0.24, "24 cm",
                    new Color(72, 228, 212), "Fish",
                    "Breathing underwater through feathery gills, tropical fish glide in shimmering schools so they look like one giant silver swimmer to hungry predators.",
                    new String[][]{{"Length", "~24 cm"}, {"Breathes", "Gills"}, {"Home", "Coral reef"}, {"Style", "Group swimmer"}}),

            new ScaleItem("bird", -0.45, "Birds", "Sky Gliders", 0.35, "35 cm span",
                    new Color(162, 216, 255), "Bird",
                    "Hollow bones keep birds super light so every wingbeat lifts them effortlessly across the sky — catching invisible warm air currents to glide for miles.",
                    new String[][]{{"Wingspan", "~35 cm"}, {"Bones", "Hollow & light"}, {"Skill", "Ride wind"}, {"Habitat", "Open sky"}}),

            new ScaleItem("dog", -0.22, "Dog", "Best Friend", 0.60, "0.60 m",
                    new Color(245, 190, 92), "Dog",
                    "A dog's nose is basically a superpower — with up to 300 million scent detectors, they can smell the world tens of thousands of times better than we can.",
                    new String[][]{{"Height", "~0.60 m"}, {"Length", "~1.0 m"}, {"Scent Power", "300M sensors"}, {"Mood", "Always happy"}}),

            new ScaleItem("snake", 0.04, "Snake", "Silent Slitherer", 1.1, "1.1 m",
                    new Color(128, 222, 134), "Snake",
                    "No legs needed! Snakes wave their flexible spine side to side to glide silently over grass, tasting the air with a quick flick of their forked tongue.",
                    new String[][]{{"Length", "~1.1 m"}, {"Legs", "0"}, {"Smell Tool", "Forked tongue"}, {"Motion", "Side waves"}}),

            new ScaleItem("yard", 0.23, "You", "Starting Point", 1.7, "1.7 m",
                    new Color(92, 225, 255), "You",
                    "That's you standing outside — right in the middle of everything! Scroll IN to shrink into spiders, grass, and blood cells, or scroll OUT toward the Sun.",
                    new String[][]{{"Height", "1.7 m"}, {"Reference", "1.0x You"}, {"Zoom In", "Tiny worlds"}, {"Zoom Out", "Outer space"}}),

            new ScaleItem("house", 0.90, "House", "Cozy Home", 8.0, "8 m",
                    new Color(238, 162, 112), "House",
                    "A typical two-story home towers nearly 5 times taller than you. Inside those warm glowing windows is the shelter where everyday life unfolds.",
                    new String[][]{{"Height", "~8 m"}, {"Floors", "2 stories"}, {"vs You", "4.7x taller"}, {"Vibe", "Warm & cozy"}}),

            new ScaleItem("jwst_craft", 1.33, "JWST", "Space Telescope", 21.2, "21.2 m shield",
                    new Color(255, 207, 110), "JWST",
                    "Think of a giant golden honeycomb mirror behind a sunshade the size of a tennis court. It floats 1.5 million km past Earth, peeking back at the earliest stars.",
                    new String[][]{{"Sunshield", "21.2 x 14.2 m"}, {"Gold Mirror", "6.5 m wide"}, {"Distance", "1.5M km away"}, {"Launched", "Dec 2021"}}),

            new ScaleItem("whale", 1.45, "Blue Whale", "Ocean Giant", 28.0, "28 m long",
                    new Color(78, 178, 255), "Whale",
                    "The biggest animal known to have ever lived on Earth — even bigger than the largest dinosaurs! Its heart alone is roughly the size of a small car.",
                    new String[][]{{"Length", "~28 m"}, {"Heart Size", "Small car"}, {"Diet", "Tiny krill"}, {"Voice", "Reaches miles"}}),

            new ScaleItem("tree", 1.78, "Giant Tree", "Ancient Redwood", 60.0, "60 m tall",
                    new Color(98, 204, 112), "Tree",
                    "Tall enough to stack about 35 people head-to-toe! Giant trees pull water hundreds of feet upward from soil to leaves every single sunny day.",
                    new String[][]{{"Height", "~60 m"}, {"vs You", "35x taller"}, {"Lifespan", "Centuries+"}, {"Role", "Makes oxygen"}}),

            new ScaleItem("plane", 1.85, "Airplane", "Sky Cruiser", 71.0, "71 m",
                    new Color(215, 232, 255), "Plane",
                    "Long-haul jets are longer than a football penalty box and cruise around 10 km above the ground — higher than the very tip of Mount Everest!",
                    new String[][]{{"Length", "~71 m"}, {"Cruise Alt", "~10 km high"}, {"Speed", "~900 km/h"}, {"vs You", "42x longer"}}),

            new ScaleItem("everest", 3.95, "Mountain", "Mount Everest", 8849.0, "8,849 m",
                    new Color(230, 242, 255), "Mountain",
                    "Sagarmatha — Earth's tallest mountain, right in the Nepal Himalayas. You'd have to stack more than 10 Burj Khalifas on top of each other to reach its peak!",
                    new String[][]{{"Height", "8,849 m"}, {"Burj Khalifa", "828 m"}, {"Range", "Himalayas"}, {"Location", "Nepal / Tibet"}}),

            new ScaleItem("atmosphere", 5.00, "Atmosphere", "Earth's Shield", 100000.0, "100 km sky",
                    new Color(110, 232, 212), "Sky",
                    "A thin, glowing blanket of air wrapping our whole planet. It burns up falling meteors, paints dancing auroras near the poles, and keeps us safe to breathe.",
                    new String[][]{{"Space Edge", "~100 km up"}, {"Layers", "5 sky bands"}, {"Protects From", "Meteors & UV"}, {"Show", "Auroras!"}}),

            new ScaleItem("satellites", 5.65, "ISS & Hubble", "Orbiting Outposts", 400000.0, "400-550 km up",
                    new Color(92, 225, 255), "ISS",
                    "High above Earth's blue glow, astronauts live inside the ISS zooming at 28,000 km/h — fast enough to watch 16 sunrises every day — while Hubble snaps deep-space photos.",
                    new String[][]{{"ISS Height", "~400 km"}, {"Hubble", "~550 km"}, {"Speed", "~28,000 km/h"}, {"Space Line", "100 km up"}}),

            new ScaleItem("earth", 7.11, "Earth", "Home Planet", 12756000.0, "12,756 km",
                    new Color(71, 184, 255), "Earth",
                    "Our swirling blue marble — the only place we know with oceans, whales, spiders, dogs, and curious humans. It quietly races around the Sun at almost 30 km every second.",
                    new String[][]{{"Width", "12,756 km"}, {"One Year", "365.2 days"}, {"One Day", "23.9 hrs"}, {"Moons", "1"}}),

            new ScaleItem("earth_moon", 8.58, "Moon Orbit", "Earth's Neighbor", 384400000.0, "384,400 km",
                    new Color(207, 217, 232), "Moon",
                    "The Moon looks close in the night sky, yet the gap between us is so huge that every single planet in our Solar System could line up side-by-side inside it!",
                    new String[][]{{"Gap", "384,400 km"}, {"Moon Width", "3,475 km"}, {"Orbit", "27.3 days"}, {"Light Travel", "1.3 sec"}}),

            new ScaleItem("sun", 9.14, "Sun", "Our Star", 1392000000.0, "1,392,000 km",
                    new Color(255, 190, 77), "Sun",
                    "So gigantic you could fit about 109 Earths side-by-side across its glowing face! Its warm light takes over 8 minutes to travel all the way to your backyard.",
                    new String[][]{{"Width", "1,392,000 km"}, {"vs Earth", "109x wider"}, {"vs Jupiter", "10x wider"}, {"Light Lag", "~8.3 min"}})
    );

    public static final ScaleItem SOLAR_SYSTEM_INFO = new ScaleItem(
            "solar_full", 12.6, "Solar System", "Live Cosmic Map", 4.515e12, "8 Planets • 173 AU",
            new Color(255, 207, 110), "Solar",
            "Welcome to our cosmic neighborhood! Click any spinning planet, the rocky asteroid ring between Mars and Jupiter, streaking comets, or tiny Voyager 1 drifting past Pluto.",
            new String[][]{{"Planets", "8 Major"}, {"Rock Ring", "2.0-3.4 AU"}, {"Biggest", "Jupiter"}, {"Farthest Probe", "Voyager 1"}});

    public static final Map<String, ScaleItem> ORRERY_INFO = new HashMap<>();
    static {
        ORRERY_INFO.put("mercury", new ScaleItem("mercury", 10.7, "Mercury", "Fast Inner World", 4879000, "4,879 km",
                new Color(184, 177, 167), null,
                "The smallest, speediest planet — it zooms all the way around the Sun in just 88 Earth days, scorching hot by day and freezing cold at night.",
                new String[][]{{"Width", "4,879 km"}, {"Distance", "0.387 AU"}, {"One Year", "88 days"}, {"Moons", "0"}}));
        ORRERY_INFO.put("venus", new ScaleItem("venus", 11.0, "Venus", "Cloudy Furnace", 12104000, "12,104 km",
                new Color(242, 205, 131), null,
                "Almost Earth's twin in size, but wrapped in super-thick clouds that trap heat like a giant blanket — making it hot enough to melt lead.",
                new String[][]{{"Width", "12,104 km"}, {"Distance", "0.723 AU"}, {"Temp", "464 C"}, {"One Year", "224.7 d"}}));
        ORRERY_INFO.put("earth", DIVE_LAYERS.get(21));
        ORRERY_INFO.put("mars", new ScaleItem("mars", 11.3, "Mars", "The Red Planet", 6792000, "6,792 km",
                new Color(224, 103, 72), null,
                "About half Earth's width and dusted with rusty red soil. It's a cold desert world with two tiny bumpy moons and the tallest volcano we know.",
                new String[][]{{"Width", "6,792 km"}, {"Distance", "1.524 AU"}, {"One Year", "687 days"}, {"Moons", "2"}}));
        ORRERY_INFO.put("belt", new ScaleItem("belt", 11.6, "Asteroid Belt", "Rocky Ring", 4.13e11, "2.0-3.4 AU",
                new Color(216, 166, 121), null,
                "A vast ring of 1-2 million rocky chunks orbiting between Mars and Jupiter. Movies make it look crowded, but in real life the rocks are wildly far apart!",
                new String[][]{{"Zone", "2.0-3.4 AU"}, {"All Mass", "~3% of Moon"}, {"Biggest", "Ceres"}, {"Rocks >1 km", "1-2 million"}}));
        ORRERY_INFO.put("ceres", new ScaleItem("ceres", 11.6, "Ceres", "Dwarf Planet", 940000, "940 km",
                new Color(207, 200, 190), null,
                "The biggest world hiding inside the Asteroid Belt — round like a tiny moon and visited up close by NASA's Dawn spacecraft in 2015.",
                new String[][]{{"Width", "~940 km"}, {"Distance", "2.8 AU"}, {"Found In", "1801"}, {"Visitor", "NASA Dawn"}}));
        ORRERY_INFO.put("jupiter", new ScaleItem("jupiter", 11.9, "Jupiter", "Giant Planet", 142984000, "142,984 km",
                new Color(215, 161, 116), null,
                "The king of the planets — so massive it could swallow over a thousand Earths! Even at its huge size, it spins once in under 10 hours.",
                new String[][]{{"Width", "142,984 km"}, {"Distance", "5.203 AU"}, {"One Day", "9.9 hrs"}, {"Moons", "95"}}));
        ORRERY_INFO.put("saturn", new ScaleItem("saturn", 12.1, "Saturn", "Ringed Wonder", 120536000, "120,536 km",
                new Color(230, 207, 152), null,
                "Famous for dazzling rings made of billions of sparkling ice chunks — and it's so fluffy and light that if you had a giant bathtub, Saturn would float!",
                new String[][]{{"Width", "120,536 km"}, {"Distance", "9.537 AU"}, {"One Year", "29.4 yrs"}, {"Moons", "274"}}));
        ORRERY_INFO.put("uranus", new ScaleItem("uranus", 12.4, "Uranus", "Sideways Giant", 51118000, "51,118 km",
                new Color(138, 226, 236), null,
                "A pale icy giant tipped completely on its side like a rolling ball, with faint vertical rings shimmering around its chilly blue clouds.",
                new String[][]{{"Width", "51,118 km"}, {"Distance", "19.189 AU"}, {"Tilt", "97.8 deg"}, {"Moons", "28"}}));
        ORRERY_INFO.put("neptune", new ScaleItem("neptune", 12.6, "Neptune", "Deep Blue Giant", 49528000, "49,528 km",
                new Color(77, 124, 255), null,
                "The farthest major planet from the Sun — dark, freezing, and windswept. Sunlight takes 4 whole hours just to make the trip out here.",
                new String[][]{{"Width", "49,528 km"}, {"Distance", "30.070 AU"}, {"One Year", "164.8 yrs"}, {"Moons", "16"}}));
        ORRERY_INFO.put("pluto", new ScaleItem("pluto", 12.8, "Pluto", "Icy Dwarf World", 2376000, "2,376 km",
                new Color(196, 180, 168), null,
                "A tiny frozen world smaller than our Moon, gliding on a tilted oval path out in the icy edge of the Solar System with five moons of its own.",
                new String[][]{{"Width", "2,376 km"}, {"Avg Dist", "5.91B km"}, {"One Year", "248 yrs"}, {"Moons", "5"}}));
        ORRERY_INFO.put("halley", new ScaleItem("halley", 12.7, "Halley's Comet", "Returning Snowball", 11000, "11 km ice",
                new Color(92, 225, 255), null,
                "A cosmic snowball swinging back near Earth every 75-76 years. As it nears the Sun, sunlight blasts glowing twin tails stretching millions of kilometers behind it.",
                new String[][]{{"Core", "~11 km"}, {"Path", "0.59-35.1 AU"}, {"Returns", "Every 76 yrs"}, {"Next Visit", "Jul 28, 2061"}}));
        ORRERY_INFO.put("halebopp", new ScaleItem("halebopp", 13.0, "Hale-Bopp", "Great Comet", 60000, "60 km ice",
                new Color(255, 207, 110), null,
                "One of the brightest comets in living memory — people saw it gleaming with bare eyes for a record 18 months in 1997! It won't be back for over 2,000 years.",
                new String[][]{{"Core", "~60 km"}, {"Closest", "0.914 AU"}, {"Orbit", "~2,399 yrs"}, {"Next Visit", "~4385 AD"}}));
        ORRERY_INFO.put("voyager", new ScaleItem("voyager", 13.4, "Voyager 1", "Deep Space Scout", 2.59e13, "173.02 AU",
                new Color(255, 207, 110), null,
                "Launched back in 1977 with a golden record of Earth's sounds, it is now humanity's farthest explorer — radio messages take a full 24 hours just to reach it!",
                new String[][]{{"Distance", "173.02 AU"}, {"Signal Lag", "~24 hours"}, {"Speed", "17.0 km/s"}, {"Launched", "1977"}}));
        ORRERY_INFO.put("sun", DIVE_LAYERS.get(23));
    }
}
