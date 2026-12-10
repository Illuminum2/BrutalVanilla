# `notes --withdraw` takes back the approval, not the message

I sent an `--ask` message with a typo in it and looked for a way to take
that one message off the page. `notes <id> --help` lists
`--withdraw REASON`, and neither the help text nor
`docs/review.md` says what it withdraws. I ran
`notes plains_zebra --withdraw "typo: a stray fragment..."` and it
answered:

> not taken back: the variants step has begun (plains_zebra_young.bbmodel,
> the coats in plains_zebra.bbmodel built after the approval), so the
> approval of 'animated' stands; ask the reviewer on the page (--question)
> to reopen it

So it targets the contributor's last approval or the stage, not my last
message, and the only thing it did was refuse. With ship spent, there was
no way left to correct the message except another `--ask`, which is what I
did.

What would help: name it in the help text and in `docs/review.md`
(`--withdraw`: takes back the reviewer's last approval or Ship, not one of
the agent's messages), and give the agent a way to correct or delete its
own last `--ask` before the reviewer reads it — `--ask` has no preview and
nothing to catch a typo in it.
