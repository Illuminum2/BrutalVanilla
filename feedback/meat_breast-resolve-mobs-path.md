# notes --resolve prints a mobs/ path for an item

`notes meat_breast --resolve 1` printed `change recorded: diff: mobs/meat_breast/review/changes/<hash>.diff`;
the file is in `items/meat_breast/review/changes/`. `tools/brutalvanilla/review.py` line 1037 hard-codes
`mobs/`. It would help to print the asset's real folder.
