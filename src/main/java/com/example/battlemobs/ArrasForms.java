package com.example.battlemobs;

import java.util.*;

/** Data for every arras.io tank, shape, crasher, sentry and boss. Guns are in body-radius units. */
public final class ArrasForms {
    public enum Kind { TANK, SHAPE, CRASHER, BOSS, SENTRY }
    public static final int[] TEAM_COL = {0x00B2E1, 0xF14E54, 0x00E06C, 0xBF7FF5, 0xF177DD, 0xFFE869};
    public static final String[] TEAM_NAME = {"blue", "red", "green", "purple", "enemy", "neutral"};
    public static final int ENEMY = 4, NEUTRAL = 5, MAX_LEVEL = 75;

    /** One gun / drone spawner / trap launcher / auto turret. */
    public static final class G implements Cloneable {
        public float len = 1.8f, wid = .75f, off, ang, dly, dmg = 1, spd = 1, rel = 1, size = 1, spread = .03f, ox, oz;
        public int type, pen; public boolean auto;
        G c() { try { return (G) clone(); } catch (CloneNotSupportedException e) { throw new RuntimeException(e); } }
        G l(float v) { G g = c(); g.len = v; return g; }  G w(float v) { G g = c(); g.wid = v; return g; }
        G o(float v) { G g = c(); g.off = v; return g; }  G a(float v) { G g = c(); g.ang = v; return g; }
        G d(float v) { G g = c(); g.dly = v; return g; }  G dm(float v) { G g = c(); g.dmg = v; return g; }
        G sp(float v) { G g = c(); g.spd = v; return g; } G rl(float v) { G g = c(); g.rel = v; return g; }
        G sz(float v) { G g = c(); g.size = v; return g; } G sg(float v) { G g = c(); g.spread = v; return g; }
        G t(int v) { G g = c(); g.type = v; return g; }   G pn(int v) { G g = c(); g.pen = v; return g; }
        G au(float x, float z) { G g = c(); g.auto = true; g.ox = x; g.oz = z; g.len = 1.2f; g.wid = .55f; g.dmg = .6f; g.rel = 1.4f; return g; }
    }
    public static final class Form {
        public final String id, name; public final Form parent; public final int tier; public final List<Form> next = new ArrayList<>();
        public Kind kind = Kind.TANK; public float r = .45f, hp = 1, bd = 1, spd = 1, range = 12; public int sides, xp = 60, color = -1, cap = 6, index, defTeam = -1;
        public String fl = ""; public G[] guns = {};
        Form(String id, String name, Form p) { this.id = id; this.name = name; parent = p; tier = p == null ? 1 : p.tier + 1; index = ALL.size(); ALL.add(this); BY_ID.put(id, this); if (p != null) p.next.add(this); }
        public boolean has(String f) { return fl.contains(f); }
        public int upAt() { return tier * 15; }
        Form r(float v) { r = v; return this; } Form hp(float v) { hp = v; return this; } Form bd(float v) { bd = v; return this; }
        Form spd(float v) { spd = v; return this; } Form rg(float v) { range = v; return this; } Form sd(int v) { sides = v; return this; }
        Form xp(int v) { xp = v; return this; } Form col(int v) { color = v; return this; } Form cap(int v) { cap = v; return this; }
        Form f(String v) { fl += " " + v; return this; } Form k(Kind v) { kind = v; return this; } Form tm(int t) { defTeam = t; return this; }
        Form g(Object... xs) { List<G> l = new ArrayList<>(); for (Object o : xs) { if (o instanceof G x) l.add(x); else for (G x : (G[]) o) l.add(x); } guns = l.toArray(new G[0]); return this; }
    }
    public static final List<Form> ALL = new ArrayList<>();
    public static final Map<String, Form> BY_ID = new LinkedHashMap<>();
    public static Form get(String id) { return BY_ID.getOrDefault(id, ALL.get(0)); }

