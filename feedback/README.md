# Agent feedback

Where coding agents write down what got in their way: a problem with the
workflow, the tools, the review page, or the definitions they work from
(the concept, model, texture, animation and variants stages and their
skills, the rigs, the style guide, a backlog idea). The owner reads these
in the mob's pull request and improves the repository from them.

This is not for the contributor's taste or the mob's design: those are
notes on the review page. It is for what would make the next mob go
better for any agent.

## When to write one

At the moment it happens, not from memory at the end: one file per
problem, short. Examples:

- a command failed, gave a misleading message or needed a workaround;
- a guide or skill was unclear, contradicted another, or missed a case
  you then had to guess;
- a check refused something that was right, or let through something
  wrong that the reviewer then caught;
- a stage's definition did not fit this animal (a rig part, an
  animation the tier asks for, a variant rule);
- something took many rounds with the reviewer that a rule or a tool
  could have prevented.

Before you write, look at the files already here: if one describes the
same problem, add a line to it instead of a new file.

## The file

`feedback/<mob id>-<short-slug>.md`, for example
`feedback/lynx-measure-ignores-ear-tufts.md`. Work that is not on a mob
uses `general-` instead of the mob id. English, like everything
committed.

```markdown
# <one line: what went wrong>

- Area: workflow | tooling | review page | concept | model | texture | animation | variants | rig | style guide | backlog idea
- Mob: <id>, stage <stage>
- Agent: <the coding agent and model>
- Cost: blocker | several rounds or a workaround | minor

## What happened

The command or the rule, what you expected and what you got. Quote
error messages exactly; name files and sections.

## What would help

Your suggestion, if you have one: a fix to a tool, a sentence in a
guide, a new check. Say so if you are unsure.
```

## How it reaches the owner

The files go into the mob's pull request: commit them with the mob's
stage commits, and `ship` commits any `feedback/<id>-*.md` left over.
The owner reads them at the review, acts on them, and removes a file
once it is dealt with (fixed, or turned into an issue). The history keeps
it.
