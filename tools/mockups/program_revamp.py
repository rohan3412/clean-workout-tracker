"""Program revamp mockups (docs/program-revamp-plan.md, sections 1-2): HTML phone frames, 360x800 dp at 1x, Dark and Light
in the Cobalt theme, laid out four to a sheet and screenshotted with headless Edge into artifacts/program-revamp/.

Run from the repository root: python tools/mockups/program_revamp.py
"""
import pathlib, subprocess, tempfile

ROOT = pathlib.Path(__file__).resolve().parents[2]
OUT = ROOT / "artifacts" / "program-revamp"
FONT = (ROOT / "shared/src/commonMain/composeResources/font/inter.ttf").as_uri()
EDGE = r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"

# Cobalt, from Look.kt: page, card, text, muted, accent, ink.
CSS = """
@font-face { font-family: Inter; src: url('%s'); font-weight: 100 900; }
* { box-sizing: border-box; margin: 0; padding: 0; }
body { background: #26272B; font-family: Inter; padding: 28px 32px 32px; width: 1576px; overflow: hidden; }
h1 { color: #E8E9EC; font-size: 20px; font-weight: 700; margin-bottom: 4px; }
.sub { color: #9A9CA3; font-size: 13px; margin-bottom: 20px; }
.row { display: flex; gap: 24px; }
.cell .lab { color: #D5D7DC; font-size: 14px; font-weight: 600; margin-bottom: 10px; height: 18px; }
.cell .lab span { color: #8E9198; font-weight: 400; }

.dark  { --page:#0B0D13; --card:#181A20; --text:#EEF0F4; --muted:#A0A5AE; --accent:#6489FE; --ink:#0E141F;
         --sheet:#181A21; --raise:rgba(255,255,255,0.055); --edge:rgba(255,255,255,0.10);
         --hair:rgba(255,255,255,0.07); --fill:rgba(255,255,255,0.07); --atint:rgba(100,137,254,0.16);
         --scrim:rgba(0,0,0,0.55); --grid:rgba(100,137,254,0.045); --body:#3A3E48; --shadow:0 -10px 40px rgba(0,0,0,0.6); }
.light { --page:#ECF0FA; --card:#FFFFFF; --text:#181B20; --muted:#555B66; --accent:#2A44BC; --ink:#FFFFFF;
         --sheet:#F3F5FB; --raise:#FFFFFF; --edge:rgba(24,27,32,0.06);
         --hair:rgba(24,27,32,0.08); --fill:rgba(24,27,32,0.055); --atint:rgba(42,68,188,0.10);
         --scrim:rgba(20,24,40,0.30); --grid:rgba(42,68,188,0.05); --body:#C9CEDA; --shadow:0 -8px 30px rgba(20,30,70,0.16); }

.phone { width: 360px; height: 800px; position: relative; overflow: hidden; border-radius: 28px; color: var(--text);
         background: var(--page); font-feature-settings: 'tnum' 1, 'cv11' 1; letter-spacing: 0;
         box-shadow: 0 0 0 1px rgba(255,255,255,0.06), 0 12px 40px rgba(0,0,0,0.35); }
.grid { position: absolute; inset: 0;
        background-image: linear-gradient(var(--grid) 1px, transparent 1px), linear-gradient(90deg, var(--grid) 1px, transparent 1px);
        background-size: 16px 16px; }
.glow { position: absolute; left: -40px; right: -40px; top: -120px; height: 300px;
        background: radial-gradient(ellipse at 50%% 30%%, var(--atint), transparent 70%%); }
.sb { position: absolute; top: 0; left: 0; right: 0; height: 28px; display: flex; align-items: center; justify-content: space-between;
      padding: 0 20px 0 22px; font-size: 13px; font-weight: 600; z-index: 20; }
.sb svg { display: block; }
.gest { position: absolute; bottom: 8px; left: 126px; width: 108px; height: 4px; border-radius: 2px; background: var(--text);
        opacity: 0.35; z-index: 30; }

/* the page behind a sheet */
.behind { position: absolute; inset: 0; transform: scale(0.93); transform-origin: 50%% 0; border-radius: 24px; overflow: hidden; }
.scrim { position: absolute; inset: 0; background: var(--scrim); z-index: 5; }
.bigtitle { font-size: 32px; font-weight: 700; letter-spacing: -0.01em; }
.sheet { position: absolute; left: 0; right: 0; bottom: 0; background: var(--sheet); border-radius: 24px 24px 0 0; z-index: 10;
         box-shadow: var(--shadow), inset 0 1px 0 var(--edge); overflow: hidden; }
.grab { width: 36px; height: 4px; border-radius: 2px; background: var(--muted); opacity: 0.45; margin: 8px auto 4px; }
.pad { padding: 0 16px; }

.hrow { display: flex; align-items: center; justify-content: space-between; height: 44px; }
.stitle { font-size: 22px; font-weight: 700; letter-spacing: -0.005em; }
.icons { display: flex; gap: 4px; color: var(--text); }
.ibtn { width: 36px; height: 36px; border-radius: 18px; display: flex; align-items: center; justify-content: center; }
.ibtn.f { background: var(--fill); }
.cap { font-size: 11px; font-weight: 600; letter-spacing: 0.08em; text-transform: uppercase; color: var(--muted); }
.caprow { display: flex; justify-content: space-between; align-items: baseline; margin: 18px 0 8px; }
.link { color: var(--accent); font-size: 13px; font-weight: 600; }
.muted { color: var(--muted); }

.starts { display: flex; gap: 8px; margin-top: 6px; }
.start { flex: 1; height: 40px; border-radius: 18px; background: var(--raise); box-shadow: inset 0 1px 0 var(--edge);
         display: flex; align-items: center; gap: 8px; padding: 0 14px; font-size: 14px; font-weight: 500; }
.light .start, .light .tcard, .light .pcard, .light .xcard { box-shadow: 0 1px 2px rgba(20,30,70,0.06), 0 0 0 1px var(--edge); }

.tabs { display: flex; gap: 8px; margin-top: 14px; white-space: nowrap; }
.tab { height: 36px; border-radius: 18px; padding: 0 6px 0 14px; display: flex; align-items: center; gap: 2px; font-size: 14px;
       font-weight: 500; color: var(--muted); background: var(--fill); flex: none; }
.tab.on { background: var(--atint); color: var(--accent); font-weight: 600; box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--accent) 45%%, transparent); }
.tab .dots { width: 22px; height: 28px; display: flex; align-items: center; justify-content: center; opacity: 0.8; }

.cards { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
.tcard { background: var(--raise); border-radius: 18px; padding: 12px 14px 12px; height: 76px; box-shadow: inset 0 1px 0 var(--edge); position: relative; }
.tcard .n { font-size: 15px; font-weight: 600; margin-bottom: 6px; white-space: nowrap; }
.tcard .l { font-size: 12px; color: var(--muted); line-height: 17px; }
.tcard .tag { position: absolute; right: 12px; top: 13px; }
.more { text-align: center; padding: 10px 0 0; }

.chips { display: flex; gap: 8px; margin: 18px 0 4px; }
.chip { height: 32px; border-radius: 8px; padding: 0 12px; display: flex; align-items: center; gap: 6px; font-size: 13px; font-weight: 500;
        color: var(--muted); box-shadow: inset 0 0 0 1px var(--hair); }
.chip.on { background: var(--atint); color: var(--accent); box-shadow: none; font-weight: 600; }

.lrow { display: flex; align-items: center; justify-content: space-between; height: 48px; border-bottom: 1px solid var(--hair); font-size: 15px; }
.lrow:last-child { border-bottom: none; }
.lrow .r { font-size: 13px; color: var(--muted); }
.ptag { display: inline-flex; align-items: center; height: 18px; padding: 0 6px; border-radius: 6px; font-size: 11px; font-weight: 600;
        letter-spacing: 0.01em; color: var(--muted); background: var(--fill); margin-left: 8px; vertical-align: 2px; }

.pcards { display: flex; gap: 8px; margin-top: 14px; }
.pcard { flex: none; width: 196px; height: 112px; border-radius: 18px; background: var(--raise); box-shadow: inset 0 1px 0 var(--edge);
         padding: 12px 8px 12px 14px; position: relative; }
.pcard.cur { box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--accent) 55%%, transparent); background: color-mix(in srgb, var(--accent) 9%%, var(--raise)); }
.light .pcard.cur { box-shadow: 0 0 0 1.5px var(--accent); }
.pcard .t { display: flex; justify-content: space-between; align-items: center; }
.pcard .n { font-size: 16px; font-weight: 700; }
.pcard .l { font-size: 12px; color: var(--muted); line-height: 17px; }
.pill { display: inline-flex; align-items: center; height: 20px; padding: 0 8px; border-radius: 8px; font-size: 11px; font-weight: 600;
        background: var(--atint); color: var(--accent); }
.rot { display: flex; gap: 4px; position: absolute; left: 14px; bottom: 14px; }
.rot i { width: 18px; height: 4px; border-radius: 2px; background: var(--fill); display: block; }
.dark .rot i { background: rgba(255,255,255,0.12); }
.rot i.d { background: color-mix(in srgb, var(--accent) 55%%, transparent); }
.rot i.nx { background: var(--accent); }

.fade-b { position: absolute; left: 0; right: 0; bottom: 0; height: 56px; background: linear-gradient(transparent, var(--sheet)); z-index: 11; }
</style>"""


