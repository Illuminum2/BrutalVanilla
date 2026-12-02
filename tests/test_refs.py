"""Reference images from Wikimedia Commons, with the network replaced by a fake fetch."""
import json
import tempfile
import unittest
import urllib.parse
from pathlib import Path

import helpers  # noqa: F401  (puts tools/ on sys.path)

from brutalvanilla import refs

INFO = {"url": "https://upload.wikimedia.org/wikipedia/commons/a/ab/Bear.jpg",
        "thumburl": "https://upload.wikimedia.org/wikipedia/commons/thumb/a/ab/Bear.jpg/1000px-Bear.jpg",
        "descriptionurl": "https://commons.wikimedia.org/wiki/File:Bear.jpg", "width": 3000, "height": 2000,
        "extmetadata": {"LicenseShortName": {"value": "CC BY-SA 4.0"},
                        "Artist": {"value": '<a href="//x">Jane  Doe</a>'}}}


class FakeCommons:
    def __init__(self, pages):
        self.pages, self.urls = pages, []

    def __call__(self, url):
        self.urls.append(url)
        if url.startswith(refs.API):
            return json.dumps({"query": {"pages": self.pages}}).encode()
        return b"image bytes"


class Refs(unittest.TestCase):
    def test_search(self):
        fake = FakeCommons({"1": {"title": "File:Bear.jpg", "index": 1, "imageinfo": [INFO]}})
        self.assertEqual(refs.search("brown bear", fetch=fake),
                         ["File:Bear.jpg  [CC BY-SA 4.0, 3000x2000]  https://commons.wikimedia.org/wiki/File:Bear.jpg"])
        query = urllib.parse.parse_qs(urllib.parse.urlparse(fake.urls[0]).query)
        self.assertEqual((query["gsrsearch"], query["gsrnamespace"]), (["brown bear"], ["6"]))
        self.assertEqual(refs.search("nothing", fetch=FakeCommons({})), ["no files found for 'nothing'"])

    def test_add(self):
        fake = FakeCommons({"1": {"title": "File:Bear.jpg", "imageinfo": [INFO]}})
        with tempfile.TemporaryDirectory() as d:
            folder = Path(d)
            name = refs.add(folder, "https://en.wikipedia.org/wiki/File:Bear.jpg", "side", "from the left", fake)
            self.assertEqual(name, "side.jpg")
            self.assertEqual((folder / "refs" / "side.jpg").read_bytes(), b"image bytes")
            self.assertEqual(json.loads((folder / "refs" / "sources.json").read_text(encoding="utf-8")),
                             {"side.jpg": {"source": INFO["descriptionurl"], "author": "Jane Doe",
                                           "licence": "CC BY-SA 4.0", "note": "from the left"}})
        self.assertIn("titles=File%3ABear.jpg", fake.urls[0])
        self.assertEqual(fake.urls[1], INFO["thumburl"])
        with self.assertRaisesRegex(refs.RefsError, "not a file"):
            refs.add(Path(d), "Nothing.jpg", "x", "", FakeCommons({}))

    def test_only_wikimedia(self):
        self.assertEqual(refs.title_of("Brown_bear.jpg"), "File:Brown bear.jpg")
        with self.assertRaisesRegex(refs.RefsError, "commons.wikimedia.org"):
            refs.title_of("https://example.com/File:Bear.jpg")
        with self.assertRaisesRegex(refs.RefsError, "only Wikimedia"):
            refs.fetch("https://example.com/a.jpg")


if __name__ == "__main__":
    unittest.main()