    // ---- gun helpers
    static final G B = new G();
    static G[] ring(G g, int n) { G[] r = new G[n]; for (int i = 0; i < n; i++) r[i] = g.a(g.ang + 360f * i / n).d(g.dly + (i % 2) * .5f); return r; }
    static G[] pair(G g, float off) { return new G[]{g.o(-off), g.o(off).d(.5f)}; }
    static G[] fan(G g, float step, int n) { G[] r = new G[n]; for (int i = 0; i < n; i++) r[i] = g.a((i - (n - 1) / 2f) * step).d(i % 2 * .5f); return r; }
    static G[] cp(G[] a, float ang) { G[] r = new G[a.length]; for (int i = 0; i < a.length; i++) r[i] = a[i].a(a[i].ang + ang); return r; }
    static G[] many(G[] a, int n) { List<G> l = new ArrayList<>(); for (int i = 0; i < n; i++) l.addAll(Arrays.asList(cp(a, 360f * i / n))); return l.toArray(new G[0]); }
    static final G TW = B.w(.5f).dm(.6f), SN = B.l(2.5f).sp(1.5f).rl(1.6f).dm(1.1f).sg(.01f), MG = B.l(1.6f).w(1.1f).rl(.35f).dm(.55f).sg(.25f).sz(.8f).sp(.9f),
        PO = B.l(1.9f).w(1.1f).dm(2.2f).rl(2f).sz(1.7f).sp(.9f), TR = B.l(1.5f).w(.9f).t(2).rl(2.4f).dm(1.6f).sp(.8f).sz(1.5f).pn(4),
        DR = B.l(1.3f).w(1.1f).t(1).rl(3f).dm(1f).sp(.7f).sz(1.1f), SW = B.l(1.4f).w(.9f).t(4).rl(1.8f).dm(.7f).sz(.8f),
        MN = B.l(1.4f).w(1.2f).t(3).rl(6f).dm(1f).sz(1.4f), AU = B.au(0, 0), GN = B.w(.35f).l(1.7f).dm(.35f).rl(.6f).sg(.12f).sz(.7f);
    static Form T(Form p, String id, String name) { return new Form(id, name, p); }