def icon(name, size=20, color="currentColor", sw=1.8):
    p = {
        "back": '<path d="M19 12H5M11 6l-6 6 6 6"/>',
        "dots": '<circle cx="12" cy="5.5" r="1.2" fill="C"/><circle cx="12" cy="12" r="1.2" fill="C"/><circle cx="12" cy="18.5" r="1.2" fill="C"/>',
        "search": '<circle cx="11" cy="11" r="6.5"/><path d="M16 16l4.5 4.5"/>',
        "plus": '<path d="M12 5v14M5 12h14"/>',
        "chev": '<path d="M9 6l6 6-6 6"/>',
        "down": '<path d="M6 9l6 6 6-6"/>',
        "up": '<path d="M6 15l6-6 6 6"/>',
        "play": '<path d="M8 5.5v13l10.5-6.5z" fill="C" stroke="none"/>',
        "list": '<path d="M9 6.5h11M9 12h11M9 17.5h11"/><circle cx="4.5" cy="6.5" r="1" fill="C"/><circle cx="4.5" cy="12" r="1" fill="C"/><circle cx="4.5" cy="17.5" r="1" fill="C"/>',
        "drag": '<path d="M5 9h14M5 15h14"/>',
        "home": '<path d="M4 11l8-6.5 8 6.5V20H4z"/>',
        "info": '<circle cx="12" cy="12" r="8.5"/><path d="M12 11v5.5M12 7.6v.2"/>',
    }[name].replace("C", color)
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 24 24" fill="none" stroke="{color}" stroke-width="{sw}" '
            f'stroke-linecap="round" stroke-linejoin="round">{p}</svg>')


