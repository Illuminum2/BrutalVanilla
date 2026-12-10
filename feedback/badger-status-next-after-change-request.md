# `status` names the wrong next step after the owner's change request

- Stage: animated (shipped, the owner asked for changes)

**What happened.** On a shipped pull request with changes requested, `status badger` ended with "next:
the reviewer pressed Ship and it is not shipped yet: preview, check and ship", although the pull
request was already marked ready and the open work was the owner's request.

**What would help.** When the pull request has a change request newer than the Ship event, name that as
the next step ("the owner asked for changes: docs/mobs/workflow.md#the-owners-change-requests").
