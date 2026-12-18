"""The review page's endpoints for a block: the mob's App (review.py) with the block's page, its views as the
models, and /api/block for what is the block's own (the card, the views, the sheet's regions, the vanilla jar)."""
from . import blocks, render
from .review import App, _json, _page_file, card_stage, model_folder, stages_of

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
        jar = blocks.vanilla_jar()
        neighbours = card.get("neighbours", [])
        source = blocks.Vanilla(self.root, jar)
        return _json({
            "card": card, "views": blocks.views(card),
            "regions": blocks.sheet_regions(card, self.mob_id, neighbours) if card.get("model") in blocks.KINDS else [],
            "jar": str(jar) if jar else None, "env": blocks.JAR_ENV,
            "missing": [n for n in neighbours if jar is None or source.faces(n) is None],
        }, sort=False)