def statusbar():
    return ('<div class="sb"><span>9:41</span><span style="display:flex;gap:6px;align-items:center">'
            '<svg width="15" height="11" viewBox="0 0 15 11"><path d="M1 10h2V7H1zM5 10h2V5H5zM9 10h2V3H9zM13 10h2V1h-2z" fill="currentColor"/></svg>'
            '<svg width="15" height="11" viewBox="0 0 15 11"><path d="M7.5 10.5L.5 3.5a10 10 0 0 1 14 0z" fill="currentColor"/></svg>'
            '<svg width="22" height="11" viewBox="0 0 22 11"><rect x=".5" y=".5" width="18" height="10" rx="2.5" fill="none" stroke="currentColor" opacity=".5"/>'
            '<rect x="2" y="2" width="13" height="7" rx="1.2" fill="currentColor"/><rect x="19.5" y="3.5" width="1.6" height="4" rx=".8" fill="currentColor" opacity=".5"/></svg>'
            '</span></div>')


def phone(theme, inner, grid=True):
    return (f'<div class="phone {theme}">{"<div class=grid></div>" if grid else ""}{statusbar()}{inner}<div class="gest"></div></div>')


def home_behind():
    """Home, shrunk and dimmed under a sheet."""
    tiles = "".join(f'<div style="flex:1;height:84px;border-radius:18px;background:var(--card)"></div>' for _ in range(2))
    return ('<div class="behind" style="background:var(--page)"><div class="grid"></div><div class="glow"></div>'
            '<div style="position:relative;padding:40px 16px 0">'
            '<div style="height:110px;border-radius:18px;background:var(--card)"></div>'
            f'<div style="display:flex;gap:8px;margin-top:8px">{tiles}</div></div></div><div class="scrim"></div>')


def sheet(inner, top=64):
    return f'<div class="sheet" style="top:{top}px"><div class="grab"></div>{inner}</div>'


def sheet_head():
    return ('<div class="pad"><div class="hrow"><div class="stitle">Start a workout</div><div class="icons">'
            f'<div class="ibtn">{icon("search")}</div><div class="ibtn">{icon("plus")}</div><div class="ibtn">{icon("dots")}</div></div></div>'
            '<div class="starts">'
            f'<div class="start">{icon("play", 16, "var(--accent)")}Empty workout</div>'
            f'<div class="start">{icon("list", 18, "var(--accent)")}Pick exercises</div></div></div>')


def tabs():
    t = [("PPL", True), ("Upper/Lower", False), ("Home gym", False)]
    return ('<div class="tabs pad">' + "".join(
        f'<div class="tab{" on" if on else ""}">{n}<span class="dots">{icon("dots", 18)}</span></div>' for n, on in t) + "</div>")


def tcard(name, when, meta, tag=""):
    t = f'<span class="ptag tag" style="margin:0">{tag}</span>' if tag else ""
    return f'<div class="tcard"><div class="n">{name}</div>{t}<div class="l">{when}</div><div class="l">{meta}</div></div>'


