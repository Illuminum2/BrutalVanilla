# The animation stage asks for files outside the mob's folder

`.agents/skills/mob-animation/SKILL.md`, under "Done when", requires
"every animation you made has its clip note, `docs/mobs/clips/<name>.md`,
with what this mob taught". `docs/mobs/animating.md` says the same, and
`docs/mobs/clips/README.md` asks the same of every clip. But
`AGENTS.md` under "Never" says: never write files outside the mob's own
folder, except a new ramp, the backlog file and feedback files.

So the animation stage cannot be finished as its skill defines it without
breaking the agent guide, and the clip notes stay as they were when the
repository was restructured (`git log -- docs/mobs/clips/` shows one
commit, the restructure itself: no mob has added to a clip note yet).

What would help: say in the animation skill whether the clip notes are
the mob's own (written by the agent, allowed) or the owner's (the agent
sends what it learned in the feedback note instead). If the agent is to
write them, add them to the "Never" list's exceptions so the two files
agree.