    static {
        Form basic = new Form("basic", "Basic", null).g(B);
        // tier 2
        Form twin = T(basic, "twin", "Twin").g((Object) pair(TW, .45f));
        Form sniper = T(basic, "sniper", "Sniper").g(SN).rg(22);
        Form mg = T(basic, "machine_gun", "Machine Gun").g(MG);
        Form flank = T(basic, "flank_guard", "Flank Guard").g(B, B.a(120), B.a(240));
        Form dir = T(basic, "director", "Director").g(DR).cap(6);
        Form pound = T(basic, "pounder", "Pounder").g(PO).rg(10);
        Form trap = T(basic, "trapper", "Trapper").g(TR).rg(9);
        Form smash = T(basic, "smasher", "Smasher").sd(6).bd(3.2f).hp(1.6f).spd(1.1f).f("smash").g();
        // tier 3: twin
        Form dtwin = T(twin, "double_twin", "Double Twin").g((Object) pair(TW, .45f), (Object) cp(pair(TW, .45f), 180));
        T(twin, "triple_shot", "Triple Shot").g((Object) fan(B.dm(.7f), 40, 3));
        Form gunner = T(twin, "gunner", "Gunner").g(GN.o(-.7f), GN.o(.7f).d(.5f), GN.o(-.35f).l(2.1f).d(.25f), GN.o(.35f).l(2.1f).d(.75f));
        T(twin, "hewn_double", "Hewn Double").g((Object) pair(TW, .45f), TW.a(150).o(-.3f), TW.a(210).o(.3f));
        // sniper
        Form assassin = T(sniper, "assassin", "Assassin").g(SN.l(3.1f).sp(1.7f).rl(2.2f).dm(1.4f)).rg(28);
        Form hunter = T(sniper, "hunter", "Hunter").g(SN.l(2.8f).w(.8f).dm(1.5f).rl(2f), SN.l(2.3f).w(1.1f).dm(.7f).d(.3f)).rg(24);
        T(sniper, "rifle", "Rifle").g(SN.l(2.8f).w(.5f).rl(.7f).dm(.5f), GN.o(-.55f).l(2.2f), GN.o(.55f).l(2.2f).d(.5f)).rg(22);
        T(sniper, "trap_sniper", "Sniper Trapper").g(SN, TR.a(180)).rg(22);
        // machine gun
        T(mg, "sprayer", "Sprayer").g(MG.rl(.25f).dm(.45f), MG.l(2f).w(.8f).rl(1.1f).dm(.9f).sg(.05f).d(.5f));
        T(mg, "minigun", "Minigun").g(MG.l(2.1f).w(.8f).rl(.45f).sg(.18f), MG.l(1.8f).w(.8f).rl(.45f).sg(.18f).d(.33f), MG.l(1.5f).w(.8f).rl(.45f).sg(.18f).d(.66f));
        T(mg, "machine_trapper", "Machine Trapper").g(MG.rl(.4f), TR.a(180).w(1.1f).rl(1.2f));
        // flank guard
        Form tri = T(flank, "tri_angle", "Tri-Angle").g(B, B.a(150).dm(.5f), B.a(210).dm(.5f)).f("boost");
        Form quad = T(flank, "quad_tank", "Quad Tank").g((Object) ring(B, 4));
        T(flank, "twin_flank", "Twin Flank").g((Object) pair(TW, .45f), (Object) cp(pair(TW, .45f), 180));
        Form auto3 = T(flank, "auto_3", "Auto-3").g(AU.au(0, 1.0f), AU.au(.87f, -.5f), AU.au(-.87f, -.5f), B.w(.5f).l(1.5f).dm(.6f));
        Form hexa = T(flank, "hexa_tank", "Hexa Tank").g((Object) ring(B, 6));
        // director
        Form over = T(dir, "overseer", "Overseer").g(DR.a(90), DR.a(-90)).cap(8);
        Form cruiser = T(dir, "cruiser", "Cruiser").g(SW.o(-.5f), SW.o(.5f).d(.5f));
        Form under = T(dir, "underseer", "Underseer").g(DR.a(90).t(1).sz(1.3f), DR.a(-90)).f("necro").cap(10);
        Form manager = T(dir, "manager", "Manager").g(DR.sz(1.2f)).f("invis").cap(8);
        Form spawner = T(dir, "spawner", "Spawner").g(MN).cap(4);
        // pounder
        Form destroyer = T(pound, "destroyer", "Destroyer").g(PO.w(1.4f).dm(3.2f).rl(3.2f).sz(2.2f));
        Form artillery = T(pound, "artillery", "Artillery").g(PO.dm(1.8f), SN.a(30).o(.3f).dm(.7f).rl(1.2f), SN.a(-30).o(-.3f).dm(.7f).rl(1.2f).d(.5f)).rg(14);
        Form launcher = T(pound, "launcher", "Launcher").g(SW.l(1.8f).w(1.2f).rl(2f).dm(2f).sz(1.4f)).rg(14);
        T(pound, "skimmer", "Skimmer").g(PO.w(1.5f).l(2f).dm(2.4f).sz(1.9f).rl(2.4f));
        // trapper
        T(trap, "tri_trapper", "Tri-Trapper").g((Object) ring(TR, 3));
        T(trap, "gunner_trapper", "Gunner Trapper").g(TR.rl(2.8f), GN.a(180).o(-.5f).l(2.3f), GN.a(180).o(.5f).l(2.3f).d(.5f));
        T(trap, "overtrapper", "Overtrapper").g(TR, DR.a(90), DR.a(-90)).cap(6);
        T(trap, "mega_trapper", "Mega Trapper").g(TR.w(1.4f).sz(2.2f).dm(3f).rl(3.2f).pn(8));
        T(trap, "auto_trapper", "Auto-Trapper").g(TR, AU.au(0, 0));
        T(trap, "builder", "Builder").g(TR.w(1.2f).rl(1.6f).sz(1.7f));
        // smasher
        Form landmine = T(smash, "landmine", "Landmine").sd(6).bd(3.6f).hp(1.8f).spd(1.15f).f("smash still");
        Form spike = T(smash, "spike", "Spike").sd(6).bd(5.5f).hp(1.4f).spd(1.2f).f("smash spin");
        T(smash, "auto_smasher", "Auto-Smasher").sd(6).bd(3.4f).hp(1.8f).f("smash").g(AU.au(0, 0));
        // tier 4
        Form ttwin = T(dtwin, "triple_twin", "Triple Twin").g((Object) many(pair(TW, .4f), 3));
        T(dtwin, "quad_flank_twin", "Quad Twin Guard").g((Object) many(pair(TW, .4f), 4));
        Form pent = T(find("triple_shot"), "penta_shot", "Penta Shot").g((Object) fan(B.dm(.65f), 28, 5));
        T(find("triple_shot"), "spread_shot", "Spread Shot").g((Object) fan(B.dm(.5f).w(.5f), 18, 7));
        T(find("triple_shot"), "triplet", "Triplet").g(B.w(.55f).dm(.7f).l(2.1f), B.o(-.6f).w(.55f).dm(.6f), B.o(.6f).w(.55f).dm(.6f).d(.5f));
        T(gunner, "auto_gunner", "Auto-Gunner").g(GN.o(-.7f), GN.o(.7f).d(.5f), AU.au(0, 0));
        T(gunner, "nailgun", "Nailgun").g(GN.l(2.6f).w(.3f).sp(1.3f).rl(.4f), GN.o(-.6f), GN.o(.6f).d(.5f));
        T(assassin, "ranger", "Ranger").g(SN.l(3.4f).sp(1.9f).rl(2.4f).dm(1.6f), SN.l(2.4f).w(1.1f).d(.3f).dm(.7f)).rg(32);
        T(assassin, "stalker", "Stalker").g(SN.l(3.1f).sp(1.8f).rl(2.2f).dm(1.5f)).f("invis").rg(28);
        T(hunter, "predator", "Predator").g(SN.l(2.9f).w(.8f).dm(1.4f), SN.l(2.5f).w(1.0f).dm(.9f).d(.25f), SN.l(2.1f).w(1.25f).dm(.6f).d(.5f)).rg(26);
        T(hunter, "x_hunter", "X-Hunter").g(SN.l(2.8f).dm(1.5f), SN.l(2.3f).w(1.1f).dm(.7f).d(.3f), SN.a(180).l(1.6f).w(1.1f)).rg(24);
        T(destroyer, "hybrid", "Hybrid").g(PO.w(1.4f).dm(3f).rl(3f).sz(2.1f), DR.a(180)).cap(3);
        T(destroyer, "annihilator", "Annihilator").g(PO.w(1.9f).dm(4.5f).rl(4f).sz(2.8f)).rg(11);
        T(destroyer, "conqueror", "Conqueror").g(PO.w(1.4f).dm(3f).rl(3f).sz(2f), PO.a(180).w(1.4f).dm(3f).rl(3f).sz(2f).d(.5f));
        T(artillery, "mortar", "Mortar").g(PO.dm(1.4f), SN.a(25).dm(.6f).rl(1f), SN.a(-25).dm(.6f).rl(1f).d(.5f), SN.a(0).o(.0f).dm(.6f).d(.25f).w(.5f)).rg(15);
        T(launcher, "rocketeer", "Rocketeer").g(SW.l(1.9f).w(1.4f).rl(2.2f).dm(3f).sz(1.7f)).rg(15);
        T(launcher, "swarmer", "Swarmer").g(SW.l(2f).w(1.6f).rl(1.2f).dm(1f).sz(1.3f)).rg(16);
        T(over, "overlord", "Overlord").g(DR.a(0), DR.a(90), DR.a(180), DR.a(270)).cap(10);
        T(over, "fortress", "Fortress").g(DR.a(120), DR.a(240), TR.a(0).w(.9f), TR.a(60).rl(3f).sz(1.2f), TR.a(300).rl(3f).sz(1.2f)).cap(6);
        T(over, "auto_overseer", "Auto-Overseer").g(DR.a(90), DR.a(-90), AU.au(0, 0)).cap(8);
        T(cruiser, "battleship", "Battleship").g(SW.a(90).o(-.4f), SW.a(90).o(.4f).d(.5f), SW.a(-90).o(-.4f), SW.a(-90).o(.4f).d(.5f)).cap(6);
        T(cruiser, "carrier", "Carrier").g(DR.a(-20).o(.6f), DR.o(0), DR.a(20).o(-.6f)).cap(8);
        T(under, "necromancer", "Necromancer").g(DR.a(90).sz(1.4f), DR.a(-90).sz(1.4f)).f("necro").cap(14);
        T(under, "maleficitor", "Maleficitor").g(DR.a(90).sz(1.3f), DR.a(-90).sz(1.3f), DR.a(180)).f("necro").cap(12);
        T(manager, "mothership", "Mothership").g((Object) ring(DR.sz(1.1f), 8)).cap(16).hp(1.5f);
        T(spawner, "factory", "Factory").g(MN.l(1.9f).w(1.6f).rl(4f)).cap(6).f("factory");
        T(tri, "booster", "Booster").g(B, B.a(140).dm(.5f), B.a(220).dm(.5f), B.a(160).dm(.4f).o(.3f), B.a(200).dm(.4f).o(-.3f)).f("boost").spd(1.15f);
        T(tri, "fighter", "Fighter").g(B, B.a(90).dm(.6f), B.a(-90).dm(.6f), B.a(150).dm(.5f), B.a(210).dm(.5f)).f("boost");
        T(tri, "surfer", "Surfer").g(B, SW.a(120).dm(.6f), SW.a(240).dm(.6f)).f("boost");
        T(quad, "octo_tank", "Octo Tank").g((Object) ring(B, 8));
        T(quad, "auto_4", "Auto-4").g(AU.au(1, 0), AU.au(-1, 0), AU.au(0, 1), AU.au(0, -1), B.w(.5f).dm(.6f));
        T(quad, "tetra_trapper", "Tetra-Trapper").g((Object) ring(TR, 4));
        T(auto3, "auto_5", "Auto-5").g(AU.au(0, 1f), AU.au(.95f, .31f), AU.au(.59f, -.81f), AU.au(-.59f, -.81f), AU.au(-.95f, .31f));
        T(find("twin_flank"), "triple_twin_flank", "Triple Twin Flank").g((Object) many(pair(TW, .4f), 5));
        T(hexa, "dodeca_tank", "Dodeca Tank").g((Object) ring(B.dm(.6f), 12));
        T(find("tri_trapper"), "hexa_trapper", "Hexa-Trapper").g((Object) ring(TR, 6));
        T(find("mega_trapper"), "giga_trapper", "Giga Trapper").g(TR.w(1.7f).sz(3f).dm(4f).rl(4f).pn(14));
        T(find("overtrapper"), "overgunner", "Overgunner").g(TR, GN.a(180), DR.a(90), DR.a(-90)).cap(6);
        T(find("auto_trapper"), "auto_builder", "Auto-Builder").g(TR.w(1.2f).sz(1.7f), AU.au(0, 0));
        T(landmine, "mine_layer", "Mine Layer").sd(6).bd(4f).hp(2f).f("smash still").g(TR.a(180).l(1.2f));
        T(spike, "megaspike", "Mega Spike").sd(6).bd(7f).hp(1.6f).f("smash spin").r(.6f);
        T(find("auto_smasher"), "auto_spike", "Auto-Spike").sd(6).bd(5f).hp(1.8f).f("smash spin").g(AU.au(0, 0));
        // tier 5 from triple twin
        for (String[] s : new String[][]{{"quad_twin", "Quad Twin"}, {"auto_triple_twin", "Auto-Triple Twin"}, {"bent_triple", "Bent Triple"}, {"hewn_triple", "Hewn Triple"}, {"triple_gunner", "Triple Gunner"}, {"warkwarkwark", "Warkwarkwark"}}) {
            Form x = T(ttwin, s[0], s[1]);
            switch (s[0]) {
                case "quad_twin" -> x.g((Object) many(pair(TW, .4f), 4));
                case "auto_triple_twin" -> x.g((Object) many(pair(TW, .4f), 3), AU.au(0, 0));
                case "bent_triple" -> x.g((Object) many(fan(B.dm(.5f), 25, 3), 3));
                case "hewn_triple" -> x.g((Object) many(pair(TW, .4f), 3), (Object) many(new G[]{TW.a(150).dm(.4f)}, 3));
                case "triple_gunner" -> x.g((Object) many(new G[]{GN.o(-.7f), GN.o(.7f).d(.5f), GN.o(-.35f).l(2.1f), GN.o(.35f).l(2.1f).d(.5f)}, 3));
                default -> x.g((Object) many(new G[]{TR.o(-.4f).rl(1.6f), TR.o(.4f).rl(1.6f).d(.5f)}, 3));
            }
        }
        // ---- shapes (neutral)
        shape("egg", "Egg", 0, .2f, .3f, 1, 1, 0xFBE8C0, 1); shape("square", "Square", 4, .35f, 1.2f, 1, 10, 0xFFE869, 2);
        shape("triangle", "Triangle", 3, .4f, 2.5f, 2, 25, 0xFC7677, 3); shape("pentagon", "Pentagon", 5, .65f, 10f, 3.5f, 130, 0x768DFC, 5);
        shape("beta_pentagon", "Beta Pentagon", 5, 1.2f, 40f, 5, 700, 0x768DFC, 7); shape("alpha_pentagon", "Alpha Pentagon", 5, 2.2f, 120f, 7, 3000, 0x768DFC, 8);
        // ---- crasher & sentries (enemy team)
        new Form("crasher", "Crasher", null).k(Kind.CRASHER).sd(3).r(.3f).hp(.6f).bd(1.2f).spd(1.25f).xp(15).col(0xF177DD).tm(ENEMY);
        sentry("sentry_gun", "Sentry Gun", B.l(1.9f).w(1).dm(1.4f).sg(.05f).rl(1.6f)); sentry("sentry_swarm", "Sentry Swarm", SW.l(1.9f).rl(1.5f).dm(1.1f));
        sentry("sentry_trap", "Sentry Trap", TR.rl(2.4f)); 
        // ---- bosses
        boss("elite_destroyer", "Elite Destroyer", 2.2f, 14, 0xF177DD, ring(PO.dm(2.5f).sz(2.2f).rl(2.5f), 3), AU.au(1.2f, 0), AU.au(-1.2f, 0));
        boss("elite_gunner", "Elite Gunner", 2.2f, 12, 0xF177DD, new G[]{GN.o(-.8f).l(2.2f), GN.o(.8f).l(2.2f).d(.5f), TR.a(90).rl(3f), TR.a(-90).rl(3f), TR.a(180).rl(3f).sz(2f)});
        boss("elite_sprayer", "Elite Sprayer", 2.2f, 12, 0xF177DD, ring(MG.rl(.3f).dm(.7f), 6));
        boss("elite_battleship", "Elite Battleship", 2.2f, 12, 0xF177DD, ring(SW.rl(1.4f), 3), DR.a(60), DR.a(-60));
        boss("elite_spawner", "Elite Spawner", 2.4f, 12, 0xF177DD, ring(MN.l(2f).w(1.6f).rl(5f), 3));
        boss("summoner", "Summoner", 3f, 20, 0xFFE869, ring(DR.sz(1.8f).rl(2f), 3));
        boss("defender", "Defender", 3f, 22, 0xFC7677, ring(TR.sz(2f).rl(2f).w(1.2f), 4), AU.au(1.3f, 0), AU.au(-1.3f, 0));
        boss("guardian", "Guardian", 3f, 24, 0x768DFC, ring(MN.l(2.1f).w(1.5f).rl(2.5f).sz(1.5f), 1), MG.a(180).rl(.7f));
        boss("fallen_overlord", "Fallen Overlord", 3f, 26, 0x555555, ring(DR.sz(1.6f).rl(1.5f), 6));
        boss("fallen_booster", "Fallen Booster", 3f, 26, 0x555555, ring(B.dm(1.2f).rl(.7f), 8)).spd(1.8f);
        boss("palisade", "Palisade", 3.2f, 30, 0xF177DD, ring(TR.rl(1.5f).sz(2f).w(1.2f), 5));
        boss("rogue_palisade", "Rogue Palisade", 3.4f, 32, 0xF177DD, ring(TR.rl(1.2f).sz(2f).w(1.2f), 5), AU.au(1.4f, 0), AU.au(-1.4f, 0), AU.au(0, 1.4f));
        boss("paladin", "Paladin", 4.5f, 60, 0xFFD700, ring(DR.sz(1.8f).rl(1.5f), 4), ring(PO.dm(3f).rl(2f).sz(2f).d(.25f), 4));
        boss("freyja", "Freyja", 4.5f, 60, 0xFF8FB0, ring(SW.rl(1f), 6), ring(DR.sz(1.6f), 3));
        boss("zaphkiel", "Zaphkiel", 4.5f, 60, 0x7CFF8A, ring(MG.rl(.3f).dm(.8f), 8), ring(DR.sz(1.5f), 2));
        boss("nyx", "Nyx", 4.5f, 60, 0x9966FF, ring(TR.rl(1.2f).sz(2.2f), 6), ring(SN.dm(2f).rl(2f), 3));
        boss("theia", "Theia", 4.5f, 60, 0xFFFFFF, ring(PO.dm(3f).rl(1.5f).sz(2f), 5), ring(MN.rl(5f), 2));
        boss("atlas", "Atlas", 5.5f, 90, 0xFFB347, ring(DR.sz(2f).rl(1.2f), 8), ring(PO.dm(3.5f).sz(2.4f).rl(2f), 4));
        boss("rhea", "Rhea", 5.5f, 90, 0x66DDFF, ring(SW.rl(.8f).dm(1.2f), 8), ring(TR.sz(2.4f).rl(1.5f), 4));
        boss("julius", "Julius", 5.5f, 90, 0xFF5555, ring(MG.rl(.25f).dm(1f), 10), ring(DR.sz(1.7f), 4));
        boss("genghis", "Genghis", 5.5f, 90, 0xAA7744, ring(SN.dm(3f).rl(1.5f), 6), ring(MN.rl(4f), 3));
        boss("napoleon", "Napoleon", 5.5f, 90, 0x5577FF, ring(PO.dm(4f).sz(2.6f).rl(2f), 6), ring(DR.sz(1.8f), 6));
    }
    static { for (Form f : ALL) if (f.guns.length > 0 && f.guns[0].type == 2 && f.range > 6) f.range = 6; }
    static Form find(String id) { return BY_ID.get(id); }
    static void shape(String id, String name, int sides, float r, float hp, float bd, int xp, int col, int sz) {
        new Form(id, name, null).k(Kind.SHAPE).sd(sides).r(r).hp(hp).bd(bd).spd(.15f).xp(xp).col(col).tm(NEUTRAL);
    }
    static void sentry(String id, String name, G gun) { new Form(id, name, null).k(Kind.SENTRY).sd(3).r(.9f).hp(5).bd(1).xp(150).col(0xF177DD).tm(ENEMY).g(gun).rg(16); }
    static Form boss(String id, String name, float r, float hp, int col, Object... guns) {
        return new Form(id, name, null).k(Kind.BOSS).r(r).hp(hp).bd(2).spd(.55f).xp((int) (hp * 120)).col(col).tm(ENEMY).cap(20).rg(18).g(guns);
    }
    public static int needXp(int level) { return 25 + 6 * level; }
}