PPL_RECENT = [("Legs B", "Yesterday", "62 min · 16 sets"), ("Pull B", "2 days ago", "50 min · 17 sets"),
              ("Push B", "3 days ago", "55 min · 18 sets"), ("Legs A", "5 days ago", "64 min · 16 sets"),
              ("Pull A", "6 days ago", "52 min · 17 sets"), ("Push A", "1 week ago", "55 min · 18 sets")]
ALL_RECENT = PPL_RECENT[:5] + [("Arms & abs", "9 days ago", "40 min · 15 sets")]
PLAIN = [("Arms & abs", "9 days ago"), ("Full body", "2 weeks ago"), ("Deload upper", "5 weeks ago"),
         ("Hotel workout", "2 months ago"), ("Push A", "3 months ago")]


def cards(items):
    return '<div class="cards">' + "".join(tcard(*c) for c in items) + "</div>"


def chips(all_on=False):
    return ('<div class="chips">'
            f'<div class="chip{"" if all_on else " on"}">Not in a program</div><div class="chip{" on" if all_on else ""}">All</div></div>')


def rows(items):
    out = []
    for name, when, *tag in items:
        t = f'<span class="ptag">{tag[0]}</span>' if tag and tag[0] else ""
        out.append(f'<div class="lrow"><span>{name}{t}</span><span class="r">{when}</span></div>')
    return "<div>" + "".join(out) + "</div>"


# 1A: tabs filter what is below them
def screen_1a(theme):
    body = (sheet_head() + tabs() + '<div class="pad">'
            '<div class="caprow"><span class="cap">Recent in PPL</span></div>' + cards(PPL_RECENT)
            + '<div class="more"><span class="link">Show more</span></div>'
            + chips() + rows(PLAIN) + "</div>" + '<div class="fade-b"></div>')
    return phone(theme, home_behind() + sheet(body))


# 1B: programs as cards, no tabs
def pcard(name, line1, line2, cur=False, done=0, n=6, nxt=None):
    bars = "".join(f'<i class="{"nx" if i == nxt else ("d" if i < done else "")}"></i>' for i in range(n))
    pill = '<span class="pill" style="margin-left:8px">Current</span>' if cur else ""
    return (f'<div class="pcard{" cur" if cur else ""}"><div class="t"><span style="display:flex;align-items:center">'
            f'<span class="n">{name}</span>{pill}</span><span class="dots" style="color:var(--muted);height:24px">{icon("dots", 18)}</span></div>'
            f'<div class="l" style="margin-top:4px">{line1}</div><div class="l">{line2}</div><div class="rot">{bars}</div></div>')


def screen_1b(theme):
    progs = ('<div class="pcards" style="padding-left:16px">'
             + pcard("PPL", "6 templates", "Next: Push A", cur=True, nxt=0)
             + pcard("Upper/Lower", "4 templates", "Last: 3 weeks ago", n=4)
             + pcard("Home gym", "3 templates", "Last: 2 months ago", n=3) + "</div>")
    body = (sheet_head() + '<div class="pad"><div class="caprow" style="margin-bottom:0"><span class="cap">Programs</span>'
            '<span class="link">New</span></div></div>' + progs + '<div class="pad">'
            '<div class="caprow"><span class="cap">Recent</span></div>' + cards(ALL_RECENT)
            + '<div class="more"><span class="link">Show more</span></div>'
            + chips() + rows(PLAIN) + "</div>" + '<div class="fade-b"></div>')
    return phone(theme, home_behind() + sheet(body))


# 2: the program page
def ring(score, size=76, sw=7):
    r = (size - sw) / 2
    c = 2 * 3.14159265 * r
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 {size} {size}" style="transform:rotate(-90deg)">'
            f'<circle cx="{size/2}" cy="{size/2}" r="{r}" fill="none" stroke="var(--fill)" stroke-width="{sw}"/>'
            f'<circle cx="{size/2}" cy="{size/2}" r="{r}" fill="none" stroke="var(--accent)" stroke-width="{sw}" stroke-linecap="round" '
            f'stroke-dasharray="{c*score/100:.1f} {c:.1f}"/></svg>')


def score(name, val, reason):
    return (f'<div style="flex:1;display:flex;flex-direction:column;align-items:center;text-align:center">'
            f'<div style="position:relative;width:76px;height:76px">{ring(val)}'
            f'<div style="position:absolute;inset:0;display:flex;align-items:center;justify-content:center;font-size:22px;font-weight:600">{val}</div></div>'
            f'<div style="font-size:14px;font-weight:600;margin-top:8px">{name}</div>'
            f'<div class="muted" style="font-size:12px;line-height:16px;margin-top:2px">{reason}</div></div>')


