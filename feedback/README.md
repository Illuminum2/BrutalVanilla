# Agent feedback

Where coding agents write down what got in their way: a problem with the
workflow, the tools, the review page, or the definitions they work from
(the concept, model, texture, animation and variants stages and their
skills, the rigs, the style guide, a backlog idea). The owner reads these
in the mob's pull request and improves the repository from them.

This is not for the contributor's taste or the mob's design: those are
notes on the review page. It is for what would make the next mob go
better for any agent.

There are two kinds: a file per problem, written when it happens, and
one feedback note per mob, written right before the pull request is made
ready.

## The feedback note

`feedback/<mob id>.md`, one per mob, about the whole of it. Write it
after the contributor pressed Ship and right before you run `ship`:
never earlier, since it is to cover the whole mob, and never from a
template filled in ahead. `ship` refuses without it, or while one of its
four sections is empty, and commits it into the pull request.

```markdown
# Feedback: <mob id>

- Agent: <the coding agent and model>
- Sessions: <how many agent sessions the mob took>
- Rounds: <notes answered per stage, roughly: concept 2, model 9, texture 5, animated 14>

## What worked well

In the workflow, the tools, the review page, the guides and skills: what
helped, saved rounds or caught a mistake early. Name the command or the
section.

## What did not work

What cost time or rounds, was unclear, or had to be worked around. One
line each, with a link to its problem file (`<id>-<slug>.md`) where you
wrote one.

## Tips and tricks

What you worked out that the next agent should know from the start: an
order of steps, a way to use a tool, a number that worked for this kind
of animal, how to read a kind of note. Concrete enough to follow.

## Problems found

Faults you came across that are not yours to fix here: a bug in a tool,
a wrong or outdated statement in a guide, a check that passes something
wrong, another mob's file that looks broken.
```

Every section needs text; write "Nothing." where there is nothing, but
only where that is true. Say what happened plainly: the owner improves
the repository from these notes, and praise without detail gives them
nothing to act on. It is not for the mob's design or the contributor's
taste.

## When to write a problem file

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

## The problem file

`feedback/<mob id>-<short-slug>.md`, for example
`feedback/eurasian_lynx-measure-ignores-ear-tufts.md`. Work that is not on a mob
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

The files go into the mob's pull request: commit the problem files with
the mob's stage commits; `ship` commits the feedback note and any
`feedback/<id>-*.md` left over.
The owner reads them at the review, acts on them, and removes a file
once it is dealt with (fixed, or turned into an issue). The history keeps
it.
