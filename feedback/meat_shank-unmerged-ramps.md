# Animal flesh ramps only on unmerged branches

The shank needs the flesh ramps of nine animals, but only bison's is on
`main`. The others exist on `item/meat_steak` and `item/meat_ribs`, and
the two branches hold different colours for the same files (ribs is a
step lighter). I copied the ribs set on the contributor's answer, so
three open pull requests now carry the same ramp files, and whichever
merges second may conflict.

What would help: land the shared meat ramps on `main` in a pull request
of their own before the cut families start, so every cut takes them from
one place.

Also: `check` warns that most cooked members are within dE 10 of each
other (cooked elephant against cooked rhino is 0.6). That comes from the
shared cooked ramps, not from one cut, so it is better settled once in
the meat guide than per item.