def backbar(title="", right=True):
    r = f'<div class="ibtn">{icon("dots")}</div>' if right else ""
    return (f'<div style="position:relative;z-index:3;display:flex;align-items:center;justify-content:space-between;height:56px;margin-top:28px;padding:0 6px">'
            f'<div style="display:flex;align-items:center;gap:6px"><div class="ibtn" style="width:44px;height:44px">{icon("back", 22)}</div>'
            f'<span style="font-size:20px;font-weight:500">{title}</span></div>{r}</div>')


def screen_2(theme):
    rot = [("Push A", "1 week ago"), ("Pull A", "6 days ago"), ("Legs A", "5 days ago"),
           ("Push B", "3 days ago"), ("Pull B", "2 days ago"), ("Legs B", "Yesterday")]
    rws = []
    for i, (n, w) in enumerate(rot):
        nx = i == 0
        num = (f'<div style="width:28px;height:28px;border-radius:14px;display:flex;align-items:center;justify-content:center;font-size:13px;font-weight:600;'
               + ("color:var(--accent);box-shadow:inset 0 0 0 2px var(--accent)" if nx else "color:var(--muted);background:var(--fill)")
               + f'">{i+1}</div>')
        sub = '<span style="color:var(--accent);font-weight:600">Up next</span> · ' if nx else ""
        rws.append(f'<div class="lrow" style="height:52px;justify-content:flex-start;gap:14px">{num}'
                   f'<div style="flex:1"><div style="font-size:15px;font-weight:{600 if nx else 400}">{n}</div>'
                   f'<div class="muted" style="font-size:12px;margin-top:2px">{sub}{w}</div></div>'
                   f'<span class="muted" style="font-size:12px">{"8" if "Push" in n else ("7" if "Pull" in n else "6")} exercises</span></div>')
    body = (backbar() + '<div class="pad" style="position:relative;z-index:2">'
            '<div style="display:flex;align-items:center;gap:10px"><span style="font-size:26px;font-weight:700">PPL</span>'
            '<span class="pill">Current</span></div>'
            '<div style="display:flex;align-items:center;gap:8px;margin-top:6px"><span class="ptag" style="margin:0">by Rohan</span>'
            '<span class="muted" style="font-size:13px">6 days a week · about 1 hour</span></div>'
            '<div class="caprow" style="margin-top:16px"><span class="cap">Rotation</span><span class="link">Reorder</span></div>'
            + "<div>" + "".join(rws) + "</div>"
            '<div class="caprow" style="margin-top:16px"><span class="cap">Last 4 weeks</span><span class="link">All stats</span></div>'
            '<div style="background:var(--card);border-radius:18px;padding:16px 12px 16px;display:flex;gap:8px;box-shadow:inset 0 1px 0 var(--edge)">'
            + score("Consistency", 86, "19 of 22 days on plan")
            + score("Balance", 64, "Pull 30 % under push")
            + "</div></div>"
            '<div style="position:absolute;left:0;right:0;bottom:0;height:96px;z-index:4;'
            'background:linear-gradient(transparent, var(--page) 40%)"></div>'
            '<div style="position:absolute;left:16px;right:16px;bottom:24px;z-index:5;height:52px;border-radius:18px;background:var(--accent);'
            'color:var(--ink);display:flex;align-items:center;justify-content:center;gap:8px;font-size:16px;font-weight:600;'
            'box-shadow:0 6px 20px color-mix(in srgb, var(--accent) 30%, transparent)">'
            f'{icon("play", 16, "var(--ink)")}Start Push A</div>')
    return phone(theme, '<div class="glow"></div>' + body)


# 3: a template card opened in place, mid-scroll, Start pinned
def figure(w=74):
    """A simple front-body silhouette; chest, front delts and triceps in the accent."""
    b, a = "var(--body)", "var(--accent)"
    return (f'<svg width="{w}" height="{w*1.6:.0f}" viewBox="0 0 100 160">'
            f'<circle cx="50" cy="14" r="10" fill="{b}"/>'
            f'<path d="M44 24h12v6H44z" fill="{b}"/>'
            f'<path d="M30 32 Q50 28 70 32 L68 70 Q50 76 32 70z" fill="{b}"/>'          # torso
            f'<path d="M33 34 Q42 31 49 33 L49 48 Q40 51 33 46z" fill="{a}"/>'          # chest L
            f'<path d="M51 33 Q58 31 67 34 L67 46 Q60 51 51 48z" fill="{a}"/>'          # chest R
            f'<ellipse cx="27" cy="38" rx="7" ry="8" fill="{a}" opacity="0.75"/>'       # front delts
            f'<ellipse cx="73" cy="38" rx="7" ry="8" fill="{a}" opacity="0.75"/>'
            f'<path d="M20 44 L28 46 L26 76 L18 74z" fill="{a}" opacity="0.5"/>'          # triceps (seen at the side)
            f'<path d="M80 44 L72 46 L74 76 L82 74z" fill="{a}" opacity="0.5"/>'
            f'<path d="M18 76 L26 78 L24 102 L16 100z" fill="{b}"/><path d="M82 76 L74 78 L76 102 L84 100z" fill="{b}"/>'
            f'<path d="M33 72 Q50 78 67 72 L66 84 Q50 88 34 84z" fill="{b}"/>'
            f'<path d="M34 86 L49 88 L46 152 L37 152z" fill="{b}"/><path d="M66 86 L51 88 L54 152 L63 152z" fill="{b}"/></svg>')


