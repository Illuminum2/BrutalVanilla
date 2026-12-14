# claim by path switched the main checkout

Workflow step 1 says to run `claim` inside the mob's worktree. I called
it as `../../tools/assets.py claim grey_wolf` from `.worktrees/grey_wolf`
(the main checkout's copy of the tool). The tool resolves the repository
from its own file, so it made and checked out `mob/grey_wolf` in the
main checkout, left the worktree detached, and the review page then said
"there is no mob 'grey_wolf'". Fixed by hand: `git switch main` in the
main checkout and `git switch mob/grey_wolf` in the worktree.

What would help: `claim` (and every command) refusing to run when the
current directory is a different worktree than the one the script lives
in, or resolving the repository from the current directory; and the
workflow saying "run `tools/assets.py` of the worktree, not
`../../tools/assets.py`" next to the venv note.
