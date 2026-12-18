"""The review page's endpoints for a block: the mob's App (review.py) with the block's page, its views as the
models, /api/block for what is the block's own (the card, the views, its textures, the sheet's regions, the
vanilla jar), /textures/<name>.png for its built textures and notes on their texels."""
from http import HTTPStatus

from . import blocks, render, sprite, vanilla
from .review import App, Reply, _error, _json, _page_file, _paint, card_stage, model_folder, stages_of

PAGE = "/block/index.html"


class BlockApp(App):
    def __init__(self, root, block_id: str, model_file: str | None = None):
        blocks.write_views(root, block_id)
        super().__init__(root, block_id, model_file)

    def handle(self, method: str, path: str, query: dict, body: bytes = b""):
        if method == "GET" and path == "/":
            return _page_file(PAGE)
        if method == "GET" and path == "/api/block":
            return self.block_info(query, body)
        if method == "GET" and path.startswith("/textures/"):
            return self.texture_image(path.removeprefix("/textures/"))
        return super().handle(method, path, query, body)

    def info(self, query, body):
        """As the mob's info, for the block: the views built so far are the models; a block has no animations,
        forms, coats or choice."""
        blocks.write_views(self.root, self.mob_id)       # the textures may have been built again
        models = self.looks()
        name = self._model_name(query)
        return _json({
            "mob": self.mob_id, "model": name if name in models else None, "stage": card_stage(self.folder),
            "stages": list(stages_of(self.folder)), "pipeline": "block",
            "models": models, "stamps": {m: (model_folder(self.folder) / m).stat().st_mtime_ns for m in models},
            "animations": [], "plays": [0, 0], "choice": None, "variants": [], "forms": [], "coats": [],
            "views": {view: list(angles) for view, angles in render.VIEWS.items()},
            "size": list(render.CAMERA_SIZE),
        })

    def block_info(self, query, body):
        """The card, the views the card asks for, what each part of the texture sheet is, and the vanilla jar the
        neighbours come from (null: none found, so they show the missing-texture checker)."""
        card = blocks.read_card(self.root, self.mob_id)
        jar = vanilla.source(self.root)
        neighbours = card.get("neighbours", [])
        return _json({
            "card": card, "views": blocks.views(card),
            "textures": blocks.texture_files(self.root, self.mob_id, card) if card.get("model") in blocks.KINDS else [],
            "size": blocks.block_size(card["model"]) if card.get("model") in blocks.KINDS else None,   # texels
            "regions": blocks.sheet_regions(card, self.mob_id, neighbours) if card.get("model") in blocks.KINDS else [],
            "jar": str(jar) if jar else None, "env": vanilla.JAR_ENV,
            "missing": [n for n in neighbours if blocks.vanilla_faces(self.root, n) is None],
        }, sort=False)

    def _names(self) -> dict:
        """{texture name: its file} of the block's built textures."""
        card = blocks.read_card(self.root, self.mob_id)
        if card.get("model") not in blocks.KINDS:
            return {}
        paths = blocks.game_paths(self.mob_id, card["model"])
        return {blocks.texture_name(self.mob_id, card["model"], key): self.folder / "game" / paths[key]
                for key in blocks.KINDS[card["model"]]["keys"]}

    def texture_image(self, name: str):
        """/textures/<name>.png: one of the block's built textures."""
        path = self._names().get(name.removesuffix(".png"))
        if path is None or not path.is_file():
            return _error(HTTPStatus.NOT_FOUND, "no such texture")
        return Reply(HTTPStatus.OK, "image/png", path.read_bytes())

    def _target(self, target) -> dict:
        """A note on texels of one of the block's textures ({kind: texel, item: the texture's name, texels, paint}),
        as an item's on its sprite, with the faces that show the texture; anything else as the mob's."""
        if not (isinstance(target, dict) and target.get("kind") == "texel"):
            return super()._target(target)
        name = target.get("item")
        if name not in self._names():
            raise ValueError(f"the block has no texture {name!r}")
        texels = target.get("texels")
        if not (isinstance(texels, list) and 0 < len(texels) <= sprite.SIZE * sprite.SIZE and all(
                isinstance(c, list) and len(c) == 2 and all(isinstance(v, int) and 0 <= v < sprite.SIZE for v in c)
                for c in texels)):
            raise ValueError(f"texels must be 1 to {sprite.SIZE * sprite.SIZE} [x, y] of the texture")
        card = blocks.read_card(self.root, self.mob_id)
        faces = next(x["faces"] for x in blocks.texture_files(self.root, self.mob_id, card) if x["name"] == name)
        found = {"kind": "texel", "item": name, "faces": faces,
                 "texels": [list(c) for c in dict.fromkeys(map(tuple, texels))]}
        paint = _paint(target.get("paint"))
        return {**found, "paint": paint} if paint else found