EXERCISES = [("Bench Press (Barbell)", "3 × 6–8", "65 kg × 8"), ("Incline Dumbbell Press", "3 × 8–10", "24 kg × 10"),
             ("Overhead Press (Barbell)", "2 × 6–8", "42.5 kg × 7"), ("Cable Fly", "2 × 12–15", "15 kg × 14"),
             ("Lateral Raise (Dumbbell)", "2 × 15", "10 kg × 15"), ("Triceps Pushdown (Cable)", "2 × 10–12", "30 kg × 12"),
             ("Overhead Triceps Extension", "2 × 12", "22.5 kg × 12"), ("Dips", "2 × AMRAP", "BW × 14")]


def screen_3(theme):
    ex = "".join(f'<div style="display:flex;align-items:center;gap:12px;height:50px;border-bottom:1px solid var(--hair)">'
                 f'<span class="muted" style="width:14px;font-size:12px;text-align:right">{i+1}</span>'
                 f'<div style="flex:1;min-width:0"><div style="font-size:14px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">{n}</div>'
                 f'<div class="muted" style="font-size:12px;margin-top:1px">{s}</div></div>'
                 f'<span class="muted" style="font-size:12px">{best}</span></div>' for i, (n, s, best) in enumerate(EXERCISES))
    head = ('<div style="display:flex;gap:12px;padding:14px 14px 10px;border-bottom:1px solid var(--hair);position:relative;z-index:2;background:inherit">'
            '<div style="flex:1"><div style="display:flex;align-items:center;justify-content:space-between">'
            '<span style="font-size:20px;font-weight:700">Push A<span class="ptag">PPL</span></span>'
            f'<span class="ibtn f" style="width:32px;height:32px">{icon("up", 18)}</span></div>'
            '<div class="muted" style="font-size:12px;line-height:17px;margin-top:4px">1 week ago · 55 min · 18 sets<br>'
            '<span style="color:var(--accent);font-weight:600">Up next</span> in PPL · 1 of 6</div>'
            '<div style="display:flex;gap:6px;margin-top:10px;flex-wrap:wrap">'
            + "".join(f'<span class="ptag" style="margin:0">{m}</span>' for m in ["Chest", "Shoulders", "Triceps"])
            + f'</div></div><div style="flex:none;margin-top:-2px">{figure(54)}</div></div>')
    # mid-scroll: the list is moved up so exercises 1 and 2 are under the header
    lst = (f'<div style="position:relative;height:276px;overflow:hidden">'
           f'<div style="position:absolute;left:14px;right:14px;top:-96px">{ex}<div style="height:80px"></div></div>'
           '<div style="position:absolute;left:0;right:0;top:0;height:30px;background:linear-gradient(var(--xc), transparent)"></div>'
           '<div style="position:absolute;right:4px;top:50px;width:3px;height:96px;border-radius:2px;background:var(--muted);opacity:0.35"></div>'
           '</div>')
    start = ('<div style="position:absolute;left:0;right:0;bottom:0;padding:24px 12px 12px;'
             'background:linear-gradient(transparent, var(--xc) 30%);border-radius:0 0 18px 18px">'
             '<div style="height:48px;border-radius:18px;background:var(--accent);color:var(--ink);display:flex;align-items:center;'
             f'justify-content:center;gap:8px;font-size:15px;font-weight:600">{icon("play", 15, "var(--ink)")}Start Push A</div></div>')
    xcard = (f'<div class="xcard" style="--xc:var(--xcbg);background:var(--xcbg);border-radius:18px;position:relative;overflow:hidden;'
             f'height:400px;box-shadow:inset 0 1px 0 var(--edge)">{head}{lst}{start}</div>')
    xbg = "#1E2128" if theme == "dark" else "#FFFFFF"
    body = (sheet_head() + tabs() + '<div class="pad">'
            '<div class="caprow"><span class="cap">Recent in PPL</span></div>'
            f'<div style="--xcbg:{xbg}">' + xcard + "</div></div>")
    return phone(theme, home_behind() + sheet(body))


