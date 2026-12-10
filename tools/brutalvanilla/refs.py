"""Reference images from Wikimedia Commons: search, then download one into mobs/<id>/refs/ (items/<id>/refs/
for an item).

python tools/assets.py refs <id> --search "brown bear side view"
python tools/assets.py refs <id> --add "File:Brown bear.jpg" --name side --note "standing, from the left"

--add takes a file title or a page URL on commons.wikimedia.org or a wikipedia.org site. It
downloads a thumbnail about THUMB pixels wide (from Wikimedia's file hosts, upload. and thumb.wikimedia.org)
and records its page, author and licence in refs/sources.json. Nothing else is fetched; the
images and sources.json are never committed (docs/mobs/workflow.md).
"""
import json
import re
import sys
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

API = "https://commons.wikimedia.org/w/api.php"
THUMB = 1000
USER_AGENT = "brutalvanilla-refs/1.0 (reference images for a Minecraft modpack's asset repository; Python urllib)"
HOSTS = ("commons.wikimedia.org", "upload.wikimedia.org", "thumb.wikimedia.org")   # and *.wikipedia.org


class RefsError(Exception):
    pass


def _allowed(url: str) -> bool:
    host = urllib.parse.urlparse(url).hostname or ""
    return host in HOSTS or host == "wikipedia.org" or host.endswith(".wikipedia.org")


def fetch(url: str) -> bytes:
    """GET a Wikimedia URL; RefsError when the host is not allowed or cannot be reached."""
    if not _allowed(url):
        raise RefsError(f"{url}: only Wikimedia Commons and Wikipedia may be fetched")
    request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    try:
        with urllib.request.urlopen(request, timeout=30) as response:
            return response.read()
    except (urllib.error.URLError, TimeoutError) as e:
        raise RefsError(f"cannot fetch {url} ({e}); is this machine offline?") from e


def _query(fetch, **params) -> list:
    params = {"action": "query", "format": "json", "prop": "imageinfo", "iiprop": "url|size|extmetadata",
              "iiurlwidth": THUMB, **params}
    data = json.loads(fetch(API + "?" + urllib.parse.urlencode(params)))
    pages = data.get("query", {}).get("pages", {})
    return sorted((p for p in pages.values() if p.get("imageinfo")), key=lambda p: p.get("index", 0))


def _meta(info: dict, key: str) -> str:
    value = info.get("extmetadata", {}).get(key, {}).get("value", "")
    return re.sub(r"\s+", " ", re.sub(r"<[^>]+>", "", value)).strip()


def search(text: str, limit: int = 8, fetch=fetch) -> list:
    """Lines for the files Commons finds: title, licence, size, page."""
    pages = _query(fetch, generator="search", gsrsearch=text, gsrnamespace=6, gsrlimit=limit)
    lines = []
    for page in pages:
        info = page["imageinfo"][0]
        lines.append(f"{page['title']}  [{_meta(info, 'LicenseShortName') or 'licence unknown'}, "
                     f"{info.get('width')}x{info.get('height')}]  {info.get('descriptionurl')}")
    return lines or [f"no files found for {text!r}"]


def title_of(text: str) -> str:
    """'File:X.jpg' from a title or a commons/wikipedia page URL."""
    if text.startswith(("http://", "https://")):
        if not _allowed(text):
            raise RefsError(f"{text}: give a page on commons.wikimedia.org or a wikipedia.org site")
        text = urllib.parse.unquote(urllib.parse.urlparse(text).path.rsplit("/", 1)[-1])
    text = text.replace("_", " ")
    return text if text.startswith("File:") else "File:" + text


def add(folder: Path, text: str, name: str, note: str, fetch=fetch) -> str:
    """Download a thumbnail of the file into folder/refs/<name>.<ext> and record it; returns the file name."""
    pages = _query(fetch, titles=title_of(text))
    if not pages:
        raise RefsError(f"{title_of(text)!r} is not a file on Wikimedia Commons")
    info = pages[0]["imageinfo"][0]
    url = info.get("thumburl") or info["url"]
    suffix = Path(urllib.parse.urlparse(url).path).suffix.lower() or ".jpg"
    refs = folder / "refs"
    refs.mkdir(exist_ok=True)
    file = f"{name}{suffix}"
    (refs / file).write_bytes(fetch(url))
    sources_path = refs / "sources.json"
    sources = json.loads(sources_path.read_text(encoding="utf-8")) if sources_path.exists() else {}
    sources[file] = {"source": info.get("descriptionurl"), "author": _meta(info, "Artist"),
                     "licence": _meta(info, "LicenseShortName"), "note": note}
    sources_path.write_text(json.dumps(sources, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    return file


def add_parsers(sub) -> None:
    p = sub.add_parser("refs", help="search Wikimedia Commons for reference images, or download one into "
                                    "mobs/<id>/refs/ with its source and licence")
    p.add_argument("mob")
    p.add_argument("--search", metavar="TEXT", help="list matching files: title, licence, size, page")
    p.add_argument("--limit", type=int, default=8, help="with --search: how many (default 8)")
    p.add_argument("--add", metavar="FILE", help="a file title (File:...) or its page URL")
    p.add_argument("--name", help="with --add: the file name in refs/ without extension, e.g. side")
    p.add_argument("--note", default="", help="with --add: what it shows, a few words")
    p.set_defaults(run=cmd_refs)


def cmd_refs(args) -> int:
    folder = next((args.root / kind / args.mob for kind in ("mobs", "items") if (args.root / kind / args.mob).is_dir()),
                  None)
    if folder is None:
        sys.exit(f"there is no mob or item '{args.mob}'")
    if bool(args.search) == bool(args.add):
        sys.exit("give --search TEXT or --add FILE --name NAME")
    try:
        if args.search:
            print("\n".join(search(args.search, args.limit)))
        else:
            if not args.name or not re.match(r"^[a-z0-9_]+$", args.name):
                sys.exit("--add needs --name, a short snake_case name such as side")
            file = add(folder, args.add, args.name, args.note)
            print(f"wrote {folder.relative_to(args.root).as_posix()}/refs/{file} and its entry in refs/sources.json")
    except RefsError as e:
        sys.exit(str(e))
    return 0