# 4: a program's copy in the All list, beside a plain template of the same name
def screen_4(theme):
    items = [("Arms & abs", "9 days ago", ""), ("Full body", "2 weeks ago", ""),
             ("Full body", "2 months ago", "Home gym"),
             ("Legs A", "5 days ago", "PPL"), ("Legs B", "Yesterday", "PPL"), ("Lower 1", "3 weeks ago", "Upper/Lower"),
             ("Pull A", "6 days ago", "PPL"), ("Push A", "1 week ago", "PPL"), ("Push A", "3 months ago", ""),
             ("Push B", "3 days ago", "PPL")]
    hl = 7
    rws = []
    for i, (n, w, t) in enumerate(items):
        tg = f'<span class="ptag">{t}</span>' if t else ""
        st = ' style="background:color-mix(in srgb, var(--accent) 7%, transparent);margin:0 -16px;padding:0 16px"' if i in (hl, hl + 1) else ""
        rws.append(f'<div class="lrow"{st}><span>{n}{tg}</span><span class="r">{w}</span></div>')
    body = (sheet_head() + tabs() + '<div class="pad">' + chips(all_on=True)
            + '<div class="caprow" style="margin-top:12px"><span class="cap">All templates · 13</span><span class="muted" style="font-size:12px">A to Z</span></div>'
            + "<div>" + "".join(rws) + "</div></div>" + '<div class="fade-b"></div>')
    return phone(theme, home_behind() + sheet(body))


# 5: editing a program's template warns
def screen_5(theme):
    ed = "".join(f'<div class="lrow" style="height:56px"><span style="display:flex;gap:12px;align-items:center">'
                 f'<span class="muted">{icon("drag", 18)}</span>{n}</span><span class="r">{s}</span></div>' for n, s, _ in EXERCISES[:8])
    page = (backbar("Edit template") + '<div class="pad" style="position:relative;z-index:2">'
            '<div style="font-size:24px;font-weight:700">Push A<span class="ptag">PPL</span></div>'
            '<div class="muted" style="font-size:13px;margin-top:4px">8 exercises · 18 sets</div><div style="margin-top:12px">' + ed + "</div></div>")
    warn = ('<div class="pad" style="padding-top:8px">'
            f'<div style="width:40px;height:40px;border-radius:20px;background:var(--atint);display:flex;align-items:center;justify-content:center;margin:6px 0 14px">{icon("info", 22, "var(--accent)")}</div>'
            '<div style="font-size:22px;font-weight:700;line-height:28px">This is PPL\u2019s Push A</div>'
            '<div class="muted" style="font-size:15px;line-height:22px;margin-top:8px">Changing the order starts its program PRs fresh. '
            'Your workouts and overall PRs stay as they are.</div>'
            '<div style="margin-top:22px;height:52px;border-radius:18px;background:var(--accent);color:var(--ink);display:flex;align-items:center;'
            'justify-content:center;font-size:16px;font-weight:600">Continue</div>'
            '<div style="margin-top:8px;border-radius:18px;background:var(--fill);padding:10px 0;text-align:center">'
            '<div style="color:var(--accent);font-size:16px;font-weight:600;line-height:22px">Edit a copy instead</div>'
            '<div class="muted" style="font-size:12px;line-height:16px">A new Push A, not in a program</div></div>'
            '</div>')
    return phone(theme, '<div class="glow"></div>' + page + '<div class="scrim"></div>' + sheet(warn, top=800 - 352))


# 6: a breadcrumb trail on a deep page
SESSIONS = [("Sun 15 Dec", "Push B", ["60 kg × 8", "62.5 kg × 8", "65 kg × 7"], "81.4"),
            ("Thu 12 Dec", "Push A", ["60 kg × 8", "62.5 kg × 7", "65 kg × 6"], "78.0"),
            ("Sun 8 Dec", "Push A", ["57.5 kg × 8", "60 kg × 8", "62.5 kg × 7"], "77.4"),
            ("Thu 5 Dec", "Push B", ["57.5 kg × 8", "60 kg × 7", "60 kg × 7"], "74.0")]


def trail(kind):
    parts = ["Home", "Push A", "Bench Press"]
    if kind == "text":
        sep = f'<span class="muted" style="opacity:0.6;padding:0 6px">›</span>'
        inner = sep.join(f'<span style="color:var(--muted);font-weight:500">{p}</span>' for p in parts)
        return f'<div style="font-size:13px;display:flex;align-items:center;height:28px;padding:0 16px">{inner}</div>'
    sep = f'<span class="muted" style="opacity:0.6;display:flex">{icon("chev", 14)}</span>'
    inner = sep.join(f'<span style="height:26px;border-radius:8px;padding:0 9px;display:inline-flex;align-items:center;gap:5px;'
                     f'background:var(--fill);color:var(--muted);font-size:12px;font-weight:500">'
                     f'{icon("home", 13) if p == "Home" else ""}{p}</span>' for p in parts)
    return f'<div style="display:flex;align-items:center;gap:4px;height:34px;padding:0 16px">{inner}</div>'


def screen_6(theme, kind):
    seg = ('<div style="display:flex;background:var(--fill);border-radius:18px;padding:3px;margin-top:14px">'
           + "".join(f'<div style="flex:1;height:34px;border-radius:15px;display:flex;align-items:center;justify-content:center;font-size:13px;'
                     + ("font-weight:600;background:var(--card);box-shadow:inset 0 1px 0 var(--edge)" if s == "History" else "color:var(--muted)")
                     + f'">{s}</div>' for s in ["About", "History", "Charts", "Records"]) + "</div>")
    ss = "".join(f'<div style="background:var(--card);border-radius:18px;padding:12px 14px;margin-top:8px;box-shadow:inset 0 1px 0 var(--edge)">'
                 f'<div style="display:flex;justify-content:space-between"><span style="font-size:14px;font-weight:600">{d}</span>'
                 f'<span style="color:var(--accent);font-size:13px;font-weight:500">{w}</span></div>'
                 + "".join(f'<div style="display:flex;justify-content:space-between;font-size:13px;margin-top:6px">'
                           f'<span><span class="muted" style="display:inline-block;width:18px">{k+1}</span>{s}</span>'
                           f'<span class="muted">{"" if k < 2 else ("e1RM " + e + " kg")}</span></div>' for k, s in enumerate(sets))
                 + "</div>" for d, w, sets, e in SESSIONS)
    body = (backbar("Bench Press (Barbell)") + f'<div style="position:relative;z-index:2;margin-top:-6px">{trail(kind)}</div>'
            + f'<div class="pad" style="position:relative;z-index:2">{seg}<div class="caprow" style="margin:16px 0 0"><span class="cap">December</span></div>{ss}</div>')
    return phone(theme, '<div class="glow"></div>' + body)


def page(title, sub, cells):
    lab = lambda t: t.rsplit(", ", 1)[0] + f', <span>{t.rsplit(", ", 1)[1]}</span>'
    return (f"<html><head><meta charset='utf-8'><style>{CSS % FONT}</head><body><h1>{title}</h1><div class='sub'>{sub}</div><div class='row'>"
            + "".join(f'<div class="cell"><div class="lab">{lab(t)}</div>{h}</div>' for t, h in cells) + "</div></body></html>")


SHEETS = [
    ("1-plus-sheet", "Program revamp 1: the + sheet, two ways",
     "A: programs as tabs that filter Recent (B keeps the list below). B: programs as cards, no tabs. Cobalt, 360 × 800 dp.",
     [("1A + sheet, tabs filter, Dark", screen_1a("dark")), ("1A + sheet, tabs filter, Light", screen_1a("light")),
      ("1B + sheet, program cards, Dark", screen_1b("dark")), ("1B + sheet, program cards, Light", screen_1b("light"))]),
    ("2-program-page-expanded-card", "Program revamp 2: the program page and an opened template card",
     "2: rotation 1 to 6 with the next ringed, two scores, Start pinned. 3: Push A opened in place, scrolled to exercise 3; Start stays pinned.",
     [("2 Program page, Dark", screen_2("dark")), ("2 Program page, Light", screen_2("light")),
      ("3 Expanded card, mid-scroll, Dark", screen_3("dark")), ("3 Expanded card, mid-scroll, Light", screen_3("light"))]),
    ("3-copy-tag-warning", "Program revamp 3: a program's copy in All, and the editing warning",
     "4: All, A to Z; PPL's Push A (tagged) sits beside the plain Push A (both lightly marked here only to point them out). 5: the warning when editing a program's template.",
     [("4 All list, copy tag, Dark", screen_4("dark")), ("4 All list, copy tag, Light", screen_4("light")),
      ("5 Editing warning, Dark", screen_5("dark")), ("5 Editing warning, Light", screen_5("light"))]),
    ("4-breadcrumbs", "Program revamp 4: breadcrumb trial",
     "Bench Press history reached from Home › Push A › Bench Press. Each step is tappable; Back still goes one step.",
     [("6A Trail as text, Dark", screen_6("dark", "text")), ("6A Trail as text, Light", screen_6("light", "text")),
      ("6B Trail as chips, Dark", screen_6("dark", "chips")), ("6B Trail as chips, Light", screen_6("light", "chips"))]),
]

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    tmp = pathlib.Path(tempfile.mkdtemp())
    for name, title, sub, cells in SHEETS:
        f = tmp / f"{name}.html"
        f.write_text(page(title, sub, cells), encoding="utf-8")
        subprocess.run([EDGE, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=1",
                        "--window-size=1576,948", f"--screenshot={OUT / (name + '.png')}", f.as_uri()],
                       check=True, capture_output=True, timeout=120)
        print("wrote", OUT / (name + ".png"))
